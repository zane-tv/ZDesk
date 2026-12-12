**Tiếng Việt** | [English](./USER_GUIDE.md)

# Hướng dẫn sử dụng ZDesk

Áp dụng cho phiên bản mã nguồn hiện tại (**1.0.37**). Các gói cài đặt chính thức tải về được quản lý tại mục GitHub Releases; phiên bản mã nguồn trong kho có thể mới hơn gói cài đặt đã phát hành.

- [Tải ZDesk cho Android, macOS, Windows & Bộ thu Android](https://github.com/zane-tv/ZDesk/releases/latest)
- [Web Cast & Trung tâm kích hoạt qua mạng LAN](https://zane-tv.github.io/ZDesk/cast/)
- [Nhật ký thay đổi](../CHANGELOG.md)

---

## 1. Thiết bị hỗ trợ & Phương thức kết nối

- **ZDesk Android Máy chủ (thiết bị được điều khiển)**: Android 11–17 (API 30–37). Phụ trách bàn làm việc đa cửa sổ, lõi quản lý cửa sổ, màn hình rời và phát truyền màn hình.
- **Bộ thu Android (`OpalCast`)**: Android 5.0 trở lên. Phù hợp cho điện thoại phụ, máy tính bảng hoặc Android TV Box; không cần kích hoạt tiến trình nền ZDesk trên thiết bị nhận.
- **ZDesk macOS (`ZDesk.app`)**: macOS 14 trở lên (Apple Silicon / Intel). Ứng dụng bản địa Swift 6 hỗ trợ kết nối USB ADB & mạng LAN mDNS, hiển thị biểu tượng ứng dụng Android thật và gắn tệp lên Finder qua WebDAV.
- **ZDesk Windows**: Windows 10/11 x64, yêu cầu Microsoft Edge WebView2 Runtime.
- **ZDesk Web Cast**: Trình duyệt hiện đại hỗ trợ WebCodecs (Chrome, Edge…); bộ giải mã hình ảnh/âm thanh khả dụng tùy thuộc vào trình duyệt và phần cứng.

Xuất màn hình rời có dây yêu cầu điện thoại/máy tính bảng hỗ trợ **USB-C DisplayPort Alt Mode**, kèm cáp truyền hình ảnh, bộ chuyển đổi (hub/dock) và màn hình tương thích. Khả năng hiển thị không dây và định tuyến đầu vào đa màn hình có thể khác nhau theo từng bản ROM hãng.

**Chọn đúng gói cài đặt:** Cài `ZDesk_v<phiên_bản>.apk` trên điện thoại Android máy chủ; cài `OpalCast_v<phiên_bản>.apk` trên thiết bị Android dùng làm màn hình nhận. Trên máy tính, chọn `ZDesk.app` (macOS), bộ cài Windows hoặc mở trực tiếp [Web Cast](https://zane-tv.github.io/ZDesk/cast/).

---

## 2. Cài đặt & Khởi chạy lần đầu

1. Tải tệp APK ZDesk Android máy chủ từ [GitHub Releases](https://github.com/zane-tv/ZDesk/releases), cài đặt và mở ứng dụng.
2. Cấp quyền thông báo và mạng cục bộ khi hệ thống hỏi. Quyền mạng cục bộ dùng để khám phá thiết bị qua mDNS và ghép nối trong mạng LAN.
3. Trong **Bảng điều khiển**, mở mục kích hoạt và khởi chạy động cơ theo một trong các cách ở Mục 3.
4. Sau khi kích hoạt thành công, vào **Bàn làm việc**. Mở ứng dụng từ Ngăn ứng dụng và thao tác cửa sổ qua thanh tiêu đề, trình đơn cửa sổ, thanh Dock hoặc Tổng quan tác vụ (Mission Control).
5. Sau khi khởi động lại điện thoại, bạn cần kích hoạt lại tiến trình nền shell. Tính năng tự khởi chạy qua Shizuku/Sui phụ thuộc vào vòng đời của Shizuku và chế độ tiết kiệm pin của hệ thống.

Lõi quản lý cửa sổ cốt lõi **không** sử dụng Dịch vụ Trợ năng (Accessibility). Các quyền cửa sổ nổi, đọc thông báo, micrô, máy ảnh, Bluetooth và cuộc gọi chỉ được yêu cầu khi bạn chủ động bật tính năng tương ứng.

---

## 3. Kích hoạt động cơ (Engine)

Chọn một trong 4 cách kích hoạt bên dưới. Nên ưu tiên **Gỡ lỗi không dây tích hợp** hoặc **Shizuku / Sui** đã thiết lập sẵn.

### 3.1 Gỡ lỗi không dây tích hợp (không cần máy tính)

1. Mở **Tùy chọn nhà phát triển** trên Android và bật **Gỡ lỗi không dây (Wireless Debugging)**.
2. Chọn **Ghép nối thiết bị bằng mã ghép nối** và giữ nguyên hộp thoại hiển thị mã trên màn hình.
3. Quay lại màn hình kích hoạt của ZDesk (hoặc nhập trực tiếp qua thông báo ghép nối nhanh nếu hiển thị) rồi nhập mã 6 chữ số cùng cổng ghép nối.
4. Chờ ZDesk hoàn tất ghép nối, xác thực tiến trình nền và báo trạng thái động cơ đã kết nối.

Cổng Gỡ lỗi không dây có thể thay đổi mỗi lần mở; luôn nhập đúng cổng và mã đang hiển thị hiện tại. Ghép nối xong chưa đồng nghĩa động cơ đã chạy — hãy đợi ứng dụng xác nhận kết nối thành công.

### 3.2 Shizuku / Sui

1. Khởi chạy dịch vụ Shizuku hoặc Sui theo hướng dẫn của ứng dụng đó.
2. Chọn **Shizuku / Sui** trong giao diện kích hoạt của ZDesk và cấp quyền.
3. Chờ xác thực chữ ký APK và khởi chạy tiến trình nền.

### 3.3 ADB từ máy tính

1. Cài đặt Android Platform Tools trên máy tính và kết nối điện thoại qua cáp USB hoặc ADB không dây đã ghép nối.
2. Sao chép lệnh kích hoạt từ mục ADB trong ZDesk (hoặc đẩy và chạy `start_opaldesk.sh`) trong cửa sổ dòng lệnh:
   ```bash
   adb push start_opaldesk.sh /data/local/tmp/start_opaldesk.sh
   adb shell sh /data/local/tmp/start_opaldesk.sh
   ```
3. Dùng cùng kết nối ADB đó để kiểm tra trạng thái dịch vụ hoặc xem nhật ký (log).

### 3.4 Root (tùy chọn)

Root chỉ là một phương thức khởi chạy thay thế, hoàn toàn không bắt buộc. Khi khởi chạy qua Root (`su`), tiến trình nền ZDesk tự động hạ đặc quyền an toàn (`fail-closed`) xuống quyền Android `shell` (`uid=2000`) trước khi đăng ký Binder IPC hoặc mở socket điều khiển. Các tùy chọn tăng cường Root chỉ bật các cờ tương thích AOSP đã ghi rõ; hãy đọc kỹ mô tả trong ứng dụng trước khi kích hoạt.

---

## 4. Sử dụng Bàn làm việc trên thiết bị

- Mở bàn làm việc từ **Bảng điều khiển** ZDesk. Khi đã cắm màn hình rời, chọn **Bàn làm việc màn hình rời** hoặc làm theo gợi ý trên màn hình.
- Mở ứng dụng từ Ngăn ứng dụng. Các cửa sổ có thể kéo tự do, đổi kích thước từ mọi cạnh/góc, phóng to, bám cạnh chia màn hình hoặc thu nhỏ; các thao tác bổ sung nằm trong trình đơn cửa sổ và Tổng quan tác vụ.
- Dùng **Tổng quan tác vụ (Mission Control)** để xem toàn bộ cửa sổ đang mở, chuyển đổi tác vụ và lưu/khôi phục bố cục làm việc trên 5 hồ sơ (slot) độc lập.
- Tùy chỉnh tiện ích màn hình, kiểu thanh Dock (gồm cả chế độ Bong bóng nổi), thanh trình đơn, chủ đề Liquid Glass Obsidian-Sapphire, hình nền và mật độ hiển thị toàn cục trong **Trung tâm điều khiển** hoặc **Cài đặt DeX**.
- Ứng dụng sử dụng chiến lược bố cục tự động thống nhất mà không cần chọn tay chế độ điện thoại/máy tính bảng/máy tính để bàn. Bạn có thể kéo đổi kích thước cửa sổ tự do và nhấn nút tỉ lệ phần trăm trên thanh tiêu đề để tinh chỉnh độ phóng đại riêng cho từng ứng dụng (áp dụng ngay khi thả tay và tự động ghi nhớ).
- Việc ứng dụng có tự chuyển giữa bố cục một cột và hai cột khi kéo giãn hay không tùy thuộc vào ứng dụng và hệ điều hành. Nếu giao diện chưa cập nhật sau khi đổi kích thước, chọn **Tải lại ứng dụng** trong trình đơn cửa sổ hoặc đóng và mở lại. Nếu bố cục bị lệch, hãy đặt lại tỉ lệ hiển thị mặc định của ứng dụng đó.
- Mở bảng phím tắt ngay trong bàn làm việc để tra cứu nhanh (một số tổ hợp phím có thể thay đổi theo bàn phím rời và phím hệ thống của từng hãng).

Khi kéo di chuyển cửa sổ, ZDesk chỉ cập nhật tọa độ hình học trên canvas phía ứng dụng mà không gọi `VirtualDisplay.resize()` ở từng khung hình; kích thước màn hình ảo chỉ cập nhật sau khi bạn hoàn tất đổi kích thước cửa sổ.

### Hiệu ứng kính mờ, chuyển động cửa sổ & Chụp ảnh vùng màn hình

Mở **Hiệu ứng cửa sổ & Kính mờ** trong **Cài đặt DeX → Chủ đề**. Thanh trượt hiển thị xem trước trực tiếp và tự lưu khi thả tay; tốc độ hoạt ảnh và biên độ thu nhỏ khi đóng cửa sổ áp dụng cho các thao tác cửa sổ tiếp theo. Khi hệ thống tắt hoạt ảnh hoặc ở chế độ bộ nhớ thấp, hiệu ứng sẽ tự động tiết giảm. Độ trong suốt của kính mờ được bảo vệ tương phản chữ theo chủ đề và không bao giờ áp dụng làm mờ lên bề mặt video đang phát. Chất liệu thanh Dock được cấu hình độc lập.

**Trung tâm điều khiển** tích hợp sẵn công cụ **Chụp ảnh vùng màn hình**: kéo chọn vùng cần chụp rồi xác nhận lưu, hoặc hủy nếu không muốn lưu tệp. Tiện ích Thẻ thông tin màn hình và Bộ đếm nhanh hỗ trợ theo dõi thông số hiển thị và ghi đếm tức thì.

---

## 5. Sử dụng màn hình rời USB-C / HDMI

1. Xác nhận điện thoại Android hỗ trợ **USB-C DisplayPort Alt Mode**, sau đó kết nối bằng cáp, hub/dock truyền hình ảnh và màn hình rời.
2. Kiểm tra trạng thái nhận màn hình trong **Bảng điều khiển** ZDesk và mở **Bàn làm việc màn hình rời**.
3. Chọn độ phân giải, hướng hiển thị và tần số quét trong **Cài đặt hiển thị**. Danh sách chế độ do thiết bị và màn hình cung cấp; không phải mọi tổ hợp thông số đều hoạt động trên mọi cặp phần cứng.
4. Nếu gặp tình trạng mất kết nối lặp lại, lệch tiêu điểm hoặc sai tọa độ cửa sổ, hãy cập nhật hệ thống và cắm lại trước; nếu vẫn tiếp diễn, bật **Chế độ tương thích ổn định màn hình có dây** rồi rút và cắm lại cáp để áp dụng.
5. Thoát Bàn làm việc màn hình rời bằng nút trên màn hình trước khi rút cáp/dock.

Các thiết bị không hỗ trợ xuất hình ảnh có dây vẫn có thể dùng đầy đủ bàn làm việc cục bộ, Bàn di chuột điện thoại hoặc truyền màn hình không dây.

---

## 6. Truyền màn hình đa nền tảng (Điện thoại, Máy tính bảng & Máy tính)

### 6.1 Android sang Android

1. Kết nối hai thiết bị vào cùng một mạng Wi-Fi/LAN và mở mục **Kết nối / Truyền màn hình** trên điện thoại máy chủ.
2. Cài đặt và mở ứng dụng **Bộ thu Android (`OpalCast`)** trên thiết bị điều khiển (hoặc dùng chế độ nhận tích hợp nếu thiết bị đó cũng cài ZDesk).
3. Chọn **Truyền toàn bộ bàn làm việc** hoặc **Cửa sổ ứng dụng độc lập**. Nếu tự động khám phá mDNS chưa hiển thị, hãy nhập địa chỉ IP thủ công.
4. Xác nhận dấu vân tay ghép nối lần đầu trên thiết bị nhận, sau đó tinh chỉnh chất lượng hình ảnh và âm thanh theo nhu cầu.
5. Để nhập văn bản bằng bàn phím ảo, chạm vào ô nhập liệu trong khung hình truyền; hành vi bộ gõ phụ thuộc vào máy chủ, thiết bị nhận và ứng dụng đích.

Kết nối trực tiếp qua chia sẻ mạng USB chỉ áp dụng trên những cấu hình hiển thị rõ tùy chọn này và được xem là tính năng thử nghiệm (Beta).

### 6.2 macOS, Windows & Web

- **macOS (`ZDesk.app`)**: Tải `ZDesk_v<phiên_bản>-macos.zip` từ [GitHub Releases](https://github.com/zane-tv/ZDesk/releases), kéo `ZDesk.app` vào `/Applications`, sau đó chọn máy chủ Android tự khám phá qua LAN hoặc kết nối qua USB ADB. Kiểm tra và xác nhận dấu vân tay chứng chỉ TLS ở lần kết nối LAN đầu tiên.
- **Windows**: Tải bộ cài Windows từ Releases và kết nối theo hướng dẫn khám phá mDNS hoặc USB ADB. Bảo đảm Windows Firewall cho phép giao tiếp trong mạng nội bộ.
- **Web**: Mở [ZDesk Web Cast](https://zane-tv.github.io/ZDesk/cast/) trên Chrome, Edge hoặc trình duyệt hỗ trợ WebCodecs trong cùng mạng LAN. Khả năng giải mã H.264 / HEVC tùy thuộc vào trình duyệt và phần cứng.
- **Kích hoạt qua Web trong mạng LAN**: Khởi chạy máy chủ kích hoạt Web tạm thời từ giao diện kích hoạt của ZDesk, mở trang ghép nối Gỡ lỗi không dây trên Android, quét mã QR hoặc truy cập địa chỉ LAN bằng trình duyệt rồi nhập mã ghép nối. Dịch vụ tạm thời tự động tắt khi hoàn tất.

Mọi phiên kết nối không dây đều được bảo vệ bằng TLS và quy trình xác thực tin cậy thiết bị. Luôn đối chiếu đúng danh tính thiết bị hiển thị trước khi chấp thuận.

### 6.3 Kết nối nền nhiều thiết bị song song

- Chọn thiết bị trong trung tâm kết nối để mở trang chi tiết, sau đó mở truyền màn hình, Trình duyệt tệp hoặc các công cụ khác. Kết nối quản lý nền tách biệt hoàn toàn với phiên truyền hình ảnh — dừng truyền màn hình không làm ngắt kết nối các thiết bị khác.
- Kết nối nền trên Android khử trùng lặp theo dấu vân tay chứng chỉ đầy đủ sau khi xác thực và tự thử các đường dẫn đã xác minh khác khi bị gián đoạn. Tệp, thông báo và bảng nhớ tạm luôn gắn chặt với đúng thiết bị nguồn.
- Tải xuống nhiều tệp trên macOS tự động đặt chỗ tên tệp đích để tránh ghi đè chéo; ghi đè tệp đơn lẻ luôn yêu cầu xác nhận qua hộp thoại lưu.
- Tải tệp dung lượng lớn trên Android chỉ báo quá thời gian nếu liên tục 120 giây không có tiến độ (không giới hạn tổng thời gian 15 phút) và lưu điểm tiếp tục (resume) khi kết nối lại đúng thiết bị và tệp nguồn không đổi.

### 6.4 Plugin chính thức

Mở mục **Plugin** trong Bảng điều khiển điện thoại (hoặc **Trung tâm Plugin** trong Cài đặt DeX). Ở chế độ phát hành chính thức, **Moonlight** (truyền phát mạng LAN) và **IPv6** (truy cập công cộng, ghép nối và DDNS) được đóng gói dưới dạng tệp `.oplugin` có chữ ký số độc lập và không bắt buộc cho nhu cầu truyền màn hình LAN thông thường. Cài đặt plugin không tự động bật dịch vụ.

Kiểm tra bản cập nhật plugin ngay trong Trung tâm Plugin. Khi thư viện gốc của Moonlight đã được nạp, cần khởi động lại động cơ trước khi cập nhật hoặc gỡ bỏ; với plugin IPv6, cần tắt truy cập công cộng trước khi cập nhật (gỡ plugin IPv6 không ảnh hưởng tới kết nối mạng LAN thông thường). Chỉ cài đặt plugin chính thức có chữ ký hợp lệ. Xem chi tiết tại [Tài liệu Plugin chính thức](../plugins/README.md).

### 6.5 Kiểm tra cập nhật trong ứng dụng

Bộ thu Android, ứng dụng macOS và Windows hỗ trợ kiểm tra phiên bản ổn định thủ công trong mục Cài đặt / Giới thiệu. Android kiểm tra hàm băm và chữ ký APK trước khi chuyển cho trình cài đặt hệ thống; macOS tải và xác thực tệp ZIP để người dùng giải nén thay thế; Windows tải bộ cài x64 đã xác thực. Web Cast không tích hợp trình cài đặt bản địa. Hệ thống không bao giờ tự ý ghi đè ứng dụng đang chạy.

---

## 7. Quyền tùy chọn

Hệ thống chỉ yêu cầu quyền khi tính năng cần đến (tên hiển thị cụ thể có thể thay đổi theo phiên bản Android):

| Quyền / Thiết lập | Mục đích sử dụng |
| --- | --- |
| Thông báo | Hiển thị trạng thái dịch vụ nền, gợi ý ghép nối và trạng thái truyền màn hình |
| Mạng cục bộ / Wi-Fi / Thiết bị lân cận | Khám phá mDNS, ghép nối không dây và quét thiết bị gần qua BLE |
| Truy cập Thông báo | Đồng bộ và thao tác thông báo Android trên bàn làm việc / máy tính |
| Micrô / Máy ảnh | Khi người dùng bật truyền micrô hoặc máy ảnh từ xa |
| Hiển thị trên ứng dụng khác | Khi bộ thu Android mở cửa sổ nổi đơn ứng dụng |
| Điện thoại / Danh bạ | Khi người dùng bật cầu nối điều khiển cuộc gọi |
| Cấp quyền Shizuku | Khởi chạy tiến trình nền shell thông qua Shizuku |

Từ chối các quyền tùy chọn không ảnh hưởng tới tính năng bàn làm việc cốt lõi. Bạn có thể cấp hoặc thu hồi bất kỳ lúc nào trong Cài đặt Android.

---

## 8. Khắc phục sự cố thường gặp

### Động cơ báo chưa kết nối
- Kiểm tra xem phương thức kích hoạt đã ghép nối thành công và báo khởi chạy xong chưa.
- Bảo đảm chế độ tiết kiệm pin của Android không tự đóng ZDesk trong nền; mở lại ứng dụng và kích hoạt lại.
- Cổng Gỡ lỗi không dây thay đổi sau khi khởi động lại máy hoặc đổi mạng Wi-Fi; hãy ghép nối lại bằng cổng và mã hiện tại.
- Nếu dùng ADB máy tính, chạy `adb devices` trước để xác nhận thiết bị đã được ủy quyền.

### Ứng dụng mở lên bị màn hình đen, lỗi khởi chạy hoặc không đổi kích thước
- Đóng cửa sổ ứng dụng đó và mở lại.
- Khôi phục tỉ lệ hiển thị mặc định trong trình đơn cửa sổ ứng dụng và kiểm tra mật độ hiển thị toàn cục trong Bảng điều khiển.
- Nội dung video có bảo vệ bản quyền (DRM) và một số ROM hãng giới hạn ghi hình màn hình phụ hoặc di chuyển tác vụ. Thử ứng dụng khác để khoanh vùng, và đính kèm tên máy, phiên bản Android, ROM cùng phiên bản ZDesk khi báo lỗi.

### Màn hình rời có dây không lên hình hoặc liên tục ngắt kết nối
- Xác nhận điện thoại hỗ trợ USB-C DisplayPort Alt Mode và kiểm tra lại cáp, nguồn cấp cho hub/dock cùng cổng nguồn tín hiệu của màn hình.
- Thử chuyển sang tổ hợp độ phân giải / tần số quét khác mà màn hình hỗ trợ.
- Bật **Chế độ tương thích ổn định màn hình có dây**, sau đó rút và cắm lại màn hình để áp dụng.

### Chuột hoặc bàn phím không điều khiển được cửa sổ
- Kiểm tra xem chuột đang trỏ tới bàn làm việc cục bộ hay thiết bị từ xa.
- Nhấn vào bên trong cửa sổ đích để cấp tiêu điểm trước khi gõ.
- Một số ROM giới hạn chèn sự kiện xuyên màn hình hoặc truy cập `/dev/uhid`. Thử bật tùy chọn đầu vào tương thích trong cài đặt và ghi rõ mẫu máy cùng loại thiết bị ngoại vi khi phản hồi.

### Web Cast không có hình ảnh hoặc âm thanh
- Kiểm tra xem trình duyệt có hỗ trợ bộ mã hóa đang thương lượng hay không; ưu tiên thử **H.264** trước.
- Kết nối lại và xác nhận trình duyệt cho phép trang truy cập mạng cục bộ.
- Kết nối có dây qua USB yêu cầu cấu hình chuyển tiếp cổng ADB trên máy tính đúng theo hướng dẫn trên giao diện Web Cast.

### Vị trí tệp nhật ký (Log)
Nhà phát triển có thể xem tệp `/data/local/tmp/opaldesk/logs/opaldesk.log` qua ADB USB/không dây, hoặc chạy `./scripts/dev-deploy.sh --skip-build --logs` tại thư mục gốc kho mã nguồn. Trước khi gửi báo lỗi, hãy dùng mục chẩn đoán trong ứng dụng và xóa các thông tin nhạy cảm như tên thiết bị, tên ứng dụng hoặc địa chỉ mạng nếu cần.

---

## 9. Phiên bản, Giới hạn & Cấu trúc lưu trữ Daemon

Các bản phát hành chính thức và phạm vi hỗ trợ từng nền tảng căn cứ theo tài sản thực tế tại [GitHub Releases](https://github.com/zane-tv/ZDesk/releases). Xem chi tiết từng phiên bản và lưu ý tương thích phần cứng tại các tệp ghi chú phát hành trong thư mục [`scripts/`](../scripts/v1.0.37-notes.md) và [Nhật ký thay đổi](../CHANGELOG.md).

### Thư mục lưu trữ cục bộ của Daemon

Dữ liệu chạy được đặt thống nhất trong thư mục thuộc quyền `shell` tại `/data/local/tmp/opaldesk/` (`0700`):

- `bin/`: Tệp Daemon JAR (`opaldesk.jar`).
- `config/`: Cấu hình, chứng chỉ TLS và danh sách thiết bị tin cậy.
- `logs/`: Nhật ký hiện tại (giới hạn quanh mức 4 MiB, giữ lại 256 KiB mới nhất) và phần cuối nhật ký phiên trước (tối đa 256 KiB).
- `backup/`: Bản sao lưu thiết lập hệ thống để khôi phục.
- `cache/`: Tệp tạm phục vụ cài đặt và khởi chạy (tệp quá 24 giờ có quyền sở hữu hợp lệ sẽ tự động được dọn dẹp).

Lần khởi chạy đầu tiên tự động di chuyển cấu hình cũ trong khóa đơn tiến trình mà không bao giờ xóa toàn bộ `/data/local/tmp`. Trước khi gỡ cài đặt ZDesk, hãy dừng động cơ để hệ thống khôi phục sạch các thiết lập đã sao lưu.
