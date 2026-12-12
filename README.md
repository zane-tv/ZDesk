**Tiếng Việt** | [English](./README.en.md)

# <img src="site/assets/zdesk-icon-squircle.png" alt="ZDesk Icon" width="46" height="46" align="top" /> ZDesk

> **Trạm làm việc màn hình rời & truyền màn hình đa nền tảng phong cách Liquid Glass cho Android và macOS**  
> [Mã nguồn `zane-tv/ZDesk`](https://github.com/zane-tv/ZDesk) · [Hướng dẫn sử dụng](docs/USER_GUIDE.md) · [Kiến trúc cửa sổ](docs/ANDROID_WINDOW_ENGINE_DESIGN.md) · [Nhật ký thay đổi](CHANGELOG.md) · [Giấy phép & Nguồn mở](THIRD_PARTY_NOTICES.md)

<p align="center">
  <img src="site/assets/zdesk-wallpaper.jpg" alt="ZDesk Liquid Glass Obsidian-Sapphire Wallpaper" width="100%" />
</p>

**ZDesk** là phiên bản tùy biến sâu giao diện, nhận diện và bản địa hóa tiếng Việt dựa trên [OpalDesk](https://github.com/lengsukq/OpalDesk). Dự án biến điện thoại/máy tính bảng Android thành bàn làm việc đa cửa sổ thực thụ trên màn hình rời (USB-C / DisplayPort Alt Mode) hoặc truyền màn hình độ trễ thấp sang macOS (`ZDesk.app`) — không cần Root, không phụ thuộc Freeform độc quyền của hãng.

> **Tương thích hoàn toàn với tiến trình nền gốc:** ZDesk giữ nguyên mã gói Android (`io.github.lengsukq.opaldesk`), daemon (`opaldesk.jar`) và bundle ID macOS (`io.github.lengsukq.opaldesk.mac`) để mọi kịch bản kích hoạt ADB/Shizuku và giao thức truyền màn hình hoạt động liền mạch.

---

## Điểm nổi bật của ZDesk

### 1. Ngôn ngữ thiết kế Liquid Glass (Obsidian-Sapphire)
- **Hệ thống màu đồng bộ Android & macOS**: Nền kính mờ Obsidian sâu, điểm nhấn Xanh Cobalt / Sapphire (`#2563EB` / `#60A5FA`), viền kính tinh tế và độ tương phản chữ cao ở cả chế độ Sáng lẫn Tối.
- **Bộ nhận diện ZDesk mới**: Biểu tượng monogram chữ **"Z"** dạng lăng kính kính chồng lớp (*Layered Glass Prism*) đầy đủ Android Adaptive Icon (`mdpi`–`xxxhdpi` + biểu tượng đơn sắc *Themed Icon*) và macOS `AppIcon.icns`, đi kèm hình nền Liquid Glass mặc định độ phân giải 1080p.
- **Typography tối ưu tiếng Việt**: Tích hợp bộ chữ **Be Vietnam Pro** (SIL OFL) giúp hiển thị dấu thanh tiếng Việt sắc nét trên màn hình điện thoại và màn hình rời 1080p/120Hz.

### 2. Việt hóa thuần Việt toàn diện (`Theo hệ thống`)
- Hỗ trợ đầy đủ **4 lựa chọn ngôn ngữ**: `Theo hệ thống` (mặc định), `Tiếng Việt`, `English`, `简体中文` trên cả Android và macOS.
- Tự động nhận ngôn ngữ hệ thống (`vi*` → Tiếng Việt, `zh*` → 简体中文, các ngôn ngữ khác → English).
- Toàn bộ thuật ngữ giao diện được Việt hóa nhất quán (*Bàn di chuột*, *Thanh ứng dụng*, *Trung tâm điều khiển*, *Bàn làm việc*, *Truyền màn hình*, *Bảng điều khiển*…), chỉ giữ lại các ký hiệu kỹ thuật chuẩn (`HDMI`, `USB-C`, `FPS`, `DPI`, `ADB`, `HEVC`, `H.264`).
- Dọn sạch các chuỗi tiếng Trung mã hóa cứng trên Bàn di chuột, cấu hình độ phân giải và bảng điều khiển.

### 3. Tinh chỉnh 4 bề mặt giao diện chính
| Bề mặt | Cải tiến trong ZDesk |
| --- | --- |
| **Bàn làm việc màn hình rời** | Thanh tiêu đề cửa sổ thanh thoát hơn (`32dp`), mở rộng Trung tâm điều khiển (`404dp`) và thanh bên Cài đặt (`244dp`) chống cắt chữ tiếng Việt, hình nền Liquid Glass mặc định với hiệu ứng làm mờ thời gian thực. |
| **Bàn di chuột điện thoại** | Mở rộng vùng cảm ứng ở chế độ xoay ngang (`2.05:1`), đưa nút **Làm tối** (*Dim Pad*) ra thanh thao tác nhanh 1 chạm ngay cạnh **Bàn phím** và **Quay lại**, dọn sạch nhãn chữ Trung. |
| **Bảng điều khiển điện thoại** | Thẻ kính mờ gọn gàng, nhận diện ZDesk đồng bộ, bộ chọn 4 ngôn ngữ không bị vỡ bố cục, nhãn hồ sơ và cấu hình màn hình thuần Việt. |
| **Ứng dụng macOS (`ZDesk.app`)** | Đổi tên & biểu tượng thành `ZDesk.app`, đồng bộ bảng màu Obsidian-Sapphire Liquid Glass, bản địa hóa đầy đủ `vi.lproj` (1.010 chuỗi), hỗ trợ kết nối USB ADB & mạng LAN độ trễ thấp. |

---

## Nền tảng & Thành phần

| Thành phần | Môi trường | Vai trò |
| --- | --- | --- |
| **ZDesk Android (máy chủ)** | Android 11–17 (API 30–37) | Bàn làm việc cục bộ, màn hình rời USB-C, quản lý cửa sổ/đầu vào, phát truyền màn hình |
| **ZDesk macOS (`ZDesk.app`)** | macOS 14+ (Apple Silicon / Intel) | Ứng dụng nhận màn hình bản địa viết bằng Swift 6, hỗ trợ USB ADB và mạng LAN |
| **Bộ thu Android (`receiver`)** | Android 5.0+ (API 21+) | Ứng dụng nhận màn hình độc lập trên điện thoại/máy tính bảng khác |
| **Bộ thu Windows / Web** | Windows 10/11 x64 / Trình duyệt WebCodecs | Tauri v2 (Windows) và giao diện WebCast qua mạng LAN |

---

## Hai chế độ làm việc trên một lõi cửa sổ

| Chế độ Bàn làm việc (Desktop) | Chế độ Sắp xếp tầng (Stage Manager) |
| --- | --- |
| Cửa sổ tự do, biểu tượng màn hình, tiện ích & Thanh ứng dụng | Nhóm tác vụ tập trung & Thanh ứng dụng tự ẩn |
| Kéo, đổi kích thước, bám cạnh, phóng to & lưu bố cục | Tự động bám cạnh, chia đôi màn hình & ghi nhớ nhóm ứng dụng |
| Tùy chỉnh tỉ lệ hiển thị độc lập cho từng ứng dụng | Chuyển nhanh giữa các nhóm công việc ở thanh bên |

---

## Kiến trúc mã nguồn

- **`bridge`**: Tiến trình nền Java thuần chạy ở quyền `shell` (`uid=2000`). Quản lý phiên cửa sổ, cụm `VirtualDisplay`, định tuyến đầu vào, màn hình rời và giao tiếp Binder/Socket có xác thực chữ ký APK.
- **`helper`**: Ứng dụng chủ Android (Jetpack Compose). Bao gồm Bảng điều khiển, Bàn làm việc, Bàn di chuột, Trung tâm điều khiển, Cài đặt và các tài nguyên đa ngôn ngữ (`values-vi`, `values`, `values-zh`).
- **`macos/OpalDeskMac`**: Ứng dụng macOS bản địa Swift 6 (`OpalDeskCore` + `OpalDeskMac`) với đầy đủ tài nguyên `vi.lproj`, `en.lproj`, `zh-Hans.lproj`.
- **`receiver` / `windows` / `site` / `plugins`**: Các thành phần bộ thu phụ, trang web tĩnh và plugin chính thức kế thừa từ upstream.

---

## Hướng dẫn tự biên dịch & cài đặt

### Yêu cầu môi trường
- **Android**: JDK 21, Android SDK (`platforms;android-37` / `build-tools;37.0.0`).
- **macOS**: macOS 14+, Swift 6 toolchain (`xcode-select --install` hoặc Xcode).

### 1. Chạy kiểm thử tự động (Android JVM)
```bash
./gradlew :bridge:test :helper:testDebugUnitTest
```

### 2. Tạo khóa ký cá nhân (giữ ngoài kho Git) & biên dịch bản Release Android
> **Lưu ý bảo mật:** Không bao giờ đưa tệp `.p12`, mật khẩu khóa ký hay `local.properties` lên Git.

```bash
# Tạo keystore cá nhân bên ngoài thư mục git (hoặc dùng ./scripts/init-signing.sh)
mkdir -p ../.keystore
keytool -genkeypair -v -storetype PKCS12 \
  -keystore ../.keystore/zdesk-release.p12 \
  -alias opaldesk -keyalg RSA -keysize 4096 -validity 36500

# Tạo symlink vào thư mục dự án (đã được .gitignore)
ln -sf "$(pwd)/../.keystore/zdesk-release.p12" opaldesk.p12

# Khai báo mật khẩu trong local.properties (đã được .gitignore):
# opaldesk.keystore.password=<MẬT_KHẨU_CỦA_BẠN>

# Biên dịch bản Release (tự động đồng bộ opaldesk.jar khớp chữ ký)
./gradlew :helper:assembleRelease
```
Tệp APK sau khi ký nằm tại: `helper/build/outputs/apk/release/helper-release.apk`.

Khi chuyển từ bản phát hành chính thức sang bản tự ký lần đầu, gỡ bản cũ một lần duy nhất rồi cài APK mới và kích hoạt daemon bằng `start_opaldesk.sh`:
```bash
adb uninstall io.github.lengsukq.opaldesk
adb install -r helper/build/outputs/apk/release/helper-release.apk
adb push start_opaldesk.sh /data/local/tmp/start_opaldesk.sh
adb shell sh /data/local/tmp/start_opaldesk.sh
```
Các lần cập nhật ZDesk về sau dùng chung keystore có thể cài đè trực tiếp (`adb install -r`) mà không mất dữ liệu hay thiết lập.

### 3. Biên dịch & đóng gói ứng dụng macOS (`ZDesk.app`)
```bash
./scripts/build-macos-app.sh
```
Ứng dụng hoàn chỉnh nằm tại `build/out/ZDesk.app` (kèm `AppIcon.icns`, `vi.lproj`, `en.lproj`, `zh-Hans.lproj`). Để cài vào máy Mac:
```bash
rm -rf /Applications/ZDesk.app
cp -R build/out/ZDesk.app /Applications/ZDesk.app
```

---

## Tài liệu tham khảo

- [Hướng dẫn sử dụng](docs/USER_GUIDE.md)
- [Thiết kế lõi cửa sổ Android](docs/ANDROID_WINDOW_ENGINE_DESIGN.md)
- [Quy chuẩn đa ngôn ngữ](docs/I18N_SPEC.md)
- [Nhật ký thay đổi](CHANGELOG.md)
- [Thông báo mã nguồn bên thứ ba](THIRD_PARTY_NOTICES.md)

---

## Giấy phép & Ghi nhận nguồn gốc

- **ZDesk** được phát hành theo giấy phép **[MIT License](LICENSE)**.
- Dự án được phát triển và tùy biến từ **[OpalDesk](https://github.com/lengsukq/OpalDesk)** (MIT License), có tiền thân từ **[ExtBridge](https://github.com/duppjuzo/ExtBridge)**.
- Bộ phông chữ **Be Vietnam Pro** sử dụng theo giấy phép **SIL Open Font License 1.1**. Xem chi tiết toàn bộ thư viện bên thứ ba tại [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
