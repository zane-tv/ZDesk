# ZDesk Companion & Receiver In-App Updates

Scope: Android Receiver (`:receiver`), macOS (`ZDesk.app`), and Windows Tauri client. Web Cast does not provide a native installer update entry point; the Android Core Host (`:helper`) keeps its existing update flow.

## Release Contract

Updates are served from **`zane-tv/ZDesk` GitHub Releases** (`https://github.com/zane-tv/ZDesk/releases`). Because individual platform workflows may publish independently, clients must **not** rely solely on `/releases/latest` or the newest repository tag. Instead, scan stable releases in descending version order and pick the highest release that carries the required asset for the current platform — skipping drafts, prereleases, plugin-only tags, missing assets, debug builds, and unsigned builds. Only strict numeric versions (`vX.Y.Z`) are accepted; compare numeric segments rather than lexicographic strings, and strictly reject downgrades.

| Platform | Expected Release Asset |
| --- | --- |
| Android Receiver | `OpalCast_vX.Y.Z.apk` (standalone package `io.github.lengsukq.opalcast`) |
| macOS | `ZDesk_vX.Y.Z-macos.zip` (or legacy `OpalCast_vX.Y.Z-macos.zip`) containing the `.app` bundle |
| Windows x64 | `OpalCast_vX.Y.Z-windows-x64-setup.exe` or `OpalCast_vX.Y.Z-windows-x64.msi` |

Release tags and embedded application versions should match; single-platform release scripts allow specifying a target tag, but clients must never bypass post-download version verification. Future releases may additionally publish a per-platform JSON manifest specifying version, architecture, SHA-256 digest, byte size, and installer type.

## P0 — Target Update Requirements

The items below describe the target design; currently implemented behavior and remaining validation scope are detailed in **Current Implementation** below.

- Display the current version under Settings / About, allow manual checks, and present release notes, download size, and a download trigger when a newer stable build is found; background check failures must never interrupt active casting.
- Follow consistent UX: non-blocking checks, dismissible prompts, deduplicated concurrent requests, clear timeouts, retries, and explicit progress states. Startup checks notify only and never auto-install.
- Restrict downloads exclusively to official `zane-tv/ZDesk` GitHub Release URLs and trusted HTTPS redirects; validate repository, product, platform, version, architecture, and filename strictly. Support cancellation, progress tracking, private temporary files, size bounds, and SHA-256 verification.
- **Android**: Support API 21+; verify package name, signing certificate set, and strictly higher `versionCode`; hand off to the Android system package installer for user confirmation.
- **macOS**: Verify the ZIP SHA-256 digest before presenting or extracting; verify bundle identifier, embedded version, and signature before any automated replacement; until a trusted Developer ID signing chain is configured, hand off cleanly to user confirmation in Finder rather than silently overwriting the running app.
- **Windows**: Prefer matching the installed installer type, verify download digest and signature where present, and require explicit user confirmation before launching the installer. Never allow Web Cast or remote cast streams to invoke native download/install commands.
- **Windows vs. Web**: Windows shares the `site/cast/` frontend but injects the native update UI exclusively inside Tauri desktop builds; static Web Cast deployments never include installer update UI or native commands.

## Current Implementation

The current build implements manual update checks (do not advertise planned automatic startup prompts, snooze timers, or silent installation as already shipped). Clients inspect the GitHub Releases list for a newer stable release carrying an exact asset match, valid SHA-256 digest, and valid byte size, skipping plugin releases, prereleases, and mismatched files.

| Platform | Implemented Behavior |
| --- | --- |
| Android Receiver | 256 MiB APK cap; 8 MiB release JSON cap; validates exact byte length, SHA-256 digest, package name, signing certificate set, and higher `versionCode`; hands off to the system installer. Canceling or leaving the screen aborts active HTTP connections and cleans up partial files; a verified APK can resume installation from About. |
| macOS (`ZDesk.app`) | 512 MiB ZIP cap; 8 MiB release JSON cap; enforces expected byte bounds during streaming download, computes SHA-256 incrementally with progress reporting, and cancels/cleans temporary directories when dismissed. Verified archives are saved to `Downloads` so the user can reveal in Finder, unzip, quit `ZDesk.app`, and replace it safely. |
| Windows | Native Tauri command re-queries official releases, matches the x64 `setup.exe` installer (MSI auto-selection not yet enabled), enforces size limits and SHA-256 verification, writes to a temporary path, and tracks progress/cancellation flags. Native installer signature verification and end-to-end Windows install flows require real Windows host validation. |
| Web Cast | Does not inject native update UI or invoke Tauri installer commands. |

Android and macOS restrict URLs strictly to trusted GitHub HTTPS origins and redirects; once canceled, installation handoff is suppressed.

Implementation files: `receiver/src/.../ui/CastUpdate.kt`, `macos/OpalDeskMac/Sources/OpalDeskMac/UI/CastUpdateView.swift`, `windows/src-tauri/src/update.rs`, and `windows/scripts/cast-update.js`.

## P1 — Verification Checklist

- Cover mixed multi-platform releases, host-only releases, older stable tags, prereleases, mismatched assets, version downgrades, digest mismatches, offline states, mid-download cancellations, signature mismatches, and rapid double-clicks.
- Ensure active casting sessions and file transfers are never interrupted or auto-restarted; exit and hand off only after explicit user confirmation.
- Validate via Android JVM tests and APK builds, macOS Swift tests and app builds, Windows Rust/frontend tests, and live end-to-end network update tests before declaring full release sign-off.
- Keep all update prompts and error states cleanly localized in English and Vietnamese, matching each platform's Settings conventions.
