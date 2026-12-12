use crate::dev_tools::{
    build_ui_debug_read_script, build_ui_debug_set_script, normalize_port_direction,
    normalize_port_spec, parse_foreground_activity, parse_forward_rules, parse_packages_output,
    parse_reverse_rules, parse_ui_debug_output, posix_single_quote, run_dev_adb_command,
    to_dev_adb_device, validate_package_name, validate_serial, DevAdbDevice,
    DevForegroundActivity, DevLogcatStatus, DevPackageInfo, DevPortRule, DevShellResult,
    DevUiDebugState, DEV_QUICK_TIMEOUT, DEV_SHELL_TIMEOUT,
};
use crate::DesktopState;
use std::path::PathBuf;

fn require_adb(state: &DesktopState) -> Result<PathBuf, String> {
    state.adb_manager.locate_adb().ok_or_else(|| {
        "ADB not found: install Android Platform-Tools or configure the adb.exe path in Cast Settings"
            .to_string()
    })
}

fn ensure_adb_ok(res: &DevShellResult, context: &str) -> Result<(), String> {
    if res.exit_code == 0 {
        return Ok(());
    }
    let detail = if !res.stderr.trim().is_empty() {
        res.stderr.trim()
    } else if !res.stdout.trim().is_empty() {
        res.stdout.trim()
    } else {
        "command failed"
    };
    Err(format!("{context}: {detail}"))
}

#[tauri::command]
pub async fn dev_list_adb_devices(
    state: tauri::State<'_, DesktopState>,
    reveal_ip: Option<bool>,
) -> Result<Vec<DevAdbDevice>, String> {
    let reveal = reveal_ip.unwrap_or(false);
    let devices = state.adb_manager.list_devices().await?;
    Ok(devices
        .iter()
        .map(|dev| to_dev_adb_device(dev, reveal))
        .collect())
}

#[tauri::command]
pub fn dev_logcat_start(
    app: tauri::AppHandle,
    state: tauri::State<'_, DesktopState>,
    serial: String,
    min_level: Option<String>,
) -> Result<DevLogcatStatus, String> {
    let adb = require_adb(&state)?;
    let status = state
        .dev_tools
        .start_logcat(app, adb, &serial, min_level.as_deref())?;
    state.log_store.info(
        "DevTools",
        &format!(
            "Started logcat stream gen={} minLevel={}",
            status.generation, status.min_level
        ),
    );
    Ok(status)
}

#[tauri::command]
pub fn dev_logcat_stop(state: tauri::State<'_, DesktopState>) -> DevLogcatStatus {
    let status = state.dev_tools.stop_logcat();
    state.log_store.info("DevTools", "Stopped logcat stream");
    status
}

#[tauri::command]
pub async fn dev_logcat_clear(
    state: tauri::State<'_, DesktopState>,
    serial: String,
) -> Result<(), String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let res = run_dev_adb_command(&adb, &["-s", &clean_serial, "logcat", "-c"], DEV_QUICK_TIMEOUT)
        .await?;
    ensure_adb_ok(&res, "Failed to clear logcat buffer")?;
    Ok(())
}

#[tauri::command]
pub async fn dev_run_adb_shell(
    state: tauri::State<'_, DesktopState>,
    serial: String,
    command: String,
) -> Result<DevShellResult, String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let clean_cmd = command.trim();
    if clean_cmd.is_empty() {
        return Err("ADB shell command cannot be empty".to_string());
    }
    if clean_cmd.eq_ignore_ascii_case("reboot") {
        return run_dev_adb_command(&adb, &["-s", &clean_serial, "reboot"], DEV_QUICK_TIMEOUT)
            .await;
    }
    run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, "shell", clean_cmd],
        DEV_SHELL_TIMEOUT,
    )
    .await
}

#[tauri::command]
pub async fn dev_list_ports(
    state: tauri::State<'_, DesktopState>,
    serial: String,
) -> Result<Vec<DevPortRule>, String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;

    let mut rules = Vec::new();
    let fwd = run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, "forward", "--list"],
        DEV_QUICK_TIMEOUT,
    )
    .await?;
    if fwd.exit_code == 0 {
        rules.extend(parse_forward_rules(&fwd.stdout, &clean_serial));
    }

    let rev = run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, "reverse", "--list"],
        DEV_QUICK_TIMEOUT,
    )
    .await?;
    if rev.exit_code == 0 {
        rules.extend(parse_reverse_rules(&rev.stdout, &clean_serial));
    }

    Ok(rules)
}

#[tauri::command]
pub async fn dev_add_port(
    state: tauri::State<'_, DesktopState>,
    serial: String,
    direction: String,
    remote_or_local: String,
    target: String,
) -> Result<DevPortRule, String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let dir = normalize_port_direction(&direction)?;
    let src = normalize_port_spec(&remote_or_local)?;
    let dst = normalize_port_spec(&target)?;

    let res = run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, dir, &src, &dst],
        DEV_QUICK_TIMEOUT,
    )
    .await?;
    ensure_adb_ok(&res, &format!("Failed to add adb {dir} rule"))?;

    Ok(DevPortRule {
        direction: dir.to_string(),
        serial: clean_serial,
        source: src,
        target: dst,
    })
}

