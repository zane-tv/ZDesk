//! Native OS clipboard writers that work even when the WebView2 window is unfocused or hidden to tray.

const PNG_MAGIC: [u8; 8] = [0x89, b'P', b'N', b'G', 0x0d, 0x0a, 0x1a, 0x0a];
const MAX_CLIPBOARD_TEXT_BYTES: usize = 4 * 1024 * 1024;
const MAX_CLIPBOARD_PNG_BYTES: usize = 32 * 1024 * 1024;

pub fn is_valid_png_payload(bytes: &[u8]) -> bool {
    bytes.len() >= PNG_MAGIC.len()
        && bytes.len() <= MAX_CLIPBOARD_PNG_BYTES
        && bytes[..PNG_MAGIC.len()] == PNG_MAGIC
}

pub fn write_clipboard_text(text: &str) -> Result<bool, String> {
    if text.is_empty() {
        return Ok(false);
    }
    if text.len() > MAX_CLIPBOARD_TEXT_BYTES {
        return Err("Clipboard text exceeds maximum size limit".to_string());
    }

    #[cfg(target_os = "windows")]
    {
        write_windows_clipboard_text(text)?;
        return Ok(true);
    }

    #[cfg(not(target_os = "windows"))]
    {
        Ok(false)
    }
}

pub fn write_clipboard_png(png_bytes: &[u8]) -> Result<bool, String> {
    if !is_valid_png_payload(png_bytes) {
        return Err("Invalid PNG clipboard payload".to_string());
    }

    #[cfg(target_os = "windows")]
    {
        write_windows_clipboard_png(png_bytes)?;
        return Ok(true);
    }

    #[cfg(not(target_os = "windows"))]
    {
        Ok(false)
    }
}

#[cfg(target_os = "windows")]
mod win32_clipboard {
    use std::ffi::{c_void, OsStr};
    use std::os::windows::ffi::OsStrExt;
    use std::time::Duration;

    const CF_UNICODETEXT: u32 = 13;
    const GMEM_MOVEABLE: u32 = 0x0002;
    const OPEN_RETRY_COUNT: usize = 6;
    const OPEN_RETRY_DELAY: Duration = Duration::from_millis(15);

    #[link(name = "user32")]
    extern "system" {
        fn OpenClipboard(hwnd_new_owner: *mut c_void) -> i32;
        fn EmptyClipboard() -> i32;
        fn SetClipboardData(u_format: u32, h_mem: *mut c_void) -> *mut c_void;
        fn CloseClipboard() -> i32;
        fn RegisterClipboardFormatW(lpsz_format: *const u16) -> u32;
    }

    #[link(name = "kernel32")]
    extern "system" {
        fn GlobalAlloc(u_flags: u32, dw_bytes: usize) -> *mut c_void;
        fn GlobalLock(h_mem: *mut c_void) -> *mut c_void;
        fn GlobalUnlock(h_mem: *mut c_void) -> i32;
        fn GlobalFree(h_mem: *mut c_void) -> *mut c_void;
    }

    struct ClipboardGuard;

    impl ClipboardGuard {
        fn open() -> Result<Self, String> {
            for attempt in 0..OPEN_RETRY_COUNT {
                if unsafe { OpenClipboard(std::ptr::null_mut()) } != 0 {
                    return Ok(Self);
                }
                if attempt + 1 < OPEN_RETRY_COUNT {
                    std::thread::sleep(OPEN_RETRY_DELAY);
                }
            }
            Err("Unable to open Windows clipboard (it may be locked by another app)".to_string())
        }
    }

    impl Drop for ClipboardGuard {
        fn drop(&mut self) {
            unsafe {
                let _ = CloseClipboard();
            }
        }
    }

    fn set_clipboard_raw(format_id: u32, bytes: &[u8]) -> Result<(), String> {
        let _guard = ClipboardGuard::open()?;
        if unsafe { EmptyClipboard() } == 0 {
            return Err("Failed to clear Windows clipboard".to_string());
        }
        let h_mem = unsafe { GlobalAlloc(GMEM_MOVEABLE, bytes.len()) };
        if h_mem.is_null() {
            return Err("Failed to allocate clipboard memory".to_string());
        }
        let ptr = unsafe { GlobalLock(h_mem) } as *mut u8;
        if ptr.is_null() {
            unsafe {
                let _ = GlobalFree(h_mem);
            }
            return Err("Failed to lock clipboard memory".to_string());
        }
        unsafe {
            std::ptr::copy_nonoverlapping(bytes.as_ptr(), ptr, bytes.len());
            let _ = GlobalUnlock(h_mem);
        }
        let res = unsafe { SetClipboardData(format_id, h_mem) };
        if res.is_null() {
            unsafe {
                let _ = GlobalFree(h_mem);
            }
            return Err("Failed to write to Windows clipboard".to_string());
        }
        Ok(())
    }

    pub fn write_text(text: &str) -> Result<(), String> {
        let wide: Vec<u16> = text.encode_utf16().chain(std::iter::once(0)).collect();
        let byte_slice =
            unsafe { std::slice::from_raw_parts(wide.as_ptr() as *const u8, wide.len() * 2) };
        set_clipboard_raw(CF_UNICODETEXT, byte_slice)
    }

    pub fn write_png(png_bytes: &[u8]) -> Result<(), String> {
        let fmt_name: Vec<u16> = OsStr::new("PNG")
            .encode_wide()
            .chain(std::iter::once(0))
            .collect();
        let fmt_id = unsafe { RegisterClipboardFormatW(fmt_name.as_ptr()) };
        if fmt_id == 0 {
            return Err("Failed to register PNG clipboard format".to_string());
        }
        set_clipboard_raw(fmt_id, png_bytes)
    }
}

#[cfg(target_os = "windows")]
fn write_windows_clipboard_text(text: &str) -> Result<(), String> {
    win32_clipboard::write_text(text)
}

#[cfg(target_os = "windows")]
fn write_windows_clipboard_png(png_bytes: &[u8]) -> Result<(), String> {
    win32_clipboard::write_png(png_bytes)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn validates_png_magic_and_rejects_oversized_or_malformed_payloads() {
        assert!(!is_valid_png_payload(b""));
        assert!(!is_valid_png_payload(b"not a png"));
        let mut valid = PNG_MAGIC.to_vec();
        valid.extend_from_slice(&[0, 0, 0, 13]);
        assert!(is_valid_png_payload(&valid));
        assert!(write_clipboard_png(b"bad").is_err());
        assert_eq!(write_clipboard_text("").unwrap(), false);
    }
}
