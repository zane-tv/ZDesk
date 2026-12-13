[English](README.md) | **Tiếng Việt**

<p align="center">
  <img src="docs/assets/zdesk-poster.jpg" alt="ZDesk — Trạm làm việc đa màn hình phong cách Liquid Glass" width="100%" />
</p>

<h1 align="center">
  <img src="site/assets/zdesk-icon-squircle.png" alt="Biểu tượng ZDesk" width="42" height="42" align="absmiddle" />&nbsp; ZDesk
</h1>

<p align="center">
  <strong>Trạm làm việc đa cửa sổ không cần Root cho Android &amp; Hệ sinh thái truyền màn hình độ trễ thấp đa nền tảng</strong>
</p>

<p align="center">
  <a href="https://zane-tv.github.io/ZDesk/">Trang chủ</a> &nbsp;&middot;&nbsp;
  <a href="https://zane-tv.github.io/ZDesk/cast/">Web Cast</a> &nbsp;&middot;&nbsp;
  <a href="https://github.com/zane-tv/ZDesk/releases">Tải về (Releases)</a> &nbsp;&middot;&nbsp;
  <a href="docs/USER_GUIDE.vi.md">Hướng dẫn sử dụng</a> &nbsp;&middot;&nbsp;
  <a href="docs/ANDROID_WINDOW_ENGINE_DESIGN.md">Kiến trúc cửa sổ</a> &nbsp;&middot;&nbsp;
  <a href="CHANGELOG.md">Nhật ký thay đổi</a>
</p>

---

**ZDesk** biến điện thoại hoặc máy tính bảng Android (Android 11–17) thành một **trạm làm việc đa cửa sổ thực thụ** trên màn hình máy, màn hình rời USB-C / HDMI, hoặc truyền trực tiếp sang macOS (`ZDesk.app`), Windows, trình duyệt Web và thiết bị Android khác — **không cần Root**, không phụ thuộc chế độ Freeform độc quyền của từng hãng và không yêu cầu Dịch vụ Trợ năng (Accessibility).

Toàn bộ giao diện được thiết kế theo ngôn ngữ **Liquid Glass (Obsidian-Sapphire)** đồng nhất giữa Android và macOS, đi kèm bộ phông chữ **Be Vietnam Pro** sắc nét, cơ chế ẩn IP/số sê-ri bảo vệ quyền riêng tư mặc định và bản địa hóa **Tiếng Anh & Tiếng Việt** hoàn chỉnh.

---

## Tính năng cốt lõi

### 1. Lõi đa cửa sổ VirtualDisplay không cần Root (lên đến 120Hz)
- **Độc lập hoàn toàn với ROM hãng**: Mỗi ứng dụng chạy ở chế độ toàn màn hình chuẩn AOSP bên trong một `VirtualDisplay` riêng biệt, kết hợp trong một canvas GPU thống nhất — kéo thả cửa sổ mượt mà không cần gửi lệnh `resize` từng khung hình.
- **Tối ưu hiệu năng & pin**: Hỗ trợ tần số quét tự thích ứng LTPO / VRR lên đến **120Hz**, cơ chế ngủ đông `TaskSnapshot` theo thuật toán LRU (tự giải phóng VirtualDisplay cho cửa sổ nền để vượt giới hạn hiển thị Android 14+), và tùy chỉnh **tỉ lệ hiển thị / DPI độc lập** cho từng ứng dụng.

### 2. Hai chế độ làm việc: Bàn làm việc & Sắp xếp tầng (Stage Manager)
- **Chế độ Bàn làm việc (Desktop)**: Cửa sổ tự do với **thanh tiêu đề siêu gọn 22dp**, kéo thả mượt mà, đổi kích thước 8 hướng, bám cạnh chia đôi/tư màn hình, phóng to toàn màn hình, tiện ích màn hình Liquid Glass, thanh Dock tùy biến (hỗ trợ chế độ bong bóng nổi) và 5 hồ sơ cấu hình độc lập.
- **Chế độ Sắp xếp tầng (Stage Manager)**: Nhóm ứng dụng theo ngữ cảnh công việc, tự động gợi ý lấp vùng chia đôi/tư màn hình, kéo thả ứng dụng trực tiếp từ ngăn ứng dụng vào nhóm tác vụ và lưu bố cục tức thì.

