[Tiếng Việt](./USER_GUIDE.vi.md) | **English**

# ZDesk User Guide

Applies to the current repository source release (**1.0.37**). Available downloadable builds are governed by published entries on GitHub Releases; repository source versions may run ahead of published installers.

- [Download ZDesk Android Host, macOS, Windows & Android Receiver](https://github.com/zane-tv/ZDesk/releases/latest)
- [Web Cast Receiver & LAN Activation Center](https://zane-tv.github.io/ZDesk/cast/)
- [Changelog](../CHANGELOG.md)

---

## 1. Devices & Connection Methods

- **ZDesk Android Core Host (controlled device)**: Android 11–17 (API 30–37). Handles the desktop workstation, window compositor, external displays, and casting host.
- **ZDesk Android Receiver (`OpalCast`)**: Android 5.0 and above. Ideal for secondary phones, tablets, or TV boxes; does not require activating the ZDesk daemon on the receiving device.
- **ZDesk macOS Client (`ZDesk.app`)**: macOS 14 and above (Apple Silicon / Intel). Native Swift 6 app with USB ADB and LAN mDNS discovery, real Android app icons, and Finder WebDAV mount.
- **ZDesk Windows Client**: Windows 10/11 x64, requires Microsoft Edge WebView2 Runtime.
- **ZDesk Web Cast**: Modern Chromium/WebCodecs browsers; available video/audio codecs depend on the browser and hardware.

Wired external displays require a phone or tablet that supports **USB-C DisplayPort Alt Mode**, along with a video-capable cable, hub/dock, and monitor. Wireless display and multi-screen input capabilities vary by OEM ROM.

**Choosing the right package:** Install `ZDesk_v<version>.apk` on the Android host phone; install `OpalCast_v<version>.apk` on an Android receiving device. On desktop computers, use `ZDesk.app` (macOS), the Windows installer, or [Web Cast](https://zane-tv.github.io/ZDesk/cast/).

---

## 2. Installation & First Launch

1. Download the ZDesk Android Host APK from [GitHub Releases](https://github.com/zane-tv/ZDesk/releases), install it, and launch the app.
2. Grant notification and local-network permissions when prompted. Local-network access is used for mDNS discovery and LAN pairing.
3. Open the activation panel from the Console and start the engine using any method in Section 3.
4. Once activated, enter the Desktop Workstation. Launch apps from the App Drawer and manage windows via title bars, window menus, Dock, or Mission Control / Overview.
5. After rebooting your phone, the shell daemon typically needs to be started again. Auto-start via Shizuku/Sui depends on Shizuku's lifecycle and system battery optimization rules.

The core host window engine does **not** use Accessibility Services. Overlay, notification access, microphone, camera, Bluetooth, and phone permissions are requested only when you enable those specific optional features.

---

## 3. Activating the Engine

Choose any activation method below. Built-in Wireless Debugging or an existing Shizuku/Sui setup is recommended.

### 3.1 Built-in Wireless Debugging (No PC Required)

1. Open Android **Developer Options** and enable **Wireless Debugging**.
2. Tap **Pair device with pairing code** and keep the pairing dialog open.
3. Return to ZDesk's activation screen (or reply directly from the pairing notification if shown) and enter the 6-digit pairing code and pairing port.
4. Wait for ZDesk to finish pairing, verify the daemon, and report that the engine is connected.

The Wireless Debugging port changes each session — always enter the current port and code displayed by Android. Completing pairing does not guarantee daemon startup; wait until the app confirms the engine is connected.

### 3.2 Shizuku / Sui

1. Start Shizuku or Sui according to its own instructions.
2. Select **Shizuku / Sui** in ZDesk's activation panel and grant authorization.
3. Wait for APK signature verification and daemon startup to complete.

### 3.3 PC ADB

1. Install Android Platform Tools on your computer and connect your phone via USB or paired wireless ADB.
2. Copy the activation command from ZDesk's ADB activation panel (or push and run `start_opaldesk.sh`) in your terminal:
   ```bash
   adb push start_opaldesk.sh /data/local/tmp/start_opaldesk.sh
   adb shell sh /data/local/tmp/start_opaldesk.sh
   ```
3. To inspect service status or logs, use the same ADB connection.

### 3.4 Optional Root

Root is strictly an optional launch channel and is never required. When launched via Root (`su`), the ZDesk daemon drops privileges fail-closed to Android `shell` (`uid=2000`) before registering Binder IPC or opening control sockets. Optional Root enhancements only toggle documented Android compatibility flags; review the in-app descriptions before enabling them.

---

## 4. Using the On-Device Desktop Workstation

- Open the workstation from the ZDesk Console. When an external monitor is connected, use the **External Desktop** entry or follow the on-screen prompt.
- Launch apps from the App Drawer. Active windows can be dragged, resized from any edge/corner, maximized, edge-snapped, or minimized; additional actions live in the window menu and Task Overview.
- Use **Mission Control / Overview** to inspect open windows, switch tasks, and save or restore workspace layouts across 5 independent profile slots.
- Customize desktop widgets, Dock style (including Floating Orb mode), menu bar, Obsidian-Sapphire Liquid Glass themes, wallpapers, and global display density from Control Center or **DeX Settings**.
- Apps follow a unified automatic layout policy without requiring manual phone/tablet/desktop presets. Resize windows freely, and use the titlebar percentage control or window menu to tune per-app scaling independently (changes apply on release and are remembered automatically).
- Whether an app dynamically switches between single-pane and multi-pane layouts depends on the app and Android version. If layout changes do not refresh immediately after resizing, choose **Reload App** from the window menu or reopen the window. If rendering looks off, reset that app's display scaling to default.
- Open the in-desktop shortcut reference to view keyboard shortcuts (actual bindings vary by physical keyboard and OEM reserved keys).

Dragging a window updates client canvas geometry directly without calling `VirtualDisplay.resize()` on every frame; the underlying display dimensions update once you finish resizing.

### Window Glass, Motion & Region Screenshots

Open **Window Motion & Glass** in DeX Settings → Themes. Sliders preview live and save automatically on release; animation speed and close-shrink scale apply to subsequent window operations (with a built-in preview button). System animation-off or low-memory modes restrict visual effects. Glass translucency adapts automatically to theme and text-contrast guards and never blurs live video surfaces. Dock material is configured separately.

Control Center includes a **Region Screenshot** tool: drag to select a region and confirm to save, or cancel without writing a file. Display Info Card and Quick Counter widgets provide at-a-glance display telemetry and quick tallying.

---

## 5. Using a USB-C / HDMI External Monitor

1. Verify your Android device supports **USB-C DisplayPort Alt Mode** and connect a video-capable cable, dock, and monitor.
2. Check external display detection in the ZDesk Console and launch **External Desktop**.
3. Choose an available resolution, orientation, and refresh rate in Display Settings. Available modes are reported by your device and monitor; not all combinations are guaranteed on every hardware pair.
4. If you encounter repeated disconnects, focus loss, or misaligned coordinates, update your OS and reconnect first; if issues persist, enable **Wired Display Stability Compatibility Mode** (reconnect the monitor for the setting to take effect).
5. Exit External Desktop via the on-screen control before unplugging your dock.

Devices without wired video output can still use the on-device workstation, Phone Trackpad, or wireless casting.

---

## 6. Cross-Device Casting (Phone, Tablet & Computer)

### 6.1 Android to Android

1. Connect both devices to the same LAN and open ZDesk's **Connect / Cast** tab on the host device.
2. Install and open the Android Receiver (`OpalCast`) on the controlling device (or use ZDesk's built-in receiver if that device also runs ZDesk).
3. Select **Desktop Cast** or a single standalone app window. If automatic mDNS discovery does not appear, enter the host address manually.
4. Verify and accept the first-time pairing fingerprint on the receiver, then tune quality and audio options as desired.
5. To type with a soft keyboard, tap an input field inside the stream; IME behavior depends on host, receiver, and target app settings.

USB tethering direct links are available only on configurations explicitly offering that option and should be treated as Beta.

### 6.2 macOS, Windows & Web

- **macOS (`ZDesk.app`)**: Download `ZDesk_v<version>-macos.zip` from [GitHub Releases](https://github.com/zane-tv/ZDesk/releases), open `ZDesk.app`, and connect to a discovered LAN host or via USB ADB. Verify the device TLS certificate fingerprint on first LAN connection.
- **Windows**: Download the Windows installer from Releases and connect via mDNS discovery or USB ADB guidance. Ensure Windows Firewall permits local network communication.
- **Web**: Open [ZDesk Web Cast](https://zane-tv.github.io/ZDesk/cast/) in Chrome, Edge, or another WebCodecs-capable browser on the same LAN. Supported video/audio codecs (such as H.264 vs. HEVC) depend on the browser and hardware.
- **Web LAN Activation**: Start the temporary Web Activation server from ZDesk's activation screen, open Android's Wireless Debugging pairing screen, scan the QR code or open the LAN URL in a browser, and submit the pairing code. The temporary server stops automatically once finished.

Wireless sessions are protected by TLS and explicit device trust pairing. Always verify the displayed device identity before approving a connection.

### 6.3 Multi-Device Background Connections

- Select a device in the client hub to open its detail view, then launch casting, File Browser, or other tools. Background management connections are independent of the active video stream — stopping a cast does not disconnect other paired devices.
- Android background connections deduplicate by full certificate fingerprint after authentication and can fail over across verified routes if a path drops. Files, notifications, and clipboard operations remain strictly bound to their originating device.
- macOS multi-file downloads reserve destination filenames up front to avoid collisions; single-file overwrites require explicit Save dialog confirmation.
- Android large-file downloads time out only after 120 seconds of zero progress (no 15-minute total cap) and keep resumable checkpoints across transient drops once the original device reconnects and file integrity matches.

### 6.4 Official Plugins

Open **Plugins** in the Phone Console (or **Plugin Center** in DeX Settings). In official release builds, **Moonlight** (LAN streaming) and **IPv6** (public remote access, pairing, and DDNS) are delivered as independently signed `.oplugin` packages and are not required for standard LAN casting. Installing a plugin does not automatically enable its service.

Check for plugin updates inside Plugin Center. Once Moonlight's native library is loaded, restart the engine before updating or uninstalling it; disable public IPv6 access before updating the IPv6 plugin (uninstalling IPv6 does not affect standard LAN casting). Only install official signed plugins. See [Official Plugins Documentation](../plugins/README.md) for architecture and signing details.

### 6.5 In-App Update Checks

Android Receiver, macOS, and Windows clients support manual stable-release update checks under Settings / About. Android verifies APK digests and signatures before handing off to the system installer; macOS downloads and verifies the ZIP archive for manual replacement; Windows downloads the verified x64 installer. Web Cast does not include a native installer updater. Updates never silently replace a running app.

---

## 7. Optional Permissions

Android requests permissions strictly on demand (exact names vary by Android version):

| Permission / Setting | Purpose |
| --- | --- |
| Notifications | Foreground daemon status, pairing prompts, and casting indicators |
| Local Network / Wi-Fi / Nearby Devices | mDNS discovery, wireless pairing, and BLE nearby discovery |
| Notification Access | Mirror and interact with Android notifications on desktop / computer |
| Microphone / Camera | Optional remote microphone or camera passthrough |
| Display Over Other Apps | Floating single-app windows on the standalone Android receiver |
| Phone / Contacts | Optional call-control bridge |
| Shizuku Authorization | Launching the shell daemon via Shizuku |

Declining optional permissions never blocks core host desktop functionality. You can grant or revoke any permission later in Android Settings.

---

## 8. Troubleshooting

### Engine Shows Disconnected
- Verify your activation method completed pairing and reported successful startup.
- Ensure Android battery optimization did not kill ZDesk in the background; reopen ZDesk and re-trigger activation.
- Wireless Debugging ports rotate across reboots or network changes; pair again using the active port and code.
- For PC ADB, run `adb devices` first to confirm the device is authorized.

### App Shows Black Screen, Fails to Launch, or Won't Scale
- Close that app's window and launch it again.
- Reset the app's display scaling to default in its window menu, and inspect global density / compatibility settings in Console.
- DRM-protected video apps and certain OEM ROMs restrict secondary display capture or task migration. Test another app to isolate the scope, and include your device model, Android version, ROM, and ZDesk version when reporting issues.

### Wired Monitor Has No Signal or Keeps Reconnecting
- Confirm the phone supports USB-C DisplayPort Alt Mode and verify cable, dock power delivery, and monitor input source.
- Try a different resolution/refresh-rate preset exposed by the monitor.
- Enable **Wired Display Stability Compatibility Mode**, then unplug and reconnect the monitor.

### Mouse or Keyboard Input Not Reaching Target Window
- Confirm input focus is aimed at the local workstation vs. remote device.
- Click inside the target window to focus it before typing.
- Some ROMs restrict cross-display injection or `/dev/uhid`. Try the compatibility input options in settings and note your device model and peripheral type when reporting bugs.

### No Video or Audio in Web Cast
- Ensure your browser supports the negotiated codec; switch to **H.264** first to test.
- Reconnect and confirm the browser permits local network access.
- Wired USB forwarding requires configuring ADB port forwarding on the connected computer as shown in the Web Cast UI.

### Log Locations
Developers can inspect `/data/local/tmp/opaldesk/logs/opaldesk.log` over USB/wireless ADB, or run `./scripts/dev-deploy.sh --skip-build --logs` from the repository root. Use the in-app diagnostics / feedback screen before filing an issue, and redact any sensitive device names, app names, or IP addresses.

---

## 9. Release Notes, Known Limits & Daemon Storage

Published binaries and platform coverage are governed by the actual assets attached to [GitHub Releases](https://github.com/zane-tv/ZDesk/releases). Review the individual release notes under [`scripts/`](../scripts/v1.0.37-notes.md) and the full [Changelog](../CHANGELOG.md) for version-specific details and OEM compatibility caveats.

### Daemon Local Storage Layout

Runtime files are stored under the shell-owned directory `/data/local/tmp/opaldesk/` (`0700`):

- `bin/`: Daemon JAR (`opaldesk.jar`).
- `config/`: Configuration, TLS certificates, and trusted device records.
- `logs/`: Active daemon log (bounded around 4 MiB, retaining the latest 256 KiB) and previous session tail (up to 256 KiB).
- `backup/`: System settings restore records.
- `cache/`: Installation and startup temporary files (stale startup files older than 24 hours with verified ownership are automatically pruned).

First startup migrates legacy files under a single-instance lock without wiping unrelated `/data/local/tmp` entries. Before uninstalling ZDesk, stop the engine cleanly so backed-up system settings are restored.
