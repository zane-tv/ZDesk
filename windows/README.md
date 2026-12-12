# ZDesk Windows Client

The ZDesk Windows client targets **Windows 10/11 x64**, built on **Tauri v2** and **Microsoft Edge WebView2**. It shares the `site/cast/` Web Cast workspace and adds a native Rust layer for LAN mDNS discovery, TLS certificate fingerprint pinning, USB ADB port forwarding, native file dialogs, and desktop clipboard integration.

Current source baseline: **1.0.37**. Download published installers from [GitHub Releases](https://github.com/zane-tv/ZDesk/releases/latest); published builds may lag behind repository source commits.

## Features

- Discovers ZDesk Android hosts on the local network via mDNS, with manual host entry fallback.
- Pins the Android host's TLS certificate fingerprint after user confirmation on first pairing.
- Bridges WebView2 to the host's TLS/WebSocket session locally so users never need to bypass browser certificate warnings.
- Detects `adb.exe` from common Android SDK paths or user-configured locations for low-latency USB forwarding.
- Reuses the shared Web Cast workspace for video, audio, input, clipboard, file browser, and optional remote media features.
- Opens standalone Android app sessions in independent native Windows windows.
- Supports English and Vietnamese (`vi`) automatically based on system locale.

HEVC hardware decoding, camera/microphone passthrough, clipboard sync, and fullscreen behavior depend on Windows version, WebView2 runtime, GPU drivers, and host settings. Refer to [v1.0.31 release notes](../scripts/v1.0.31-notes.md) for historical Windows fullscreen notes.

## Development Prerequisites

- Windows 10/11 x64
- Node.js 20 or later
- Rust stable toolchain (`x86_64-pc-windows-msvc` target)
- Visual Studio C++ Build Tools
- Microsoft Edge WebView2 Runtime
- Optional: Android Platform Tools (`adb.exe`) for USB connections

## Build & Development

Run in a Windows terminal:

```bash
cd windows

# Sync shared Web Cast frontend assets and version metadata
npm run sync-frontend

# Start in development mode
npm run dev

# Build NSIS (.exe) and MSI (.msi) installers
npm run build
```

`npm run build` automatically synchronizes `site/cast/` before invoking the Tauri bundler. Windows installers must be built on Windows (macOS and Linux builds do not produce Windows installers). After modifying client code, run `npm test` and `cargo test --manifest-path src-tauri/Cargo.toml`.