### 3. Màn hình rời USB-C / HDMI & Bàn di chuột điện thoại
- **Cắm là chạy qua DisplayPort Alt Mode**: Tự động nhận màn hình ngoài qua USB-C / HDMI, tùy chọn độ phân giải, hướng hiển thị, tần số quét và chế độ tương thích ổn định cho màn hình có dây.
- **Bàn di chuột điện thoại tiện dụng**: Vùng cảm ứng ngang mở rộng (`2.05:1`), hỗ trợ thao tác đa chạm, cuộn mượt, chuột bay (air-mouse), nút **Làm tối bàn di (Dim Pad)** 1 chạm ngay thanh nhanh cạnh **Bàn phím** và **Quay lại** giúp tiết kiệm pin màn hình OLED.

### 4. Truyền màn hình độ trễ thấp đa nền tảng & Âm thanh tách luồng
- **macOS bản địa (`ZDesk.app`, Swift 6)**: Tự động khám phá qua mạng LAN (mDNS + ghim dấu vân tay TLS) hoặc kết nối USB ADB độ trễ cực thấp; hiển thị **biểu tượng ứng dụng Android thật** trong bộ chọn ứng dụng, trung tâm thiết bị, thanh menu và lối tắt; ẩn mặc định địa chỉ IP / số sê-ri (nhấn để xem), hỗ trợ gắn bộ nhớ điện thoại lên Finder qua WebDAV và quản lý nhiều thiết bị song song.
- **Windows, Web & Android Receiver**: Ứng dụng Windows Tauri v2 bản địa, [Web Cast](https://zane-tv.github.io/ZDesk/cast/) chạy ngay trên trình duyệt hỗ trợ WebCodecs không cần cài đặt, và bộ thu Android độc lập (Android 5.0+).
- **Truyền cửa sổ đơn lẻ & Tách luồng âm thanh**: Mở từng ứng dụng Android thành cửa sổ độc lập ngay trên máy tính, bộ đệm chống giật âm thanh tối ưu dự phòng cho tai nghe Bluetooth A2DP, ưu tiên chất lượng Wi-Fi `AC_VI` QoS, cùng tùy chọn phát âm thanh trên điện thoại (*Theo hệ thống* / *Loa ngoài* / *Tương thích tai nghe*) hoặc truyền sang thiết bị nhận.

### 5. Tắt màn hình máy chủ (Host Screen Off)
- Tắt hoàn toàn tấm nền hiển thị vật lý trên điện thoại Android trong khi phiên làm việc màn hình rời hoặc truyền màn hình vẫn hoạt động liên tục — giảm nóng máy, tiết kiệm pin và bảo vệ màn hình OLED khỏi lưu ảnh (kèm chế độ dự phòng an toàn khi phần cứng giới hạn).

### 6. Hệ sinh thái năng suất liền mạch & Đa ngôn ngữ
- **Đồng bộ Bảng nhớ tạm (Clipboard)** hai chiều (văn bản & hình ảnh) giữa Android và máy tính.
- **Trung tâm Thông báo (Notifications)**: Nhận, xem và thao tác thông báo Android trực tiếp trên bàn làm việc hoặc máy Mac/Windows.
- **Trình duyệt Tệp & Cài APK không dây**: Duyệt, tải lên/tải xuống tệp tốc độ cao có hỗ trợ nối tiếp khi gián đoạn, kéo thả tệp trực tiếp và cài đặt APK từ xa.
- **Thông số & Cấu hình máy trực tiếp (Hardware Telemetry)**: Theo dõi tức thời vi xử lý (SoC, số nhân, ABI), phiên bản Android/API, độ phân giải & tần số quét màn hình, phần trăm & nhiệt độ pin, địa chỉ IP mạng LAN được ẩn mặc định (chạm để xem) cùng thanh dung lượng **RAM** và **Bộ nhớ** cập nhật trực tiếp trên cả Bảng điều khiển Android lẫn Trung tâm thiết bị macOS (`ZDesk.app`).
- **Chế độ Nhà phát triển trên máy tính (tùy chọn)**: Tắt mặc định để giữ giao diện gọn gàng; bật/tắt nhanh qua Cài đặt hoặc phím tắt `⌘⇧D` (macOS) / `Ctrl+Shift+D` (Windows) để dùng Logcat trực tiếp, ADB Shell, chuyển tiếp cổng (Port Forward/Reverse), Deep Links & quản lý gói, công tắc gỡ lỗi giao diện Android và bảng thông số Telemetry & Dev HUD trực tiếp.
- **Lối tắt ứng dụng & Phím tắt**: Tạo lối tắt mở nhanh từng ứng dụng Android ngay trên macOS/Windows, hỗ trợ đầy đủ phím tắt bàn phím rời và gõ tiếng Việt bản địa (Local-First IME).
- **Bản địa hóa Tiếng Anh & Tiếng Việt**: Hỗ trợ chế độ `Theo hệ thống` mặc định cùng tùy chọn chuyển đổi **English** / **Tiếng Việt** đồng bộ trên toàn bộ bề mặt giao diện.

---

## Thư viện ảnh chụp màn hình

| Bàn làm việc đa cửa sổ trên Android | Hướng dẫn bàn làm việc trực quan |
| --- | --- |
| ![Bàn làm việc đa cửa sổ ZDesk](docs/assets/screenshots/desktop-workstation.png) | ![Hướng dẫn bàn làm việc ZDesk](docs/assets/screenshots/desktop-guide.png) |

| Bảng điều khiển điện thoại Android | Thông số & Cấu hình máy trực tiếp (Android) |
| --- | --- |
| ![Bảng điều khiển ZDesk trên điện thoại](docs/assets/screenshots/phone-console.png) | ![Thẻ Thông số & Cấu hình máy ZDesk trên Android](docs/assets/screenshots/phone-specs.png) |

| Trung tâm thiết bị macOS (`ZDesk.app`) | Thông số phần cứng trực tiếp trên macOS (`ZDesk.app`) |
| --- | --- |
| ![Trung tâm thiết bị ZDesk trên macOS](docs/assets/screenshots/macos-zdesk-hub.png) | ![Bảng thông số thiết bị trực tiếp trên ZDesk macOS](docs/assets/screenshots/macos-device-specs.png) |

<p align="center">
  <strong>Bộ chọn ứng dụng Android với biểu tượng thật trên macOS (<code>ZDesk.app</code>)</strong><br />
  <img src="docs/assets/screenshots/macos-app-picker.png" alt="Bộ chọn ứng dụng Android với biểu tượng thật trên ZDesk macOS" width="82%" />
</p>

---

## Nền tảng & Thành phần

| Thành phần | Hệ điều hành | Vai trò |
| --- | --- | --- |
| **ZDesk Android (Máy chủ)** | Android 11–17 (API 30–37) | Bàn làm việc cục bộ, màn hình rời USB-C/HDMI, lõi cửa sổ VirtualDisplay & phát truyền màn hình |
| **ZDesk macOS (`ZDesk.app`)** | macOS 14+ (Apple Silicon / Intel) | Ứng dụng nhận màn hình bản địa viết bằng Swift 6, kết nối USB ADB & mạng LAN |
| **ZDesk Windows** | Windows 10/11 x64 (WebView2) | Ứng dụng nhận màn hình Tauri v2 với khám phá mDNS, USB ADB & cửa sổ ứng dụng độc lập |
| **ZDesk Web Cast** | Chrome / Edge / trình duyệt WebCodecs | Giao diện nhận màn hình không cần cài đặt tại [`zane-tv.github.io/ZDesk/cast/`](https://zane-tv.github.io/ZDesk/cast/) |
| **Bộ thu Android** | Android 5.0+ (API 21+) | Ứng dụng nhận màn hình độc lập cho điện thoại/máy tính bảng phụ hoặc Android TV Box |

---

## Bắt đầu nhanh

### 1. Tải về & Cài đặt
Tải các tệp cài đặt sẵn từ [GitHub Releases](https://github.com/zane-tv/ZDesk/releases):
- **Android máy chủ**: Tải `ZDesk_v1.0.38.apk` và cài đặt trên điện thoại hoặc máy tính bảng Android 11–17 (đã tích hợp sẵn lõi động cơ khớp chữ ký).
- **macOS**: Tải `ZDesk_v1.0.38-macos.zip`, giải nén và kéo `ZDesk.app` vào thư mục `/Applications`.
- **Web Cast (Không cần cài đặt)**: Mở trực tiếp [Web Cast](https://zane-tv.github.io/ZDesk/cast/) trên Chrome, Edge hoặc trình duyệt hỗ trợ WebCodecs.
- **Kiểm tra tính toàn vẹn**: Đối chiếu mã băm với tệp `SHA256SUMS.txt` đính kèm trong mỗi bản phát hành.

### 2. Kích hoạt lõi động cơ (không cần Root)
Mở **ZDesk** trên điện thoại Android và chọn một trong 4 cách kích hoạt:
1. **Gỡ lỗi không dây tích hợp (Khuyên dùng)**: Bật *Tùy chọn nhà phát triển → Gỡ lỗi không dây*, ghép nối bằng mã 6 số trực tiếp trên điện thoại mà không cần máy tính.
2. **Shizuku / Sui**: Cấp quyền trực tiếp nếu thiết bị đã chạy sẵn Shizuku hoặc Sui.
3. **ADB từ máy tính**: Kết nối cáp USB và chạy lệnh sao chép từ mục kích hoạt ADB trong ứng dụng:
   ```bash
   adb push start_opaldesk.sh /data/local/tmp/start_opaldesk.sh
   adb shell sh /data/local/tmp/start_opaldesk.sh
   ```
4. **Root tùy chọn**: Khởi động nhanh qua `su`, sau đó tiến trình nền tự động hạ đặc quyền an toàn (`fail-closed`) xuống `uid=2000` (`shell`) trước khi mở kênh IPC.

### 3. Bắt đầu làm việc
- **Màn hình rời**: Cắm cáp USB-C sang HDMI/DisplayPort và mở **Bàn làm việc màn hình rời** từ bảng điều khiển.
- **Truyền sang macOS / Windows / Web**: Kết nối cùng mạng Wi-Fi (hoặc cắm cáp USB với ADB), mở `ZDesk.app` hoặc [Web Cast](https://zane-tv.github.io/ZDesk/cast/), xác nhận dấu vân tay thiết bị lần đầu và chọn truyền toàn bộ bàn làm việc hoặc từng ứng dụng riêng lẻ.

Xem hướng dẫn chi tiết từng bước tại [docs/USER_GUIDE.vi.md](docs/USER_GUIDE.vi.md).

---

## Bảo mật & Quyền riêng tư

- **Xác thực lõi an toàn (Fail-Closed)**: Kênh giao tiếp Binder giữa ứng dụng Android và tiến trình nền `opaldesk.jar` xác thực chặt chẽ cả UID gọi lẫn chữ ký SHA-256 của APK; chế độ kích hoạt Root tùy chọn lập tức hạ đặc quyền an toàn xuống `uid=2000` (`shell`).
- **Mã hóa TLS & Ghim chứng chỉ**: Kết nối truyền màn hình qua mạng LAN được mã hóa TLS và ghim dấu vân tay chứng chỉ thiết bị ngay từ lần ghép nối đầu tiên.
- **Ẩn thông tin mạng mặc định**: Địa chỉ IP mạng LAN và số sê-ri USB ADB được che mặc định trên cả Android và macOS — chỉ hiển thị khi bạn chạm hoặc nhấp để xem.
- **Không yêu cầu Trợ năng (Accessibility)**: Toàn bộ lõi quản lý đa cửa sổ vận hành trực tiếp mà không cần cấp quyền Dịch vụ Trợ năng.
- **Tương thích mã gói kỹ thuật**: Để giữ khả năng nâng cấp mượt mà và tương thích kịch bản ADB/Shizuku, mã gói kỹ thuật giữ nguyên `io.github.lengsukq.opaldesk` (Android) và `io.github.lengsukq.opaldesk.mac` (macOS).

---

## Quyền hạn & Khả năng tương thích

- **Thiết bị máy chủ Android**: Android 11–17 (API 30–37). Màn hình rời có dây yêu cầu thiết bị, cáp và hub hỗ trợ **USB-C DisplayPort Alt Mode**.
- **Quyền tùy chọn theo nhu cầu**:
  - *Thông báo & Mạng cục bộ / Thiết bị lân cận*: duy trì dịch vụ nền, khám phá mDNS và kết nối không dây.
  - *Truy cập Thông báo*: đồng bộ thông báo Android lên bàn làm việc và máy tính.
  - *Micrô / Máy ảnh / Điện thoại*: chỉ yêu cầu khi bạn chủ động bật truyền mic, camera từ xa hoặc điều khiển cuộc gọi.
  - *Hiển thị trên ứng dụng khác*: chỉ dùng trên bộ thu Android cho chế độ cửa sổ nổi đơn ứng dụng.

---

## Giấy phép & Ghi nhận nguồn mở

**ZDesk** được phát hành theo giấy phép **[MIT License](LICENSE)**.  
Dự án được phát triển dựa trên nền tảng mã nguồn mở giấy phép MIT của **OpalDesk** và **ExtBridge**, đồng thời tích hợp bộ phông chữ **Be Vietnam Pro** theo giấy phép **SIL Open Font License 1.1**. Xem danh sách đầy đủ các thư viện và ghi nhận bản quyền tại [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
