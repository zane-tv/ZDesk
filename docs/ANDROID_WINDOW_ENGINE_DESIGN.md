# Android Window Engine Implementation Notes

This document describes the current implementation in the **ZDesk** repository rather than an early rewrite proposal. It reflects the current source baseline (**1.0.37**); published binary coverage is governed by [GitHub Releases](https://github.com/zane-tv/ZDesk/releases).

## 1. Goals & Boundaries

ZDesk runs a dedicated shell daemon outside the standard Android application process. For each managed window, the daemon provisions a standard fullscreen task display environment; Android owns app task lifecycles and content rendering, while the ZDesk host client owns window layout, chrome, input hit-testing, and desktop interactions.

The architecture does not depend on OEM Freeform mode or floating `SYSTEM_ALERT_WINDOW` titlebars to assemble local multi-window workspaces. It still relies on Android platform capabilities and isolated reflection adapters, so cross-display task launches, virtual display quotas, input injection, and external monitor behavior cannot be guaranteed identically across every OEM ROM.

## 2. Module Boundaries

| Module | Responsibilities | Primary Entry Points |
| --- | --- | --- |
| `bridge/` | Java shell daemon, virtual displays, window sessions, task reconciliation, input routing, remote streaming | `OpalDeskDaemon`, `CompositorEngine`, `VirtualDisplayPool` |
| `helper/` | Android host APK, Console, Compose workstation, window Surface hosts, activation, external display UI | `BridgeService`, `BridgeClient`, `OpalCompositorWorkspace`, `WindowSurfaceHost` |
| `receiver/` | Standalone Android receiver APK (`OpalCast`) | `CastHomeActivity`, `OpalCastClient` |
| `macos/OpalDeskMac/` | Native Swift 6 macOS client (`ZDesk.app`) & USB ADB bridge | `OpalDeskMac`, `OpalDeskCore` |
| `windows/` | Tauri v2 desktop receiver & WebView2 frontend | `src-tauri/`, synced `site/cast/` |
| `site/` | Product landing site, Web Cast receiver, LAN activation page | `index.html`, `overview.html`, `cast/` |

## 3. Host Workflow

1. `:helper` bootstraps the daemon via built-in Wireless Debugging ADB, Shizuku/Sui, PC ADB, or optional Root.
2. The daemon verifies the host APK's signing certificate SHA-256 and runs under the Android `shell` identity (`uid=2000`). If launched via Root, it performs a fail-closed privilege drop to `uid=2000` before registering Binder IPC or opening control sockets; if privilege drop fails, it exits rather than serving as `uid=0`.
3. `BridgeService` and `BridgeClient` establish the control channel to exchange scene snapshots, window operations, display policies, and input events.
4. `CompositorEngine` manages window sessions, Z-order, task reconciliation, bounds, and display settings; platform-specific Android operations are isolated behind `platform/` adapters.
5. `VirtualDisplayPool` leases displays according to real creation outcomes and configured ceilings. When needed, it captures background `TaskSnapshot` bitmaps, releases display slots, and wakes windows seamlessly when activated again.
6. The host client renders active displays on `TextureView` / `SurfaceTexture` surfaces inside a unified Compose `RenderNode` alongside window chrome, shadows, and controls.

Dragging a window updates client-side canvas geometry directly without calling `VirtualDisplay.resize()` on every motion frame. Underlying buffer and display dimensions are committed once the user finishes resizing. Actual smoothness depends on display refresh rate, client frame budgets, and workload rather than hard-coding a fixed framerate guarantee.

## 4. Display & Task Lifecycle

`VirtualDisplayFactory` selects the appropriate display creation API for each Android SDK level; `AndroidDisplayDriver` manages display and task actions; `TaskApiAdapter` and `TaskLaunchPolicy` handle task launches and state checks across Android versions and OEM ROMs.

`VirtualDisplayPool` manages active window displays as leases. When the OS or ROM rejects allocating an additional virtual display, the pool adapts its usable ceiling dynamically; inactive windows render cached snapshots and free their display slots. Restoring a hibernated window relaunches or resumes the task and reattaches its output surface; wake latency depends on the app, system load, and Android scheduling.

External monitor hotplug events, Activity lifecycle transitions, screen rotation, resize commits, and process recovery can all mutate state. `CompositorTaskReconciler` and display policy controllers map observed OS task/display state back into the workspace scene. Wired external-display stability compatibility mode is opt-in and disabled by default.

## 5. Window Composition & Input Routing

- `WindowSession` stores pure JVM state fields, and `CompositorSceneSerializer` generates client scene snapshots.
- `OpalCompositorWorkspace` hosts app surfaces, window chrome, Dock, menu bar, Task Overview, and desktop overlays inside one unified Compose workspace.
- `WindowSurfaceHost` manages `TextureView` / `SurfaceTexture` lifecycles and seamless transitions between snapshots and live frames.
- `WindowSurfaceInputMapper` translates workspace pointer coordinates into target `VirtualDisplay` coordinates.
- The daemon's `PerDisplayInputRouter` injects events targeted by `displayId` via `IInputManager` first. When permitted and supported by the kernel, it falls back to per-display Linux `/dev/uhid` virtual input devices.
- `ImeDisplayPolicyResolver`, `DexImeManager`, and helper IME channels coordinate soft keyboards and hardware keyboard focus; exact behavior depends on the system IME and Android build.
- Stylus axes, hover events, scroll wheels, cancel events, and touch contact areas pass through sanitization and policy filters. Cross-display input remains subject to ROM policies, and `/dev/uhid` availability varies across devices.

## 6. Binder Security Boundary

- `BridgeBinderService` validates caller UID and enforces that the host APK signing certificate SHA-256 matches the build-time expected digest.
- The daemon control channel binds a single-instance abstract socket (`@io.github.lengsukq.opaldesk.daemon.ctl`) so duplicate daemon processes cannot allocate competing displays.
- The host validates daemon responses and restricts operations to declared protocol transaction codes.
- Optional Root enhancements apply only explicitly requested compatibility flags; normal runtime loops always execute as `uid=2000` (`shell`). Failed system-setting writes are never treated as successful activation.
- In-app updates verify download SHA-256 digests and package identity; Android enforces signing certificate continuity during installation.

## 7. Cross-Device Output

The daemon's remote session layer handles authorization, encoding, input forwarding, audio streaming, file transfer, and clipboard/notification messages. LAN sessions use TLS with certificate fingerprint pinning; browser clients connect over WebSocket; wired USB desktop connections tunnel over local ADB port forwarding.

Receivers span Android (`receiver/`), native macOS (`ZDesk.app`), Windows Tauri v2 (`windows/`), and Web Cast (`site/cast/`). Clients share wire protocols while adapting hardware decoding, clipboard, file browsing, notifications, split audio, camera, and microphone features to each platform's capabilities and OS permissions.

## 8. Compatibility & Testing Practices

Core state machines, geometry calculations, and policy rules are kept in pure JVM-testable classes whenever possible. Automated suites reside in `bridge/test/`, `helper/test/`, `receiver/test/`, `site/cast/test/`, `macos/OpalDeskMac/Tests/`, and `windows/`.

Known device-level considerations:
- OEM ROMs vary in cross-display Activity launch rules, input injection allowances, and display power controls.
- Wired Display Stability Compatibility Mode requires reconnecting the monitor after toggling.
- DRM-protected video surfaces may be blocked from capture or secondary-display presentation by Android.
- Always record device model, Android API level, ROM build, monitor/connection path, and enabled compatibility switches when reporting hardware compatibility observations.

## 9. Key Source Locations

- Daemon entry point & config: `bridge/src/io/github/lengsukq/opaldesk/daemon/OpalDeskDaemon.java`
- Display & window geometry: `bridge/src/io/github/lengsukq/opaldesk/daemon/DisplayGeometryUtil.java`
- Compositor & virtual display pool: `bridge/src/io/github/lengsukq/opaldesk/daemon/compositor/`
- Input routing: `bridge/src/io/github/lengsukq/opaldesk/daemon/input/`
- Platform adapters: `bridge/src/io/github/lengsukq/opaldesk/daemon/platform/`
- Binder & signature verification: `bridge/src/io/github/lengsukq/opaldesk/daemon/ipc/`
- Android workspace UI: `helper/src/io/github/lengsukq/opaldesk/compositor/`
- Remote streaming protocol: `bridge/src/io/github/lengsukq/opaldesk/daemon/stream/`, `site/cast/js/`