#[tauri::command]
pub async fn dev_remove_port(
    state: tauri::State<'_, DesktopState>,
    serial: String,
    direction: String,
    spec: String,
) -> Result<(), String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let dir = normalize_port_direction(&direction)?;
    let norm_spec = normalize_port_spec(&spec)?;

    let res = run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, dir, "--remove", &norm_spec],
        DEV_QUICK_TIMEOUT,
    )
    .await?;
    ensure_adb_ok(&res, &format!("Failed to remove adb {dir} rule"))?;
    Ok(())
}

#[tauri::command]
pub async fn dev_open_deeplink(
    state: tauri::State<'_, DesktopState>,
    serial: String,
    uri: String,
) -> Result<DevShellResult, String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let clean_uri = uri.trim();
    if clean_uri.is_empty() {
        return Err("Deep link URI cannot be empty".to_string());
    }
    if clean_uri.chars().any(|c| c == '\0' || c == '\r' || c == '\n') {
        return Err("Deep link URI contains invalid control characters".to_string());
    }
    let quoted_uri = posix_single_quote(clean_uri);
    let shell_cmd = format!("am start -W -a android.intent.action.VIEW -d {quoted_uri}");
    run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, "shell", &shell_cmd],
        DEV_SHELL_TIMEOUT,
    )
    .await
}

#[tauri::command]
pub async fn dev_foreground_activity(
    state: tauri::State<'_, DesktopState>,
    serial: String,
) -> Result<DevForegroundActivity, String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let probe_cmd = concat!(
        "dumpsys activity activities 2>/dev/null | grep -E 'topResumedActivity|mResumedActivity|ResumedActivity' | head -n 6; ",
        "dumpsys window 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' | head -n 6"
    );
    let res = run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, "shell", probe_cmd],
        DEV_QUICK_TIMEOUT,
    )
    .await?;
    Ok(parse_foreground_activity(&res.stdout))
}

#[tauri::command]
pub async fn dev_list_packages(
    state: tauri::State<'_, DesktopState>,
    serial: String,
    third_party_only: Option<bool>,
) -> Result<Vec<DevPackageInfo>, String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let only_third_party = third_party_only.unwrap_or(true);

    let cmd_str = if only_third_party {
        "pm list packages -f -3"
    } else {
        "pm list packages -f"
    };
    let mut res = run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, "shell", cmd_str],
        DEV_SHELL_TIMEOUT,
    )
    .await?;

    if res.exit_code != 0 || res.stdout.trim().is_empty() {
        let fallback_cmd = if only_third_party {
            "pm list packages -3"
        } else {
            "pm list packages"
        };
        res = run_dev_adb_command(
            &adb,
            &["-s", &clean_serial, "shell", fallback_cmd],
            DEV_SHELL_TIMEOUT,
        )
        .await?;
    }

    ensure_adb_ok(&res, "Failed to list installed packages")?;
    Ok(parse_packages_output(&res.stdout, only_third_party))
}

#[tauri::command]
pub async fn dev_package_action(
    state: tauri::State<'_, DesktopState>,
    serial: String,
    package_name: String,
    action: String,
) -> Result<DevShellResult, String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let pkg = validate_package_name(&package_name)?;

    let res = match action.trim().to_ascii_lowercase().as_str() {
        "clear" | "clear_data" => {
            let cmd_str = format!("pm clear {pkg}");
            run_dev_adb_command(
                &adb,
                &["-s", &clean_serial, "shell", &cmd_str],
                DEV_SHELL_TIMEOUT,
            )
            .await?
        }
        "force_stop" | "forcestop" => {
            let cmd_str = format!("am force-stop {pkg}");
            run_dev_adb_command(
                &adb,
                &["-s", &clean_serial, "shell", &cmd_str],
                DEV_QUICK_TIMEOUT,
            )
            .await?
        }
        "uninstall" => {
            run_dev_adb_command(
                &adb,
                &["-s", &clean_serial, "uninstall", &pkg],
                DEV_SHELL_TIMEOUT,
            )
            .await?
        }
        other => {
            return Err(format!(
                "Unsupported package action '{other}'; expected 'clear', 'force_stop', or 'uninstall'"
            ));
        }
    };

    ensure_adb_ok(&res, &format!("Package action '{action}' failed for {pkg}"))?;
    Ok(res)
}

#[tauri::command]
pub async fn dev_read_ui_debug(
    state: tauri::State<'_, DesktopState>,
    serial: String,
) -> Result<DevUiDebugState, String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let res = run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, "shell", build_ui_debug_read_script()],
        DEV_QUICK_TIMEOUT,
    )
    .await?;
    ensure_adb_ok(&res, "Failed to read UI debug settings")?;
    Ok(parse_ui_debug_output(&res.stdout))
}

#[tauri::command]
pub async fn dev_set_ui_debug(
    state: tauri::State<'_, DesktopState>,
    serial: String,
    setting: String,
    value: String,
) -> Result<DevUiDebugState, String> {
    let adb = require_adb(&state)?;
    let clean_serial = validate_serial(&serial)?;
    let set_script = build_ui_debug_set_script(&setting, &value)?;

    let res = run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, "shell", &set_script],
        DEV_QUICK_TIMEOUT,
    )
    .await?;
    ensure_adb_ok(&res, &format!("Failed to update UI debug setting '{setting}'"))?;

    let read_res = run_dev_adb_command(
        &adb,
        &["-s", &clean_serial, "shell", build_ui_debug_read_script()],
        DEV_QUICK_TIMEOUT,
    )
    .await?;
    if read_res.exit_code == 0 {
        Ok(parse_ui_debug_output(&read_res.stdout))
    } else {
        Ok(DevUiDebugState::default())
    }
}
