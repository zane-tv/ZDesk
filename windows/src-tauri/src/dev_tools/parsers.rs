use super::{DevAdbDevice, DevForegroundActivity, DevPackageInfo, DevPortRule, DevUiDebugState};
use crate::adb::AdbDevice;

pub fn validate_serial(serial: &str) -> Result<String, String> {
    let cleaned = serial.trim();
    if cleaned.is_empty() {
        return Err("No target Android device serial selected".to_string());
    }
    if cleaned.chars().any(|c| c == '\0' || c == '\r' || c == '\n') {
        return Err("Invalid device serial".to_string());
    }
    Ok(cleaned.to_string())
}

pub fn normalize_logcat_level(level: Option<&str>) -> &'static str {
    match level
        .unwrap_or("V")
        .trim()
        .to_ascii_uppercase()
        .as_str()
    {
        "D" | "DEBUG" => "D",
        "I" | "INFO" => "I",
        "W" | "WARN" | "WARNING" => "W",
        "E" | "ERROR" => "E",
        "F" | "FATAL" => "F",
        _ => "V",
    }
}

pub fn mask_wireless_serial(serial: &str) -> (String, bool) {
    let trimmed = serial.trim();
    if trimmed.contains("._adb-tls-") || trimmed.contains("._adb._tcp") {
        return (trimmed.to_string(), true);
    }
    if let Some((host, port)) = split_host_port(trimmed) {
        if let Some(masked_ip) = mask_ipv4(host) {
            return (format!("{masked_ip}:{port}"), true);
        }
        if host.starts_with('[') && host.ends_with(']') && host.contains(':') {
            return (format!("[****:****]:{port}"), true);
        }
    } else if let Some(masked_ip) = mask_ipv4(trimmed) {
        return (masked_ip, true);
    }
    (trimmed.to_string(), false)
}

fn split_host_port(input: &str) -> Option<(&str, &str)> {
    let idx = input.rfind(':')?;
    let host = &input[..idx];
    let port = &input[idx + 1..];
    if host.is_empty() || port.is_empty() || !port.chars().all(|c| c.is_ascii_digit()) {
        return None;
    }
    Some((host, port))
}

fn mask_ipv4(host: &str) -> Option<String> {
    let parts: Vec<&str> = host.split('.').collect();
    if parts.len() != 4 {
        return None;
    }
    for part in &parts {
        if part.is_empty() || part.len() > 3 || part.parse::<u8>().is_err() {
            return None;
        }
    }
    Some(format!("{}.{}.***.***", parts[0], parts[1]))
}

pub fn to_dev_adb_device(dev: &AdbDevice, reveal_ip: bool) -> DevAdbDevice {
    let (masked_serial, is_wireless) = mask_wireless_serial(&dev.serial);
    let display_serial = if reveal_ip || !is_wireless {
        dev.serial.clone()
    } else {
        masked_serial.clone()
    };
    let display_name = if !dev.model.is_empty() {
        dev.model.clone()
    } else if !dev.device_code.is_empty() {
        dev.device_code.clone()
    } else {
        display_serial.clone()
    };
    DevAdbDevice {
        serial: dev.serial.clone(),
        display_serial,
        masked_serial,
        is_wireless,
        state: dev.state.clone(),
        product: dev.product.clone(),
        model: dev.model.clone(),
        device_code: dev.device_code.clone(),
        transport_id: dev.transport_id.clone(),
        display_name,
    }
}

