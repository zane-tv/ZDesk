**English** | [Tiếng Việt](README.vi.md)

<p align="center">
  <img src="docs/assets/zdesk-poster.jpg" alt="ZDesk — Liquid Glass Multi-Display Workstation" width="100%" />
</p>

<h1 align="center">
  <img src="site/assets/zdesk-icon-squircle.png" alt="ZDesk Icon" width="42" height="42" align="absmiddle" />&nbsp; ZDesk
</h1>

<p align="center">
  <strong>Rootless Multi-Window Android Desktop Workstation &amp; Cross-Platform Low-Latency Casting Suite</strong>
</p>

<p align="center">
  <a href="https://zane-tv.github.io/ZDesk/">Website</a> &nbsp;&middot;&nbsp;
  <a href="https://zane-tv.github.io/ZDesk/cast/">Web Cast</a> &nbsp;&middot;&nbsp;
  <a href="https://github.com/zane-tv/ZDesk/releases">Releases</a> &nbsp;&middot;&nbsp;
  <a href="docs/USER_GUIDE.md">User Guide</a> &nbsp;&middot;&nbsp;
  <a href="docs/ANDROID_WINDOW_ENGINE_DESIGN.md">Window Architecture</a> &nbsp;&middot;&nbsp;
  <a href="CHANGELOG.md">Changelog</a>
</p>

---

**ZDesk** turns any Android 11–17 phone or tablet into a **true multi-window desktop workstation** — locally on-device, on a USB-C / HDMI external monitor, or cast with low latency to macOS (`ZDesk.app`), Windows, Web browsers, and secondary Android devices. It requires **no Root**, no OEM-specific Freeform hacks, and no Accessibility Service.

Crafted with a unified **Obsidian-Sapphire Liquid Glass** aesthetic across Android and macOS, crisp **Be Vietnam Pro** typography, privacy-by-default network masking, and complete **English & Vietnamese** localization.

---

## Core Features

### 1. No-Root VirtualDisplay Multi-Window Engine (up to 120Hz)
- **100% OEM-Agnostic Compositor**: Every app runs in standard AOSP fullscreen mode inside its own dedicated `VirtualDisplay`, composited onto a single client GPU canvas so dragging windows requires zero per-frame Binder or resize overhead.
- **Smooth & Power-Efficient**: Supports adaptive LTPO / VRR refresh rates up to **120Hz**, LRU `TaskSnapshot` hibernation (automatically reclaiming background `VirtualDisplay` slots to bypass Android 14+ per-UID display limits), and **independent per-app scaling & DPI**.

### 2. Two Workspace Modes on One Engine: Desktop & Stage Manager
- **Desktop Mode**: Freeform floating windows with drag, 8-way resize, half/quarter edge snapping, maximize, Liquid Glass desktop widgets, customizable Dock (including Floating Orb mode), and 5 independent profile slots.
- **Stage Manager Mode**: Focused task groups with automatic split-screen vacancy pickers, drag-and-drop from the app drawer into groups or split slots, and instant layout memory.

### 3. USB-C / HDMI External Monitor & Ergonomic Phone Trackpad
- **Plug-and-Play External Workstation**: Automatically launches a dedicated external workspace over USB-C DisplayPort Alt Mode or HDMI, with configurable resolution, orientation, refresh rate, and opt-in wired stability compatibility mode.
- **Built-in Phone Trackpad**: Expanded landscape touch surface (`2.05:1` ratio), multi-touch scrolling and gestures, air-mouse support, plus a 1-tap **Dim Pad** button on the quick bar alongside **Keyboard** and **Back** to protect OLED panels and conserve battery.

