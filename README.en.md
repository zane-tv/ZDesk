[Tiếng Việt](./README.md) | **English**

# <img src="site/assets/zdesk-icon-squircle.png" alt="ZDesk Icon" width="46" height="46" align="top" /> ZDesk

> **Liquid Glass Android Desktop Workstation & Native macOS Casting Client with Full Vietnamese Localization**  
> [Repository `zane-tv/ZDesk`](https://github.com/zane-tv/ZDesk) · [User Guide](docs/USER_GUIDE.md) · [Window Engine Architecture](docs/ANDROID_WINDOW_ENGINE_DESIGN.md) · [Changelog](CHANGELOG.md) · [Third-Party Notices](THIRD_PARTY_NOTICES.md)

<p align="center">
  <img src="site/assets/zdesk-wallpaper.jpg" alt="ZDesk Liquid Glass Obsidian-Sapphire Wallpaper" width="100%" />
</p>

**ZDesk** is a customized personal build of [OpalDesk](https://github.com/lengsukq/OpalDesk) featuring a unified **Obsidian-Sapphire Liquid Glass** design system, custom **ZDesk** visual identity, ergonomic external-display and trackpad refinements, and comprehensive **Vietnamese** localization across both Android and macOS (`ZDesk.app`). It runs standard Android apps in multi-window desktop sessions on dedicated VirtualDisplays (local, USB-C DisplayPort Alt Mode external monitors, or low-latency macOS casting) without requiring Root or OEM Freeform mode.

> **100% Daemon & Package Compatibility:** ZDesk intentionally preserves the upstream Android package ID (`io.github.lengsukq.opaldesk`), shell daemon (`opaldesk.jar`), and macOS bundle identifier (`io.github.lengsukq.opaldesk.mac`) so activation scripts, ADB bridges, and wire protocols remain fully compatible.

---

## Highlights

### 1. Unified Obsidian-Sapphire Liquid Glass Aesthetic
- **Synchronized Android & macOS visual tokens**: Deep obsidian translucent surfaces, Cobalt/Sapphire accents (`#2563EB` light / `#60A5FA` dark), specular hairline rims, and high-contrast typography in both Light and Dark modes.
- **Custom ZDesk Brand System**: Layered Glass Prism **"Z"** icon packaged as Android Adaptive Icons (`mdpi`–`xxxhdpi` + monochrome themed icon) and macOS `AppIcon.icns`, paired with a custom 1080p Liquid Glass default wallpaper.
- **Crisp Vietnamese Typography**: Bundles **Be Vietnam Pro** (SIL OFL 1.1) on Android so Vietnamese diacritics remain razor-sharp on phone screens and 1080p/120Hz external displays.

### 2. Full Vietnamese Localization (`Follow System` Default)
- Supports **4 language options** on Android and macOS: `Follow System` (default), `Tiếng Việt`, `English`, and `简体中文`.
- Automatically follows the OS locale (`vi*` → Vietnamese, `zh*` → Simplified Chinese, all other locales → English).
- Eliminates hardcoded Chinese UI labels across the Phone Trackpad, display/resolution presets, and profile slots.

### 3. Refinements Across All 4 UI Surfaces
| Surface | ZDesk Enhancements |
| --- | --- |
| **External Desktop Workstation** | Sleeker `32dp` window titlebars, widened Control Center (`404dp`) and Settings sidebar (`244dp`) to prevent Vietnamese text clipping, and a real-time blurred Liquid Glass default wallpaper. |
| **Phone Trackpad** | Expanded landscape touch pad (`2.05:1` ratio), 1-tap **Dim Pad** promoted onto the quick bar alongside **Keyboard** and **Back**, and fully localized controls. |
| **Phone Console** | Cleaner Liquid Glass cards, unified ZDesk branding, compact 4-option language picker, and localized resolution/profile presets. |
| **macOS Client (`ZDesk.app`)** | Rebranded native Swift 6 `ZDesk.app` bundle with Obsidian-Sapphire Liquid Glass tokens, complete `vi.lproj` catalog (1,010 keys), and USB ADB / LAN low-latency casting. |

---

## Platforms & Components

| Component | Runtime | Role |
| --- | --- | --- |
| **ZDesk Android Host (`helper` + `bridge`)** | Android 11–17 (API 30–37) | Local/external multi-window workstation, VirtualDisplay shell daemon, casting sender |
| **ZDesk macOS Client (`ZDesk.app`)** | macOS 14+ | Native Swift 6 desktop receiver with USB ADB and LAN discovery |
| **Android Receiver (`receiver`)** | Android 5.0+ (API 21+) | Standalone Android receiver app |
| **Windows / Web Receivers** | Windows 10/11 x64 / WebCodecs browsers | Tauri v2 client and zero-install LAN web receiver |

---

## Build & Installation

### Requirements
- **Android**: JDK 21, Android SDK (`platforms;android-37`, `build-tools;37.0.0`).
- **macOS**: macOS 14+, Swift 6 toolchain (`xcode-select --install` or Xcode).

### 1. Run Android Unit Tests
```bash
./gradlew :bridge:test :helper:testDebugUnitTest
```

### 2. Configure Personal Release Signing (Outside Git) & Build Release APK
> **Security Note:** Never commit `.p12` keystores, passwords, or `local.properties` to Git.

```bash
mkdir -p ../.keystore
keytool -genkeypair -v -storetype PKCS12 \
  -keystore ../.keystore/zdesk-release.p12 \
  -alias opaldesk -keyalg RSA -keysize 4096 -validity 36500

ln -sf "$(pwd)/../.keystore/zdesk-release.p12" opaldesk.p12
# Add opaldesk.keystore.password=<YOUR_PASSWORD> to gitignored local.properties

./gradlew :helper:assembleRelease
```
The signed APK is written to `helper/build/outputs/apk/release/helper-release.apk` with a signature-matched `assets/opaldesk.jar` daemon embedded.

For the initial switch from an upstream release build, uninstall once, install your signed APK, and bootstrap the daemon:
```bash
adb uninstall io.github.lengsukq.opaldesk
adb install -r helper/build/outputs/apk/release/helper-release.apk
adb push start_opaldesk.sh /data/local/tmp/start_opaldesk.sh
adb shell sh /data/local/tmp/start_opaldesk.sh
```
Future updates signed with the same personal keystore install in place (`adb install -r`) without losing settings.

### 3. Build & Package macOS `ZDesk.app`
```bash
./scripts/build-macos-app.sh
cp -R build/out/ZDesk.app /Applications/ZDesk.app
```

---

## Project Documentation

- [User Guide](docs/USER_GUIDE.md)
- [Android Window Engine Implementation Notes](docs/ANDROID_WINDOW_ENGINE_DESIGN.md)
- [Cross-Client I18N Spec](docs/I18N_SPEC.md)
- [Changelog](CHANGELOG.md)
- [Third-Party Notices](THIRD_PARTY_NOTICES.md)

---

## License & Attribution

- **ZDesk** is licensed under the **[MIT License](LICENSE)**.
- Built on **[OpalDesk](https://github.com/lengsukq/OpalDesk)** (MIT License), originally derived from **[ExtBridge](https://github.com/duppjuzo/ExtBridge)**.
- Bundles **Be Vietnam Pro** under the **SIL Open Font License 1.1**. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for complete third-party notices.