pub fn parse_logcat_threadtime_line(
    raw: &str,
) -> (String, String, String, String, String, String) {
    let trimmed = raw.trim();
    let mut parts = trimmed.split_whitespace();
    let Some(date) = parts.next() else {
        return (
            String::new(),
            String::new(),
            String::new(),
            "I".to_string(),
            String::new(),
            raw.to_string(),
        );
    };
    let Some(time) = parts.next() else {
        return (
            String::new(),
            String::new(),
            String::new(),
            "I".to_string(),
            String::new(),
            raw.to_string(),
        );
    };
    let Some(pid) = parts.next() else {
        return (
            String::new(),
            String::new(),
            String::new(),
            "I".to_string(),
            String::new(),
            raw.to_string(),
        );
    };
    let Some(tid) = parts.next() else {
        return (
            String::new(),
            String::new(),
            String::new(),
            "I".to_string(),
            String::new(),
            raw.to_string(),
        );
    };
    let Some(lvl) = parts.next() else {
        return (
            String::new(),
            String::new(),
            String::new(),
            "I".to_string(),
            String::new(),
            raw.to_string(),
        );
    };

    let valid_date = date.len() == 5 && date.as_bytes().get(2) == Some(&b'-');
    let valid_pid = pid.chars().all(|c| c.is_ascii_digit());
    let valid_tid = tid.chars().all(|c| c.is_ascii_digit());
    let valid_lvl = matches!(lvl, "V" | "D" | "I" | "W" | "E" | "F" | "A" | "S");

    if !valid_date || !valid_pid || !valid_tid || !valid_lvl {
        return (
            String::new(),
            String::new(),
            String::new(),
            "I".to_string(),
            String::new(),
            raw.to_string(),
        );
    }

    // Locate the remainder after the level token in the original string.
    let mut rest = trimmed;
    for tok in [date, time, pid, tid, lvl] {
        rest = rest.trim_start();
        if let Some(after) = rest.strip_prefix(tok) {
            rest = after;
        }
    }
    let rest = rest.trim_start();
    let (tag, message) = match rest.find(':') {
        Some(idx) => (rest[..idx].trim().to_string(), rest[idx + 1..].trim_start().to_string()),
        None => (String::new(), rest.to_string()),
    };

    (
        format!("{date} {time}"),
        pid.to_string(),
        tid.to_string(),
        lvl.to_string(),
        tag,
        message,
    )
}

pub fn normalize_port_direction(direction: &str) -> Result<&'static str, String> {
    match direction.trim().to_ascii_lowercase().as_str() {
        "forward" | "fwd" => Ok("forward"),
        "reverse" | "rev" => Ok("reverse"),
        other => Err(format!(
            "Unsupported port direction '{other}'; expected 'forward' or 'reverse'"
        )),
    }
}

pub fn normalize_port_spec(spec: &str) -> Result<String, String> {
    let cleaned = spec.trim();
    if cleaned.is_empty() || cleaned.chars().any(char::is_whitespace) {
        return Err("Port specification must not be empty or contain spaces".to_string());
    }
    if cleaned.chars().all(|c| c.is_ascii_digit()) {
        let port: u16 = cleaned
            .parse()
            .map_err(|_| format!("Invalid TCP port number: {cleaned}"))?;
        if port == 0 {
            return Err("TCP port must be between 1 and 65535".to_string());
        }
        return Ok(format!("tcp:{port}"));
    }
    let allowed = [
        "tcp:",
        "localabstract:",
        "localreserved:",
        "localfilesystem:",
        "jdwp:",
    ];
    if allowed.iter().any(|prefix| cleaned.starts_with(prefix)) {
        return Ok(cleaned.to_string());
    }
    Err(format!(
        "Unsupported port spec '{cleaned}'; use a port number (e.g. 8081) or tcp:<port>"
    ))
}

fn split_last_two_tokens(line: &str) -> Option<(&str, &str, &str)> {
    let trimmed = line.trim();
    if trimmed.is_empty() {
        return None;
    }
    let idx2 = trimmed.rfind(char::is_whitespace)?;
    let target = trimmed[idx2..].trim();
    let head2 = trimmed[..idx2].trim_end();
    let idx1 = head2.rfind(char::is_whitespace)?;
    let source = head2[idx1..].trim();
    let prefix = head2[..idx1].trim();
    if prefix.is_empty() || source.is_empty() || target.is_empty() {
        return None;
    }
    Some((prefix, source, target))
}

pub fn parse_forward_rules(output: &str, serial: &str) -> Vec<DevPortRule> {
    let mut rules = Vec::new();
    for line in output.lines() {
        let Some((line_serial, source, target)) = split_last_two_tokens(line) else {
            continue;
        };
        if !serial.is_empty() && line_serial != serial {
            continue;
        }
        rules.push(DevPortRule {
            direction: "forward".to_string(),
            serial: line_serial.to_string(),
            source: source.to_string(),
            target: target.to_string(),
        });
    }
    rules
}

