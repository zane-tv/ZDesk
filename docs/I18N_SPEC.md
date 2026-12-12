# ZDesk Cross-Client Internationalization (I18N) Specification

Applies to the current repository source baseline (**1.0.37**). This document defines the localization strategy across the ZDesk Android Core Host, Android Receiver (`OpalCast`), native macOS (`ZDesk.app`), Windows Tauri client, Web Cast (`site/cast/`), and the marketing showcase site (`site/`).

## 1. Supported Languages & Locale Resolution

- **Primary Languages**: **Vietnamese** (`vi`) and **English** (`en`) across all platforms (Android Host, Android Receiver, macOS, Windows, Web Cast, and Product Site).
- **Additional Compatibility Locale**: Simplified Chinese (`zh-Hans` / `zh`) catalog parity is retained on Android and macOS where legacy locale bundles exist.
- **Default Policy**: `Follow System` (follows the OS or browser locale automatically).
- **Locale Tag Mapping**:
  - Tags starting with `vi` (`vi`, `vi-VN`, `vi_VN`) resolve to **Vietnamese**.
  - On clients that retain Simplified Chinese bundles, tags starting with `zh` (`zh-CN`, `zh-Hans`, `zh-TW`, `zh-HK`, `zh-SG`) resolve to Simplified Chinese; on bilingual `en`/`vi` clients (Web Cast, Windows, Product Site), non-Vietnamese locales fall back cleanly to **English**.
  - All other language tags fall back to **English**.
- **Manual Override**: Every client allows users to override the language explicitly in Settings / top navigation and persists the selection locally.

Resolution order:

1. Read the client's persisted explicit language override.
2. If explicitly set (`vi`, `en`, or supported legacy locale), use that language directly.
3. Otherwise read the system/browser locale (`vi*` -> Vietnamese; otherwise fallback to English, or Simplified Chinese where supported).

## 2. Client Localization Boundaries

- **Android Host (`:helper`)**: Uses Android resources (`values-vi`, `values`, `values-zh`) and in-app language preference persistence, bundled with **Be Vietnam Pro** for sharp Vietnamese diacritics.
- **Android Receiver (`:receiver`)**: Manages its own localization preferences and `values-vi` / `values` resources independently.
- **macOS (`macos/OpalDeskMac/`)**: Uses SwiftPM bundle localization (`vi.lproj`, `en.lproj`, `zh-Hans.lproj`) validated by `OpalLocalizationTests` for 100% key parity.
- **Web Cast & Windows**: Share `site/cast/js/i18n.js` (`site/cast/js/locales/en.js` and `site/cast/js/locales/vi.js`), plus Rust-side `windows/src-tauri/src/i18n.rs` for native tray, dialogs, and errors; Windows syncs the shared Web frontend into `windows/dist/` prior to packaging.
- **Product Showcase Site**: `site/index.html`, `site/overview.html`, `site/app_data.js`, and `site/experience/*` maintain bilingual English/Vietnamese UI strings with a persistent `EN | VI` switcher.

When adding or editing UI copy, verify narrow-screen layouts, button truncation, Vietnamese diacritic legibility, shortcut labels, and accessibility strings across all affected clients.

## 3. Core Terminology Glossary

| English | Vietnamese (ZDesk Standard) |
| --- | --- |
| Follow System | Theo hệ thống |
| Vietnamese | Tiếng Việt |
| English | English |
| Console | Bảng điều khiển |
| Desktop Workstation | Bàn làm việc |
| Stage Manager | Sắp xếp tầng |
| Trackpad | Bàn di chuột |
| Activate Engine | Kích hoạt động cơ |
| Wireless Cast | Truyền màn hình không dây |
| Standalone Window | Cửa sổ độc lập |
| Host Screen Off | Tắt màn hình máy chủ |
| Control Center | Trung tâm điều khiển |
| Notification Center | Trung tâm thông báo |
| Media Controls | Điều khiển phương tiện |
| BLE Nearby Discovery | Khám phá gần qua BLE |
| Diagnostics Log | Nhật ký chẩn đoán |
| Report Issue | Báo lỗi / Phản hồi |

Keep technical identifiers and standards untranslated: `ZDesk`, `OpalCast`, `DeX`, `Wayland`, `WebCodecs`, `VirtualDisplay`, `ADB`, `Shizuku`, `mDNS`, `H.264`, `HEVC`, `AAC`, `APK`, `USB-C`, `HDMI`, `FPS`, and `DPI`.
