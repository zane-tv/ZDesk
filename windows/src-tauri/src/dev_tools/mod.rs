pub mod parsers;
pub use parsers::*;
use serde::Serialize;
use std::io::{BufRead, BufReader};
use std::path::{Path, PathBuf};
use std::process::{Child, Command, Stdio};
use std::sync::atomic::{AtomicBool, AtomicU64, Ordering};
use std::sync::{Arc, Mutex};
use std::time::{Duration, Instant};
use tauri::Emitter;

pub const DEV_LOGCAT_EVENT: &str = "zdesk://dev-logcat";
pub const DEV_QUICK_TIMEOUT: Duration = Duration::from_secs(10);
pub const DEV_SHELL_TIMEOUT: Duration = Duration::from_secs(20);
const LOGCAT_INITIAL_LINES: &str = "180";

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct DevAdbDevice {
    pub serial: String,
    pub display_serial: String,
    pub masked_serial: String,
    pub is_wireless: bool,
    pub state: String,
    pub product: String,
    pub model: String,
    pub device_code: String,
    pub transport_id: String,
    pub display_name: String,
}

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct DevLogcatStatus {
    pub running: bool,
    pub generation: u64,
    pub serial: String,
    pub min_level: String,
}

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct DevLogcatEvent {
    pub kind: &'static str, // "line" | "stopped" | "error"
    pub generation: u64,
    pub serial: String,
    pub raw: String,
    pub timestamp: String,
    pub pid: String,
    pub tid: String,
    pub level: String,
    pub tag: String,
    pub message: String,
}

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct DevShellResult {
    pub stdout: String,
    pub stderr: String,
    pub exit_code: i32,
    pub duration_ms: u64,
}

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct DevPortRule {
    pub direction: String, // "forward" | "reverse"
    pub serial: String,
    pub source: String,
    pub target: String,
}

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct DevForegroundActivity {
    pub package_name: String,
    pub activity_name: String,
    pub component: String,
    pub raw: String,
}

#[derive(Debug, Clone, Serialize, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct DevPackageInfo {
    pub package_name: String,
    pub apk_path: String,
    pub third_party: bool,
}

#[derive(Debug, Clone, Serialize, Default, PartialEq, Eq)]
#[serde(rename_all = "camelCase")]
pub struct DevUiDebugState {
    pub layout_bounds: bool,
    pub show_taps: bool,
    pub pointer_location: bool,
    pub animation_scale: String,
    pub dark_mode: bool,
    pub stay_awake: bool,
    pub demo_mode: bool,
    pub physical_size: String,
    pub override_size: String,
    pub physical_density: u32,
    pub override_density: u32,
}

struct ActiveLogcat {
    generation: u64,
    serial: String,
    min_level: String,
    stop_flag: Arc<AtomicBool>,
    child: Arc<Mutex<Option<Child>>>,
}

pub struct DevToolsManager {
    active_logcat: Arc<Mutex<Option<ActiveLogcat>>>,
    generation_counter: AtomicU64,
}

impl Default for DevToolsManager {
    fn default() -> Self {
        Self::new()
    }
}

impl DevToolsManager {
    pub fn new() -> Self {
        Self {
            active_logcat: Arc::new(Mutex::new(None)),
            generation_counter: AtomicU64::new(0),
        }
    }

    pub fn logcat_status(&self) -> DevLogcatStatus {
        if let Ok(guard) = self.active_logcat.lock() {
            if let Some(ref active) = *guard {
                return DevLogcatStatus {
                    running: !active.stop_flag.load(Ordering::SeqCst),
                    generation: active.generation,
                    serial: active.serial.clone(),
                    min_level: active.min_level.clone(),
                };
            }
        }
        DevLogcatStatus {
            running: false,
            generation: 0,
            serial: String::new(),
            min_level: "V".to_string(),
        }
    }

    pub fn stop_logcat(&self) -> DevLogcatStatus {
        let prev = self
            .active_logcat
            .lock()
            .ok()
            .and_then(|mut guard| guard.take());
        if let Some(active) = prev {
            active.stop_flag.store(true, Ordering::SeqCst);
            let child_opt = active.child.lock().ok().and_then(|mut c| c.take());
            if let Some(mut child) = child_opt {
                let _ = child.kill();
                let _ = child.wait();
            }
        }
        DevLogcatStatus {
            running: false,
            generation: 0,
            serial: String::new(),
            min_level: "V".to_string(),
        }
    }