pub fn parse_reverse_rules(output: &str, serial: &str) -> Vec<DevPortRule> {
    let mut rules = Vec::new();
    for line in output.lines() {
        let Some((_prefix, source, target)) = split_last_two_tokens(line) else {
            continue;
        };
        rules.push(DevPortRule {
            direction: "reverse".to_string(),
            serial: serial.to_string(),
            source: source.to_string(),
            target: target.to_string(),
        });
    }
    rules
}

pub fn posix_single_quote(raw: &str) -> String {
    let mut out = String::with_capacity(raw.len() + 2);
    out.push('\'');
    for ch in raw.chars() {
        if ch == '\'' {
            out.push_str("'\\''");
        } else {
            out.push(ch);
        }
    }
    out.push('\'');
    out
}

pub fn validate_package_name(pkg: &str) -> Result<String, String> {
    let cleaned = pkg.trim();
    if cleaned.is_empty() || !is_valid_android_package_name(cleaned) {
        return Err(format!("Invalid Android package name: '{cleaned}'"));
    }
    Ok(cleaned.to_string())
}

pub fn is_valid_android_package_name(pkg: &str) -> bool {
    if pkg.len() < 3 || pkg.len() > 256 || !pkg.contains('.') {
        return false;
    }
    pkg.split('.').all(|seg| {
        let mut chars = seg.chars();
        match chars.next() {
            Some(first) if first.is_ascii_alphabetic() || first == '_' => {
                chars.all(|c| c.is_ascii_alphanumeric() || c == '_')
            }
            _ => false,
        }
    })
}

pub fn parse_foreground_activity(output: &str) -> DevForegroundActivity {
    for raw_line in output.lines() {
        let line = raw_line.trim();
        if line.is_empty() {
            continue;
        }
        for token in line.split_whitespace() {
            let clean_tok = token.trim_matches(|c| c == '{' || c == '}' || c == ',' || c == ';');
            if let Some((pkg, cls)) = clean_tok.split_once('/') {
                let valid_cls = !cls.is_empty()
                    && (cls.starts_with('.') || cls.chars().next().map(|c| c.is_ascii_alphabetic()).unwrap_or(false))
                    && cls
                        .chars()
                        .all(|c| c.is_ascii_alphanumeric() || matches!(c, '.' | '_' | '$'));
                if is_valid_android_package_name(pkg) && valid_cls {
                    return DevForegroundActivity {
                        package_name: pkg.to_string(),
                        activity_name: cls.to_string(),
                        component: format!("{pkg}/{cls}"),
                        raw: line.to_string(),
                    };
                }
            }
        }
    }
    DevForegroundActivity {
        package_name: String::new(),
        activity_name: String::new(),
        component: String::new(),
        raw: output.lines().next().unwrap_or("").trim().to_string(),
    }
}

pub fn parse_packages_output(output: &str, third_party: bool) -> Vec<DevPackageInfo> {
    let mut items = Vec::new();
    for raw_line in output.lines() {
        let line = raw_line.trim();
        let Some(body) = line.strip_prefix("package:") else {
            continue;
        };
        let (apk_path, pkg) = match body.rfind('=') {
            Some(idx) => (body[..idx].trim().to_string(), body[idx + 1..].trim().to_string()),
            None => (String::new(), body.trim().to_string()),
        };
        if !pkg.is_empty() {
            items.push(DevPackageInfo {
                package_name: pkg,
                apk_path,
                third_party,
            });
        }
    }
    items.sort_by(|a, b| a.package_name.cmp(&b.package_name));
    items
}

pub fn build_ui_debug_read_script() -> &'static str {
    concat!(
        "echo ZDESK_LAYOUT=$(getprop debug.layout 2>/dev/null); ",
        "echo ZDESK_TAPS=$(settings get system show_touches 2>/dev/null); ",
        "echo ZDESK_POINTER=$(settings get system pointer_location 2>/dev/null); ",
        "echo ZDESK_ANIM=$(settings get global animator_duration_scale 2>/dev/null); ",
        "echo ZDESK_NIGHT=$(cmd uimode night 2>/dev/null | tr '\\n' ' '); ",
        "echo ZDESK_AWAKE=$(settings get global stay_on_while_plugged_in 2>/dev/null); ",
        "echo ZDESK_DEMO=$(settings get global sysui_tuner_demo_on 2>/dev/null); ",
        "echo ZDESK_SIZE_START; wm size 2>/dev/null; echo ZDESK_SIZE_END; ",
        "echo ZDESK_DENSITY_START; wm density 2>/dev/null; echo ZDESK_DENSITY_END"
    )
}