### 4. Low-Latency Cross-Platform Casting & Split Audio
- **Native macOS Client (`ZDesk.app`, Swift 6)**: Zero-config LAN discovery (mDNS + pinned TLS trust) and ultra-low-latency USB ADB bridge, featuring **real Android app icons** in the app picker and device hub, Finder WebDAV mounting, privacy-masked LAN endpoints (click-to-reveal), and concurrent multi-device management.
- **Windows, Web & Android Receivers**: Native Tauri v2 Windows client, zero-install WebCodecs [Web Cast](https://zane-tv.github.io/ZDesk/cast/) in Chrome/Edge, and standalone Android Receiver (Android 5.0+).
- **Standalone App Windows & Split Audio Routing**: Cast either the full desktop or individual Android apps into native computer windows. Includes jitter-buffered audio streaming with Bluetooth A2DP headroom and flexible host/receiver audio routing (*Follow System*, *Force Phone Speaker*, *Headset-Friendly*, or cast output).

### 5. Host Screen Off (Physical Display Power-Off)
- Turn off the Android phone's physical display while keeping your external monitor or remote casting session running continuously — reducing heat, extending battery life, and preventing OLED burn-in (with a safe simulated fallback on restricted hardware).

### 6. Seamless Productivity & Full English / Vietnamese Localization
- **Bidirectional Clipboard Sync**: Copy and paste text and images seamlessly between Android and macOS/Windows/Web.
- **Notification Center Mirroring**: View, dismiss, and act on Android notifications right from the desktop workstation or your computer.
- **Remote File Browser & Wireless APK Installer**: Browse files, run resumable large-file transfers, drag-and-drop uploads, and install APKs wirelessly.
- **Live Device Specs & Hardware Telemetry**: Monitor SoC, CPU cores/ABI, Android OS/API, display resolution & refresh rate, battery percentage & temperature, privacy-masked LAN IP (tap to reveal), and live **RAM** & **Storage** usage bars inside both the Android Phone Console and the macOS Device Hub (`ZDesk.app`).
- **App Shortcuts & Local-First IME**: Create native desktop shortcuts for individual Android apps, enjoy full hardware keyboard shortcuts, and type naturally with your computer's native IME.
- **English & Vietnamese Localization**: Defaults to `Follow System` with consistent, unclipped **English** and **Vietnamese** terminology across every Android and macOS screen.

---

## Screenshots Gallery

| Multi-Window Desktop Workstation | Interactive Desktop User Guide |
| --- | --- |
| ![ZDesk Multi-Window Desktop Workstation](docs/assets/screenshots/desktop-workstation.png) | ![ZDesk Interactive Desktop User Guide](docs/assets/screenshots/desktop-guide.png) |

| Android Phone Console | Live Device Specs & Hardware Telemetry (Android) |
| --- | --- |
| ![ZDesk Android Phone Console](docs/assets/screenshots/phone-console.png) | ![ZDesk Android Live Device Specs Card](docs/assets/screenshots/phone-specs.png) |

| macOS Device Hub (`ZDesk.app`) | macOS Live Hardware Telemetry (`ZDesk.app`) |
| --- | --- |
| ![ZDesk macOS Device Hub](docs/assets/screenshots/macos-zdesk-hub.png) | ![ZDesk macOS Live Device Specs Panel](docs/assets/screenshots/macos-device-specs.png) |

<p align="center">
  <strong>macOS Remote App Picker with Real Android App Icons (<code>ZDesk.app</code>)</strong><br />
  <img src="docs/assets/screenshots/macos-app-picker.png" alt="ZDesk macOS Remote App Picker with Real Android App Icons" width="82%" />
</p>

---

## Platforms & Components

| Component | Runtime | Role |
| --- | --- | --- |
| **ZDesk Android Host (`helper` + `bridge`)** | Android 11–17 (API 30–37) | On-device & external multi-window workstation, VirtualDisplay shell daemon, casting host |
| **ZDesk macOS (`ZDesk.app`)** | macOS 14+ (Apple Silicon / Intel) | Native Swift 6 casting client with USB ADB, LAN mDNS, WebDAV mount & real Android app icons |
| **ZDesk Windows** | Windows 10/11 x64 (WebView2) | Tauri v2 desktop client with mDNS discovery, USB ADB forwarding & standalone app windows |
| **ZDesk Web Cast** | Modern WebCodecs browsers | Zero-install LAN web receiver hosted at [`zane-tv.github.io/ZDesk/cast/`](https://zane-tv.github.io/ZDesk/cast/) |
| **Android Receiver (`receiver`)** | Android 5.0+ (API 21+) | Standalone Android receiver for secondary phones, tablets, or TV boxes |

---

## Quick Start

### 1. Download & Install
Grab the latest packages from [GitHub Releases](https://github.com/zane-tv/ZDesk/releases):
- **Android Host**: `ZDesk_v<version>.apk`
- **macOS Client**: `ZDesk_v<version>-macos.zip` (move `ZDesk.app` to `/Applications`)
- **Windows / Android Receiver**: download the matching release assets, or open [Web Cast](https://zane-tv.github.io/ZDesk/cast/) directly in your browser.

### 2. Activate the Engine (No Root Required)
Open **ZDesk** on Android and choose one of 4 activation channels:
1. **Built-in Wireless Debugging (Recommended)**: Enable *Developer Options → Wireless Debugging* and pair on-device with a 6-digit pairing code — no computer required.
2. **Shizuku / Sui**: Authorize directly if Shizuku or Sui is already running.
3. **PC ADB**: Connect via USB and run the activation command shown in the app:
   ```bash
   adb push start_opaldesk.sh /data/local/tmp/start_opaldesk.sh
   adb shell sh /data/local/tmp/start_opaldesk.sh
   ```
4. **Optional Root**: Launches via `su` and immediately drops privileges fail-closed to `uid=2000` (`shell`) before opening Binder IPC or sockets.

### 3. Start Working
- **External Monitor**: Plug in a USB-C to HDMI/DisplayPort cable and launch **External Desktop** from the Console.
- **macOS / Windows / Web Casting**: Connect on the same LAN (or over USB ADB), open `ZDesk.app` or [Web Cast](https://zane-tv.github.io/ZDesk/cast/), verify the device fingerprint on first pairing, and cast either the full desktop or individual apps.

See the complete step-by-step walkthrough in [docs/USER_GUIDE.md](docs/USER_GUIDE.md).

---

## Architecture

```text
ZDesk/
├── bridge/                  # Pure Java shell daemon (uid=2000 -> assets/opaldesk.jar)
│                            # VirtualDisplayPool, CompositorEngine, input routing, TLS & streaming
├── helper/                  # Android host APK (Kotlin + Jetpack Compose)
│                            # Console, Desktop & Stage Manager workspace, Trackpad, Control Center
├── macos/OpalDeskMac/       # Native macOS Swift 6 application (ZDesk.app)
├── windows/                 # Windows Tauri v2 client (Rust + WebView2)
├── receiver/                # Standalone Android receiver APK (API 21+)
├── site/                    # Product landing page & Web Cast client (GitHub Pages)
├── plugins/                 # Independently signed official plugins (Moonlight LAN, IPv6 & DDNS)
└── docs/                    # User guides, window engine design & cross-client i18n specs
```

- **Security Boundary**: The Binder control channel between the host app and `opaldesk.jar` enforces fail-closed caller UID and APK signing certificate SHA-256 verification; LAN sessions use TLS with certificate fingerprint pinning.
- **Technical Package Compatibility**: To preserve compatibility with ADB/Shizuku activation scripts and companion protocols, technical package IDs intentionally remain `io.github.lengsukq.opaldesk` (Android host) and `io.github.lengsukq.opaldesk.mac` (macOS bundle).

---

## Build from Source & GitHub Actions CI/CD

### Local Build
- **Requirements**: JDK 21, Android SDK (`platforms;android-37` / `build-tools;37.0.0`), macOS 14+ with Swift 6 (for `ZDesk.app`).

```bash
# 1. Run JVM unit tests across Android modules
./gradlew :bridge:test :helper:testDebugUnitTest :receiver:testDebugUnitTest

# 2. Initialize a local PKCS#12 signing keystore (gitignored)
./scripts/init-signing.sh

# 3. Build signed Android Release APK (auto-bundles matching opaldesk.jar)
./gradlew :helper:assembleRelease
# Output: helper/build/outputs/apk/release/helper-release.apk

# 4. Build & package native macOS ZDesk.app
./scripts/build-macos-app.sh
# Output: build/out/ZDesk.app
```

### GitHub Actions CI/CD & Optional Release Signing Secrets
Automated workflows live under `.github/workflows/`:
- **`ci.yml`**: Runs `:bridge`, `:helper`, `:receiver`, and Web Cast test suites on every push and pull request.
- **`build.yml`**: Builds and publishes Android APKs, `opaldesk.jar`, and macOS `ZDesk.app` archives on `v*` tag pushes or manual `workflow_dispatch`.
- **`pages.yml`**: Deploys the product site and [Web Cast](https://zane-tv.github.io/ZDesk/cast/) to GitHub Pages.

To produce publicly signed release APKs in `build.yml`, configure the following optional secrets under **Settings → Secrets and variables → Actions**:

| Secret Name | Required for Signed Release | Purpose |
| --- | --- | --- |
| `ZDESK_KEYSTORE_BASE64` | Yes | Base64-encoded PKCS#12 (`.p12`) or JKS release keystore |
| `ZDESK_KEYSTORE_PASS` | Yes | Keystore password |
| `ZDESK_KEY_ALIAS` | Optional | Signing key alias (defaults to `opaldesk`) |
| `ZDESK_KEY_PASS` | Optional | Private key password (defaults to `ZDESK_KEYSTORE_PASS`) |

> **Graceful Fallback**: If signing secrets are not set, GitHub Actions still builds and verifies all tests cleanly and publishes a **Draft Release** with a debug-signed APK instead of failing the workflow. Never commit `.p12` keystores, passwords, or `local.properties` to Git.

---

## Permissions & Compatibility

- **Android Host**: Android 11–17 (API 30–37). Wired external displays require a device, cable, and dock supporting **USB-C DisplayPort Alt Mode**.
- **Zero Accessibility Service**: Core multi-window management does not require Accessibility permissions.
- **Opt-In Permissions**:
  - *Notifications & Local Network / Nearby Devices*: foreground daemon status, mDNS discovery, and wireless pairing.
  - *Notification Access*: mirrors and manages Android notifications on your desktop or computer.
  - *Microphone / Camera / Phone*: requested only when enabling remote mic, remote camera, or call control bridging.
  - *Display Over Other Apps*: used only by the standalone Android receiver for single-app floating windows.

---

## License & Attribution

**ZDesk** is released under the **[MIT License](LICENSE)**.  
Built upon the MIT-licensed open-source foundations of **OpalDesk** and **ExtBridge**, and bundles **Be Vietnam Pro** under the **SIL Open Font License 1.1**. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for complete third-party notices and license attributions.