    pub fn start_logcat(
        &self,
        app: tauri::AppHandle,
        adb_path: PathBuf,
        serial: &str,
        min_level: Option<&str>,
    ) -> Result<DevLogcatStatus, String> {
        let clean_serial = validate_serial(serial)?;
        let level = normalize_logcat_level(min_level);
        self.stop_logcat();

        let filter_spec = format!("*:{level}");
        let mut cmd = Command::new(&adb_path);
        cmd.args([
            "-s",
            &clean_serial,
            "logcat",
            "-v",
            "threadtime",
            "-T",
            LOGCAT_INITIAL_LINES,
            &filter_spec,
        ])
        .stdin(Stdio::null())
        .stdout(Stdio::piped())
        .stderr(Stdio::piped());

        #[cfg(windows)]
        {
            use std::os::windows::process::CommandExt;
            const CREATE_NO_WINDOW: u32 = 0x08000000;
            cmd.creation_flags(CREATE_NO_WINDOW);
        }

        let mut child = cmd
            .spawn()
            .map_err(|e| format!("Failed to start adb logcat process: {e}"))?;
        let stdout = child
            .stdout
            .take()
            .ok_or_else(|| "Failed to attach stdout pipe to adb logcat".to_string())?;

        let generation = self.generation_counter.fetch_add(1, Ordering::SeqCst) + 1;
        let stop_flag = Arc::new(AtomicBool::new(false));
        let child_arc = Arc::new(Mutex::new(Some(child)));

        if let Ok(mut guard) = self.active_logcat.lock() {
            *guard = Some(ActiveLogcat {
                generation,
                serial: clean_serial.clone(),
                min_level: level.to_string(),
                stop_flag: Arc::clone(&stop_flag),
                child: Arc::clone(&child_arc),
            });
        }

        let active_slot = Arc::clone(&self.active_logcat);
        let serial_for_thread = clean_serial.clone();
        let stop_for_thread = Arc::clone(&stop_flag);
        let child_for_thread = Arc::clone(&child_arc);

        std::thread::Builder::new()
            .name(format!("zdesk-dev-logcat-{generation}"))
            .spawn(move || {
                let mut reader = BufReader::new(stdout);
                let mut buf = Vec::with_capacity(512);
                loop {
                    if stop_for_thread.load(Ordering::SeqCst) {
                        break;
                    }
                    buf.clear();
                    match reader.read_until(b'\n', &mut buf) {
                        Ok(0) => break,
                        Ok(_) => {
                            if stop_for_thread.load(Ordering::SeqCst) {
                                break;
                            }
                            let raw = String::from_utf8_lossy(&buf)
                                .trim_end_matches(|c| c == '\r' || c == '\n')
                                .to_string();
                            if raw.is_empty() {
                                continue;
                            }
                            let (timestamp, pid, tid, lvl, tag, message) =
                                parse_logcat_threadtime_line(&raw);
                            let payload = DevLogcatEvent {
                                kind: "line",
                                generation,
                                serial: serial_for_thread.clone(),
                                raw,
                                timestamp,
                                pid,
                                tid,
                                level: lvl,
                                tag,
                                message,
                            };
                            let _ = app.emit(DEV_LOGCAT_EVENT, payload);
                        }
                        Err(err) => {
                            if !stop_for_thread.load(Ordering::SeqCst) {
                                let payload = DevLogcatEvent {
                                    kind: "error",
                                    generation,
                                    serial: serial_for_thread.clone(),
                                    raw: String::new(),
                                    timestamp: String::new(),
                                    pid: String::new(),
                                    tid: String::new(),
                                    level: "E".to_string(),
                                    tag: "Logcat".to_string(),
                                    message: format!("Logcat stream read failed: {err}"),
                                };
                                let _ = app.emit(DEV_LOGCAT_EVENT, payload);
                            }
                            break;
                        }
                    }
                }

                // Reap child process so no zombie adb process remains.
                let leftover = child_for_thread.lock().ok().and_then(|mut c| c.take());
                if let Some(mut c) = leftover {
                    let _ = c.kill();
                    let _ = c.wait();
                }

                if let Ok(mut guard) = active_slot.lock() {
                    if guard.as_ref().map(|a| a.generation) == Some(generation) {
                        *guard = None;
                    }
                }

                let stopped_payload = DevLogcatEvent {
                    kind: "stopped",
                    generation,
                    serial: serial_for_thread,
                    raw: String::new(),
                    timestamp: String::new(),
                    pid: String::new(),
                    tid: String::new(),
                    level: "I".to_string(),
                    tag: "Logcat".to_string(),
                    message: String::new(),
                };
                let _ = app.emit(DEV_LOGCAT_EVENT, stopped_payload);
            })
            .map_err(|e| {
                self.stop_logcat();
                format!("Failed to spawn logcat reader thread: {e}")
            })?;

        Ok(DevLogcatStatus {
            running: true,
            generation,
            serial: clean_serial,
            min_level: level.to_string(),
        })
    }
}

impl Drop for DevToolsManager {
    fn drop(&mut self) {
        self.stop_logcat();
    }
}

pub async fn run_dev_adb_command(
    adb: &Path,
    args: &[&str],
    timeout: Duration,
) -> Result<DevShellResult, String> {
    let mut std_cmd = Command::new(adb);
    std_cmd
        .args(args)
        .stdin(Stdio::null())
        .stdout(Stdio::piped())
        .stderr(Stdio::piped());

    #[cfg(windows)]
    {
        use std::os::windows::process::CommandExt;
        const CREATE_NO_WINDOW: u32 = 0x08000000;
        std_cmd.creation_flags(CREATE_NO_WINDOW);
    }

    let mut cmd = tokio::process::Command::from(std_cmd);
    cmd.kill_on_drop(true);

    let started = Instant::now();
    let out = tokio::time::timeout(timeout, cmd.output())
        .await
        .map_err(|_| {
            format!(
                "ADB command timed out after {}s",
                timeout.as_secs()
            )
        })?
        .map_err(|e| format!("Failed to start adb process: {e}"))?;

    let duration_ms = started.elapsed().as_millis().min(u128::from(u64::MAX)) as u64;
    Ok(DevShellResult {
        stdout: String::from_utf8_lossy(&out.stdout).into_owned(),
        stderr: String::from_utf8_lossy(&out.stderr).into_owned(),
        exit_code: out.status.code().unwrap_or(-1),
        duration_ms,
    })
}