pub fn parse_ui_debug_output(output: &str) -> DevUiDebugState {
    let mut state = DevUiDebugState {
        animation_scale: "1".to_string(),
        ..DevUiDebugState::default()
    };
    let mut section = "";

    for raw_line in output.lines() {
        let line = raw_line.trim();
        if line == "ZDESK_SIZE_START" {
            section = "size";
            continue;
        }
        if line == "ZDESK_SIZE_END" || line == "ZDESK_DENSITY_END" {
            section = "";
            continue;
        }
        if line == "ZDESK_DENSITY_START" {
            section = "density";
            continue;
        }

        if section == "size" {
            if let Some(rest) = line.strip_prefix("Physical size:") {
                state.physical_size = rest.trim().to_string();
            } else if let Some(rest) = line.strip_prefix("Override size:") {
                state.override_size = rest.trim().to_string();
            }
            continue;
        }
        if section == "density" {
            if let Some(rest) = line.strip_prefix("Physical density:") {
                if let Ok(val) = rest.trim().parse::<u32>() {
                    state.physical_density = val;
                }
            } else if let Some(rest) = line.strip_prefix("Override density:") {
                if let Ok(val) = rest.trim().parse::<u32>() {
                    state.override_density = val;
                }
            }
            continue;
        }

        if let Some(val) = line.strip_prefix("ZDESK_LAYOUT=") {
            state.layout_bounds = val.trim().eq_ignore_ascii_case("true") || val.trim() == "1";
        } else if let Some(val) = line.strip_prefix("ZDESK_TAPS=") {
            state.show_taps = val.trim() == "1";
        } else if let Some(val) = line.strip_prefix("ZDESK_POINTER=") {
            state.pointer_location = val.trim() == "1";
        } else if let Some(val) = line.strip_prefix("ZDESK_ANIM=") {
            let trimmed = val.trim();
            if !trimmed.is_empty() && trimmed != "null" {
                state.animation_scale = normalize_animation_scale_display(trimmed);
            }
        } else if let Some(val) = line.strip_prefix("ZDESK_NIGHT=") {
            let lower = val.to_ascii_lowercase();
            state.dark_mode = lower.contains("yes");
        } else if let Some(val) = line.strip_prefix("ZDESK_AWAKE=") {
            state.stay_awake = val.trim().parse::<u32>().unwrap_or(0) > 0;
        } else if let Some(val) = line.strip_prefix("ZDESK_DEMO=") {
            state.demo_mode = val.trim() == "1" || val.trim().eq_ignore_ascii_case("true");
        }
    }

    state
}

fn normalize_animation_scale_display(raw: &str) -> String {
    match raw.trim().parse::<f32>() {
        Ok(v) if (v - 0.0).abs() < 0.01 => "0".to_string(),
        Ok(v) if (v - 0.5).abs() < 0.01 => "0.5".to_string(),
        Ok(v) if (v - 1.0).abs() < 0.01 => "1".to_string(),
        Ok(v) => format!("{v}"),
        Err(_) => "1".to_string(),
    }
}

fn parse_bool_flag(raw: &str) -> Result<bool, String> {
    match raw.trim().to_ascii_lowercase().as_str() {
        "1" | "true" | "on" | "yes" => Ok(true),
        "0" | "false" | "off" | "no" => Ok(false),
        other => Err(format!("Invalid boolean value: '{other}'")),
    }
}

