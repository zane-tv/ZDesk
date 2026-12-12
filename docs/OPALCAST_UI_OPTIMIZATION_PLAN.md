# Cross-Client Casting Layout & Interaction Optimization Plan

Goal: Allow a single companion/receiver client (`ZDesk.app` on macOS, Windows, Web Cast, Android Receiver) to maintain concurrent connections to multiple ZDesk Android hosts while streaming video from one active host at a time. Device management, file transfers, notifications, and other background tasks must stay bound to their owning device and never break when switching the active cast stream. Interaction semantics stay uniform across macOS, Windows, Web, and Android while respecting native platform conventions.

## Feedback Triage & Scope

- **Metrics & Host Polish (Tracked Issue #6)**: Prioritize opt-in live/average FPS, wireless latency, and DPI controls on receivers. Close-window flicker, desktop topbar/wallpaper/theme polish, and duplicate search results remain tracked separately on the Android Host.
- **Host Screen Off vs. Lock Screen (Tracked Issue #3)**: Clearly distinguish **Host Screen Off**, **Lock Screen**, and **Stop Casting** in UI labels and state badges. Do not promise continuous streaming after a hardware lock screen without hardware-specific verification.
- **Scaling, Rotation & Resize Lifecycle (Tracked Issues #7, #8, #13)**: Verify per-app resolution/DPI, host rotation policies, and window resize/fullscreen transitions without forcing unnecessary app reloads; attribute defects to the right layer and verify visible results across all four clients.
- **Pointer & Multi-Touch Behavior (Tracked Issues #9–#12)**: Verify left-button drag, per-window touch ownership, cursor-centered `Ctrl+Scroll` zoom, and single-app multi-touch by reproducing concrete cases first before altering global input injection.
- **Region Screenshots (Tracked Issue #14)**: Scheduled after core interaction stability; respect OS capabilities without promising global hijacking of OS-reserved shortcuts.
- **Historical Regressions (Tracked Issues #4, #5)**: Keep tablet-to-remote-Chrome touch behavior (#4) as a regression reference rather than misclassifying it as a Web Cast bug; host wallpaper and topbar improvements (#5) are already addressed on the host.

## P0: Device Ownership, Usable Layout & Consistent Interaction

Follow a clean **Device List -> Selected Device Details -> Cast & Tools** hierarchy. Clicking a device row selects that device; the detail pane highlights one primary Cast action while grouping Apps, Files, Notifications, and Connection controls secondarily. Adopt a cohesive Liquid Glass visual language (20–24pt rounded primary cards, two translucent layers with subtle specular rims and light shadows, never blurring live video surfaces; fall back to high-contrast solid surfaces under Reduced Transparency or low-power/legacy browser modes). Never sacrifice Android Back navigation, desktop `Tab`/`Esc` focus traversal, or narrow-screen touch ergonomics for visual uniformity. Keep Windows aligned with the shared Web Cast workspace and verify 120%/150% Windows DPI scaling separately.

| Area | Design Approach | Acceptance Criteria |
| --- | --- | --- |
| Device Hub | Left/top device list + active device detail pane; separate **Connected in Background** from **Actively Casting**. Bind recent apps, notifications, clipboard, and file windows by stable device ID rather than display name or IP. | Two devices with identical names coexist cleanly; starting a cast on Device B never moves or cancels Device A's file transfers. |
| Cast Switching & Recovery | Bind stream controls to the active session with explicit switch, stop, and retry actions. Preserve device rows and context when offline; validate target identity on reconnect instead of silently jumping to another host. | While Device A casts and transfers files, switch cast to Device B: Device A's transfer continues uninterrupted; Device B reconnects back to Device B with consistent state and zero duplicate connections. |
| Toolbar & Narrow Viewports | Fixed action order: Back/Devices, Fullscreen, Input, Display, Audio, More. Collapse secondary controls into an overflow menu on narrow screens without squeezing core buttons or obstructing video, Dock, or drop zones. | Narrow desktop windows, portrait/landscape phones, fullscreen, safe areas, and large text scales all retain clean access to exit, switch, and stop without clipping or duplicate bars. |
| Modals & Focus | `Tab`/`Shift+Tab`, `Esc`, and Android Back apply only to the foreground modal; dismissing restores prior focus; opening a modal pauses cast hotkeys and underlying device forwarding. Device-level **Close All** scopes strictly to the selected device. | Open file preview and nested confirmation dialogs on Device A; dismissing unwinds focus cleanly while keyboard navigation never leaks into the remote stream. |
| Input & Window Lifecycle | Guarantee key/pointer press and release events route back to the originating session. Verify composite mouse buttons, multi-window touch, and disconnect key-release cleanup across both system injection and `/dev/uhid`. Resizing must not silently alter DPI or restart apps. | Left-drag + middle-click + release, dual-finger same/cross-window touch, disconnect without stuck keys, and rotation/fullscreen exit all preserve draft text, focus, and window continuity. |

## P1: Display Controls, Telemetry & Device Tools

Current telemetry audit: Web/Windows share a toolbar where FPS can come from stream config or decoder stats; Android displays decoded FPS and resolution; macOS displays FPS, RTT, bitrate, and resolution. Standardize metric definitions before redesigning layouts. **Host Screen Off** must only show *Active* after host confirmation (otherwise *Sent*), clearing session state upon disconnect.

- Clearly distinguish **Display Scale** (remote DPI), **Video Resolution** (stream pixels), **Fit / Actual Size** (client viewport scaling), and **App Content Zoom**. Query host capabilities first, disable unsupported controls with an explanation, expose Reset to Default, and state clearly when a change requires reconnect.
- Keep the telemetry overlay off by default with selectable FPS and latency readouts; label whether FPS is decoded/rendered vs. network RTT, show the averaging window, display `—` when unavailable (never fake `0`), reset sampling on session switch, and avoid full-window redraws per frame.
- Reuse consistent device-scoped semantics across Files, APK install, Notifications, and Clipboard; display owner, progress, paused/failed states, and retry actions without dropping items offline.
- Place Screen Off / Lock Screen under device actions with explicit descriptions; **Stop Casting** ends only the active video stream. Verify on devices both supporting and not supporting physical screen-off without silently dropping the cast on failure.

## P2: Optional Advanced Polish

- **Region Screenshots**: Enter selection mode, drag-select, cancel with `Esc`/Back, confirm and show saved location; offer OS-permitted shortcuts on macOS/Windows and menu triggers on Web/Android.
- **Purposeful Motion**: Animate only state transitions that aid comprehension, honor Reduce Motion preferences, and never regress time-to-first-frame or input latency. Reproduce window-close flicker on host builds before altering Surface lifecycles.
- **Additional Gestures**: Expand gestures only after confirming touch and scaling behavior per platform; always preserve OS back gestures, text selection, wheel scrolling, and native app gestures.

## Four-Client Verification Status & Matrix

### Recent Engineering Milestones

- Android background connections deduplicate by full certificate fingerprint after authentication, bind verified routes to the same host identity, keep active management channels alive, and try alternate verified routes when offline.
- macOS downloads reserve destination paths when queued, bind explicit overwrite grants to current file metadata, guard cross-device saves, and use atomic non-clobbering moves for normal downloads.
- Android downloads enforce a 120-second no-progress stall timeout and retain resumable checkpoints across transient drops while handling protocol errors, invalid offsets, and local I/O failures distinctly.
- Android notification and transfer lists use stable-ID adapters and restore in-process clipboard routing across image picker round-trips.
- Host glass translucency computes opacity with theme and text-contrast guards, and preview sheets reuse window close/restore animation timings.

### Verification Matrix

| Client | Required Manual & Automated Checks |
| --- | --- |
| macOS (`ZDesk.app`) | Native window resize/fullscreen, per-device app picker with real icons & Close All, keyboard focus restoration, Finder WebDAV mount & file window isolation, mixed mouse/trackpad gestures. |
| Windows | Beyond shared Web Cast tests, verify native Tauri shell windowing, keyboard/gamepad routing, 120%/150% DPI scaling, and native file dialogs on real Windows hardware. |
| Web Cast | 320 / 768 / 1280 CSS px viewports, 200% browser zoom, fullscreen & permission denials, `Tab`/`Esc`, browser Back/Forward, audio permission retries, and reconnect recovery. |
| Android Receiver | Narrow phones, portrait/landscape tablets, system Back gesture, touch & external mouse/keyboard, large system font scaling, display cutouts/safe areas, and fullscreen exit. |

Execution order: land P0 changes with automated test coverage first; verify pairing -> background transfer -> cast switching -> reconnect across two real host devices; then complete P1 and P2. Use unsaved text inside a remote editor to confirm rotation, window resize, and fullscreen exit preserve the same task, text, focus, and pointer accuracy. Track each platform's status transparently as *Source Checked / Tests Passing / Built / Pending Hardware QA*.