pub fn build_ui_debug_set_script(setting: &str, value: &str) -> Result<String, String> {
    match setting.trim().to_ascii_lowercase().as_str() {
        "layout_bounds" | "layoutbounds" => {
            let on = parse_bool_flag(value)?;
            let flag = if on { "true" } else { "false" };
            Ok(format!(
                "setprop debug.layout {flag} && (service call activity 1599295570 >/dev/null 2>&1 || true)"
            ))
        }
        "show_taps" | "showtaps" => {
            let on = parse_bool_flag(value)?;
            Ok(format!("settings put system show_touches {}", if on { 1 } else { 0 }))
        }
        "pointer_location" | "pointerlocation" => {
            let on = parse_bool_flag(value)?;
            Ok(format!(
                "settings put system pointer_location {}",
                if on { 1 } else { 0 }
            ))
        }
        "animation_scale" | "animationscale" => {
            let parsed: f32 = value
                .trim()
                .parse()
                .map_err(|_| format!("Invalid animation scale: '{value}'"))?;
            if !parsed.is_finite() || !(0.0..=5.0).contains(&parsed) {
                return Err("Animation scale must be between 0 and 5".to_string());
            }
            let norm = normalize_animation_scale_display(&format!("{parsed}"));
            Ok(format!(
                "settings put global window_animation_scale {norm} && \
                 settings put global transition_animation_scale {norm} && \
                 settings put global animator_duration_scale {norm}"
            ))
        }
        "dark_mode" | "darkmode" => {
            let on = parse_bool_flag(value)?;
            Ok(format!("cmd uimode night {}", if on { "yes" } else { "no" }))
        }
        "stay_awake" | "stayawake" => {
            let on = parse_bool_flag(value)?;
            Ok(format!(
                "settings put global stay_on_while_plugged_in {}",
                if on { 7 } else { 0 }
            ))
        }
        "demo_mode" | "demomode" => {
            let on = parse_bool_flag(value)?;
            if on {
                Ok(concat!(
                    "settings put global sysui_demo_allowed 1 && ",
                    "settings put global sysui_tuner_demo_on 1 && ",
                    "am broadcast -a com.android.systemui.demo -e command enter && ",
                    "am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0941 && ",
                    "am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false && ",
                    "am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 && ",
                    "am broadcast -a com.android.systemui.demo -e command notifications -e visible false"
                )
                .to_string())
            } else {
                Ok(
                    "settings put global sysui_tuner_demo_on 0 && am broadcast -a com.android.systemui.demo -e command exit"
                        .to_string(),
                )
            }
        }
        "display_size" | "displaysize" => {
            let cleaned = value.trim().to_ascii_lowercase();
            if cleaned == "reset" || cleaned.is_empty() {
                return Ok("wm size reset".to_string());
            }
            let Some((w_str, h_str)) = cleaned.split_once('x') else {
                return Err("Display size must use WxH format (e.g. 1080x2400) or 'reset'".to_string());
            };
            let w: u32 = w_str
                .parse()
                .map_err(|_| "Invalid display width".to_string())?;
            let h: u32 = h_str
                .parse()
                .map_err(|_| "Invalid display height".to_string())?;
            if !(320..=4320).contains(&w) || !(320..=4320).contains(&h) {
                return Err("Display dimensions must be between 320 and 4320".to_string());
            }
            Ok(format!("wm size {w}x{h}"))
        }
        "display_density" | "displaydensity" => {
            let cleaned = value.trim().to_ascii_lowercase();
            if cleaned == "reset" || cleaned.is_empty() {
                return Ok("wm density reset".to_string());
            }
            let dpi: u32 = cleaned
                .parse()
                .map_err(|_| "Invalid display density (DPI)".to_string())?;
            if !(120..=720).contains(&dpi) {
                return Err("Display density must be between 120 and 720 DPI".to_string());
            }
            Ok(format!("wm density {dpi}"))
        }
        "display_reset" | "displayreset" | "reset_display" => {
            Ok("wm size reset && wm density reset".to_string())
        }
        other => Err(format!("Unsupported UI debug setting: '{other}'")),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn masks_wireless_ipv4_serials_while_preserving_usb_serials() {
        assert_eq!(
            mask_wireless_serial("198.51.100.42:5555"),
            ("198.51.***.***:5555".to_string(), true)
        );
        assert_eq!(
            mask_wireless_serial("10.0.12.44"),
            ("10.0.***.***".to_string(), true)
        );
        assert_eq!(
            mask_wireless_serial("f8a92b11"),
            ("f8a92b11".to_string(), false)
        );
        assert_eq!(
            mask_wireless_serial("adb-R52X10._adb-tls-connect._tcp"),
            ("adb-R52X10._adb-tls-connect._tcp".to_string(), true)
        );
    }

    #[test]
    fn parses_threadtime_logcat_lines() {
        let raw = "04-12 18:24:05.123  1420  1498 W ActivityManager: Slow operation: 52ms";
        let (ts, pid, tid, lvl, tag, msg) = parse_logcat_threadtime_line(raw);
        assert_eq!(ts, "04-12 18:24:05.123");
        assert_eq!(pid, "1420");
        assert_eq!(tid, "1498");
        assert_eq!(lvl, "W");
        assert_eq!(tag, "ActivityManager");
        assert_eq!(msg, "Slow operation: 52ms");
    }

    #[test]
    fn parses_forward_and_reverse_port_lists() {
        let fwd = "f8a92b11 tcp:9100 tcp:9100\notherdev tcp:8080 tcp:8080\n";
        let parsed_fwd = parse_forward_rules(fwd, "f8a92b11");
        assert_eq!(parsed_fwd.len(), 1);
        assert_eq!(parsed_fwd[0].direction, "forward");
        assert_eq!(parsed_fwd[0].source, "tcp:9100");
        assert_eq!(parsed_fwd[0].target, "tcp:9100");

        let rev = "UsbFfs tcp:8081 tcp:8081\n(reverse) tcp:5173 tcp:5173\n";
        let parsed_rev = parse_reverse_rules(rev, "f8a92b11");
        assert_eq!(parsed_rev.len(), 2);
        assert_eq!(parsed_rev[0].direction, "reverse");
        assert_eq!(parsed_rev[0].source, "tcp:8081");
        assert_eq!(parsed_rev[1].source, "tcp:5173");
    }

    #[test]
    fn parses_foreground_activity_and_packages() {
        let dump = "  topResumedActivity=ActivityRecord{abc u0 com.example.demo/.MainActivity t42}\n";
        let fg = parse_foreground_activity(dump);
        assert_eq!(fg.package_name, "com.example.demo");
        assert_eq!(fg.activity_name, ".MainActivity");
        assert_eq!(fg.component, "com.example.demo/.MainActivity");

        let pkgs = parse_packages_output(
            "package:/data/app/base.apk=com.zeta.app\npackage:com.alpha.app\n",
            true,
        );
        assert_eq!(pkgs.len(), 2);
        assert_eq!(pkgs[0].package_name, "com.alpha.app");
        assert_eq!(pkgs[1].package_name, "com.zeta.app");
        assert_eq!(pkgs[1].apk_path, "/data/app/base.apk");
    }

    #[test]
    fn quotes_deeplink_safely_and_parses_ui_debug_state() {
        assert_eq!(
            posix_single_quote("myapp://pay?a=1&b='2'"),
            "'myapp://pay?a=1&b='\\''2'\\'''"
        );
        let sample = "\
ZDESK_LAYOUT=true\n\
ZDESK_TAPS=1\n\
ZDESK_POINTER=0\n\
ZDESK_ANIM=0.5\n\
ZDESK_NIGHT=Night mode: yes\n\
ZDESK_AWAKE=7\n\
ZDESK_DEMO=1\n\
ZDESK_SIZE_START\n\
Physical size: 1080x2400\n\
Override size: 1080x1920\n\
ZDESK_SIZE_END\n\
ZDESK_DENSITY_START\n\
Physical density: 440\n\
Override density: 360\n\
ZDESK_DENSITY_END\n";
        let parsed = parse_ui_debug_output(sample);
        assert!(parsed.layout_bounds);
        assert!(parsed.show_taps);
        assert!(!parsed.pointer_location);
        assert_eq!(parsed.animation_scale, "0.5");
        assert!(parsed.dark_mode);
        assert!(parsed.stay_awake);
        assert!(parsed.demo_mode);
        assert_eq!(parsed.physical_size, "1080x2400");
        assert_eq!(parsed.override_size, "1080x1920");
        assert_eq!(parsed.physical_density, 440);
        assert_eq!(parsed.override_density, 360);
    }
}
