/* ==========================================================================
   ZDesk 2D Interactive Showcase Static Catalog, Architecture & EN/VI i18n Data
   ========================================================================== */

/* Real-Device Screenshot Catalog (All 9 Verified Hardware Captures) */
export const SHOTS = [
  {
    id: 'dex-light',
    cat: 'dex',
    portrait: false,
    src: './assets/screenshots/dex-workstation-light.jpg',
    device: 'Xiaomi Pad 8 Pro · 3040×1904 · Android 17',
    enTitle: 'Liquid Glass Multi-Window Desk (Light Frost)',
    viTitle: 'Bàn làm việc đa cửa sổ kính mờ (Sáng tinh khôi)',
    enDesc: 'World Clock & Scientific Calculator split 50/50 inside dedicated VirtualDisplays with unified single-RenderNode macOS glass chrome.',
    viDesc: 'Đồng hồ thế giới và Máy tính khoa học chia đôi 50/50 trên các VirtualDisplay độc lập với thanh tiêu đề kính mờ kiểu macOS đồng nhất.'
  },
  {
    id: 'dex-ctrl-dark',
    cat: 'dex',
    portrait: false,
    src: './assets/screenshots/dex-control-dark.jpg',
    device: 'Xiaomi Pad 8 Pro · Obsidian Dark',
    enTitle: 'Obsidian Dark Theme & Desktop Control Center',
    viTitle: 'Giao diện Tối Obsidian & Trung tâm điều khiển',
    enDesc: 'Choose an available display refresh mode, adjust app interface scaling, switch themes, and use split layouts or custom wallpapers. Captured UI may differ from the current interface.',
    viDesc: 'Chọn tần số quét hiển thị, điều chỉnh tỷ lệ giao diện từng ứng dụng, chuyển chủ đề sáng/tối và dùng nhanh mẫu chia cửa sổ hoặc hình nền riêng.'
  },
  {
    id: 'dex-dark',
    cat: 'dex',
    portrait: false,
    src: './assets/screenshots/dex-workstation-dark.jpg',
    device: 'Xiaomi Pad 8 Pro · Obsidian Dark',
    enTitle: 'Obsidian Dark Dual-Window Split Workstation',
    viTitle: 'Bàn làm việc chia đôi cửa sổ nền tối Obsidian',
    enDesc: 'Deep obsidian frosted window headers & floating glass dock over dark wallpaper with zero-IPC GPU-matrix dragging.',
    viDesc: 'Thanh tiêu đề kính mờ tối cùng thanh Dock nổi trên nền tối; thao tác kéo cửa sổ mượt mà trực tiếp trên GPU mà không cần vẽ lại màn hình ảo.'
  },
  {
    id: 'cast-desktop',
    cat: 'cast',
    portrait: false,
    src: './assets/screenshots/cast-desktop-phone-to-tablet.jpg',
    device: 'Xiaomi 14 Pro → Xiaomi Pad 8 Pro · 2560×1600',
    enTitle: 'Phone → Tablet Wireless Wi-Fi TLS Desktop Cast',
    viTitle: 'Truyền bàn làm việc không dây Điện thoại → Máy tính bảng (Wi-Fi TLS)',
    enDesc: 'After approval, a TLS session streams the desktop. The capture shows a phone app in a tablet window; resolution and refresh rate depend on the devices and connection.',
    viDesc: 'Sau khi xác nhận kết nối mã hóa TLS, toàn bộ bàn làm việc được truyền trực tiếp sang máy tính bảng; độ phân giải và tần số quét tùy thuộc thiết bị và mạng.'
  },
  {
    id: 'cast-floating',
    cat: 'cast',
    portrait: false,
    src: './assets/screenshots/cast-floating-app.jpg',
    device: 'Xiaomi 14 Pro → Xiaomi Pad 8 Pro · Standalone Floating App',
    enTitle: 'Cross-Device Standalone Floating App Window',
    viTitle: 'Cửa sổ ứng dụng nổi độc lập liên thiết bị (1:1 Host DPI)',
    enDesc: 'Float any phone app directly over tablet apps with macOS Liquid Glass chrome, corner resize, remote IME forwarding, and zero flicker.',
    viDesc: 'Mở bất kỳ ứng dụng điện thoại nào dưới dạng cửa sổ kính mờ nổi trực tiếp trên máy tính bảng, hỗ trợ kéo góc đổi kích thước và chuyển tiếp bộ gõ tự động.'
  },
  {
    id: 'phone-trackpad',
    cat: 'cast',
    portrait: true,
    src: './assets/screenshots/phone-trackpad.jpg',
    device: 'Xiaomi 14 Pro · 1440×3200 · Precision Trackpad',
    enTitle: 'Redesigned Phone Liquid Glass Trackpad & Screen-Off',
    viTitle: 'Bàn di chuột chính xác trên điện thoại & Tắt màn hình một chạm',
    enDesc: 'Trackpad controls during casting, physical mouse target switching, and Drag Lock / Desktop / Screen-Off actions.',
    viDesc: 'Biến điện thoại thành bàn di chuột điều khiển từ xa trong khi truyền màn hình, hỗ trợ chuyển đích chuột vật lý, khóa kéo thả, về màn hình chính và tắt màn hình.'
  },
  {
    id: 'phone-casting',
    cat: 'console',
    portrait: true,
    src: './assets/screenshots/phone-casting-console.jpg',
    device: 'Xiaomi 14 Pro · Active-Cast Console',
    enTitle: 'Phone Active-Cast Console & Trust Management',
    viTitle: 'Bảng điều khiển truyền màn hình & Quản lý thiết bị tin cậy',
    enDesc: 'Automatically locks local desktop during cast, exposes one-tap Trackpad & physical Screen-Off, plus TLS fingerprint & trust revocation.',
    viDesc: 'Tự động khóa chế độ bàn làm việc cục bộ khi đang truyền màn hình, mở nhanh Bàn di chuột, Tắt màn hình tiết kiệm pin, xác minh vân tay TLS và thu hồi quyền tin cậy.'
  },
  {
    id: 'tablet-console',
    cat: 'console',
    portrait: false,
    src: './assets/screenshots/tablet-console.jpg',
    device: 'Xiaomi Pad 8 Pro · Three-Card Console',
    enTitle: 'Clean Three-Card Tablet Console',
    viTitle: 'Bảng điều khiển tối giản ba thẻ trên máy tính bảng',
    enDesc: 'Focused three-card layout: Workstation Hero, mDNS Peer Discovery (Desktop / Floating App), and USB-C / HDMI Auto-Workstation.',
    viDesc: 'Bố cục ba thẻ gọn gàng: khởi chạy Bàn làm việc, tự động tìm thiết bị qua mDNS (truyền bàn làm việc / cửa sổ nổi) và tự động xuất màn hình ngoài USB-C / HDMI.'
  },
  {
    id: 'tablet-settings',
    cat: 'console',
    portrait: false,
    src: './assets/screenshots/tablet-settings.jpg',
    device: 'Xiaomi Pad 8 Pro · Settings & Verified OTA',
    enTitle: 'Settings: Usage Sort, GitHub OTA & VirtualDisplay Pool',
    viTitle: 'Cài đặt: Sắp xếp theo tần suất, Cập nhật GitHub OTA & Nhóm màn hình ảo',
    enDesc: 'Usage-frequency launcher sorting, SHA-256 verified GitHub Releases in-app updater, input routing options, and VirtualDisplay pool settings.',
    viDesc: 'Sắp xếp trình khởi chạy theo mức độ thường dùng, cập nhật trực tiếp từ GitHub Releases có xác thực SHA-256, chọn kênh định tuyến nhập liệu và cấu hình nhóm màn hình ảo.'
  }
];

/* Featured Tablet / Phone Quick Switch Maps */
export const TABLET_VIEWS = {
  light: { src: './assets/screenshots/dex-workstation-light.jpg', shotIdx: 0, en: SHOTS[0].enDesc, vi: SHOTS[0].viDesc },
  dark: { src: './assets/screenshots/dex-workstation-dark.jpg', shotIdx: 2, en: SHOTS[2].enDesc, vi: SHOTS[2].viDesc },
  ctrl: { src: './assets/screenshots/dex-control-dark.jpg', shotIdx: 1, en: SHOTS[1].enDesc, vi: SHOTS[1].viDesc },
  cast: { src: './assets/screenshots/cast-desktop-phone-to-tablet.jpg', shotIdx: 3, en: SHOTS[3].enDesc, vi: SHOTS[3].viDesc },
  float: { src: './assets/screenshots/cast-floating-app.jpg', shotIdx: 4, en: SHOTS[4].enDesc, vi: SHOTS[4].viDesc }
};

export const PHONE_VIEWS = {
  trackpad: { src: './assets/screenshots/phone-trackpad.jpg', shotIdx: 5, en: SHOTS[5].enDesc, vi: SHOTS[5].viDesc },
  casting: { src: './assets/screenshots/phone-casting-console.jpg', shotIdx: 6, en: SHOTS[6].enDesc, vi: SHOTS[6].viDesc }
};

/* Architecture Blueprint Inspector Details */
export const ARCH_DETAILS = {
  daemon: {
    path: 'bridge/src/io/github/lengsukq/opaldesk/daemon/OpalDeskDaemon.java',
    enTitle: 'OpalDeskDaemon · Rootless uid=2000 Shell Daemon',
    viTitle: 'OpalDeskDaemon · Dịch vụ nền Shell không cần Root (uid=2000)',
    enDesc: 'The Java 11 daemon is packaged in the host APK as assets/opaldesk.jar. When launched through Root, it attempts a fail-closed drop to uid=2000 (u:r:shell:s0) before opening its control socket or registering Binder.',
    viDesc: 'Dịch vụ nền Java 11 được đóng gói sẵn trong APK máy chủ tại assets/opaldesk.jar. Nếu khởi chạy từ quyền Root, tiến trình sẽ chủ động hạ quyền an toàn về uid=2000 (u:r:shell:s0) trước khi mở socket điều khiển hoặc đăng ký Binder.',
    enBullets: [
      'Single-instance abstract control socket prevents orphan daemons',
      'Fail-closed Binder caller UID + APK signing SHA-256 verification',
      'Optional --root-enhance sets standard AOSP resizable flags before drop'
    ],
    viBullets: [
      'Socket điều khiển đơn phiên ngăn chặn xung đột dịch vụ nền chạy trùng lặp',
      'Xác thực nghiêm ngặt UID tiến trình gọi Binder và chữ ký SHA-256 của APK',
      'Tùy chọn --root-enhance chỉ bật cờ đa cửa sổ AOSP tiêu chuẩn trước khi hạ quyền'
    ]
  },
  pool: {
    path: 'bridge/src/io/github/lengsukq/opaldesk/daemon/compositor/VirtualDisplayPool.java',
    enTitle: 'VirtualDisplayPool · LRU Lease Pool & Snapshot Hibernation',
    viTitle: 'VirtualDisplayPool · Nhóm màn hình ảo LRU & Ngủ đông bằng ảnh chụp',
    enDesc: 'Manages windows with live VirtualDisplay leases and background snapshots. Available slots depend on Android version, ROM, and device resources.',
    viDesc: 'Quản lý cửa sổ bằng khe cấp phát VirtualDisplay trực tiếp kết hợp ảnh chụp nền; số khe khả dụng tùy thuộc phiên bản Android, ROM và tài nguyên thiết bị.',
    enBullets: [
      'Active windows use live VirtualDisplays',
      'Background windows can keep TaskSnapshots and release display slots',
      'Restore reacquires a display; timing varies by device and app'
    ],
    viBullets: [
      'Cửa sổ đang hoạt động chạy trên VirtualDisplay thời gian thực',
      'Cửa sổ chạy nền lưu TaskSnapshot và giải phóng khe màn hình ảo',
      'Khi đánh thức sẽ cấp lại màn hình và khôi phục trạng thái ứng dụng'
    ]
  },
  input: {
    path: 'bridge/src/io/github/lengsukq/opaldesk/daemon/input/PerDisplayInputRouter.java',
    enTitle: 'PerDisplayInputRouter · Dual-Channel Input & /dev/uhid',
    viTitle: 'PerDisplayInputRouter · Định tuyến phím chuột đa màn hình & /dev/uhid',
    enDesc: 'Routes supported touch, stylus, scroll, and keyboard events per displayId. A Linux /dev/uhid fallback is available where device access permits.',
    viDesc: 'Định tuyến chính xác cảm ứng, bút, cuộn chuột và bàn phím vật lý theo từng displayId; tự động hỗ trợ dự phòng /dev/uhid khi thiết bị cho phép.',
    enBullets: [
      'Primary IInputManager injection targeted per displayId',
      'Linux /dev/uhid fallback is available where device access permits',
      'ExternalMouseRouter switches physical mouse between local & cast displays'
    ],
    viBullets: [
      'Kênh chính dùng IInputManager tiêm sự kiện trực tiếp theo displayId',
      'Dự phòng Linux /dev/uhid khi ROM chặn tiêm sự kiện liên màn hình',
      'ExternalMouseRouter chuyển nhanh chuột vật lý giữa màn hình máy và màn hình truyền'
    ]
  },
  compositor: {
    path: 'helper/src/io/github/lengsukq/opaldesk/compositor/OpalCompositorWorkspace.kt',
    enTitle: 'OpalCompositorWorkspace · Compose GPU Workspace',
    viTitle: 'OpalCompositorWorkspace · Không gian làm việc GPU bằng Compose',
    enDesc: 'Composes window content, chrome, shadows, resize controls, and desktop tools in the Compose workspace.',
    viDesc: 'Kết xuất nội dung cửa sổ, thanh tiêu đề siêu gọn, đổ bóng, tay cầm đổi kích thước và các công cụ bàn làm việc trong cùng không gian GPU Compose.',
    enBullets: [
      'Window movement updates client geometry; display resize follows commit',
      'The workspace includes window layouts, task views, and the Dock',
      'Refresh rate and rendering performance depend on the system and workload'
    ],
    viBullets: [
      'Di chuyển cửa sổ cập nhật hình học phía máy khách; đổi kích thước VirtualDisplay khi thả tay',
      'Tích hợp chia cửa sổ nhanh, chế độ Stage Manager và thanh Dock tùy biến',
      'Tần số quét và hiệu năng hiển thị thích ứng theo phần cứng thiết bị'
    ]
  },
  cast: {
    path: 'helper/src/io/github/lengsukq/opaldesk/cast/PeerFloatingAppService.kt',
    enTitle: 'ZDesk Cast · Wireless Desktop, Floating App & Remote IME',
    viTitle: 'ZDesk Cast · Truyền bàn làm việc, Cửa sổ nổi & Bộ gõ từ xa',
    enDesc: 'mDNS peer discovery, PIN-free consent modal, and TLS 1.3 streaming powering Desktop Cast and Standalone Floating App windows.',
    viDesc: 'Tự động tìm thiết bị qua mDNS, hộp thoại xác nhận không cần mã PIN và truyền tải mã hóa TLS 1.3 cho cả Bàn làm việc lẫn Cửa sổ độc lập.',
    enBullets: [
      'Reference-counted cast mutex prevents A↔B recursive cast loops',
      'TYPE_IME_REQUEST = 0x16 automatically pops local IME on the receiver',
      'Host-DPI supersampling keeps floating apps crisp at 1:1 native density'
    ],
    viBullets: [
      'Cơ chế khóa chống vòng lặp ngăn truyền ngược đệ quy giữa hai thiết bị',
      'TYPE_IME_REQUEST = 0x16 tự động bật bộ gõ cục bộ trên thiết bị nhận khi nhập văn bản',
      'Siêu lấy mẫu DPI gốc giữ cửa sổ nổi sắc nét theo tỷ lệ hiển thị 1:1'
    ]
  },
  updater: {
    path: 'helper/src/io/github/lengsukq/opaldesk/update/AppUpdateManager.kt',
    enTitle: 'AppUpdateManager · Verified GitHub Releases In-App OTA',
    viTitle: 'AppUpdateManager · Cập nhật trực tiếp từ GitHub Releases có xác thực',
    enDesc: 'Built-in in-app updater supporting 6-hour throttled silent checks and manual checks directly against official ZDesk GitHub Releases.',
    viDesc: 'Trình cập nhật tích hợp hỗ trợ kiểm tra nền định kỳ mỗi 6 giờ và kiểm tra thủ công trực tiếp từ GitHub Releases chính thức của ZDesk.',
    enBullets: [
      'Strict HTTPS allowlist restricted to official GitHub release hosts',
      'Streaming download with cancel, SHA-256 digest verification & package check',
      'Graceful 403 rate-limit fallback via /releases/latest redirect'
    ],
    viBullets: [
      'Giới hạn nghiêm ngặt danh sách miền HTTPS chính thức của GitHub Releases',
      'Tải luồng có thanh tiến trình, cho phép hủy và xác minh SHA-256 lẫn tên gói',
      'Tự động dự phòng khi gặp giới hạn API 403 qua đường dẫn /releases/latest'
    ]
  },
  macos: {
    path: 'macos/OpalDeskMac/',
    enTitle: 'ZDesk macOS · Native Swift 6 Companion',
    viTitle: 'ZDesk macOS · Ứng dụng đồng hành Swift 6 gốc',
    enDesc: 'Native Swift 6 companion app for Apple Silicon / macOS 14+ without Electron.',
    viDesc: 'Ứng dụng macOS viết hoàn toàn bằng Swift 6 gốc cho Apple Silicon / macOS 14+, nhẹ và mượt mà, không dùng Electron.',
    enBullets: [
      'Supports USB ADB forwarding and LAN Wi-Fi TLS + TOFU verification',
      'Hardware-accelerated HEVC/H.264 decode, low-latency AAC audio & real Android app icons',
      'Two-way clipboard sync, file transfer, and Command→Ctrl key mapping'
    ],
    viBullets: [
      'Hỗ trợ truyền qua cáp USB ADB và Wi-Fi nội bộ TLS kèm xác minh vân tay TOFU',
      'Giải mã phần cứng HEVC/H.264, âm thanh AAC độ trễ thấp và biểu tượng ứng dụng Android thật',
      'Đồng bộ bảng nhớ tạm hai chiều, truyền tệp và ánh xạ phím Command→Ctrl'
    ]
  },
  web: {
    path: 'site/cast/ · bridge/.../WebSocketHttpHandler.java · helper/.../WebActivationService.kt',
    enTitle: 'ZDesk Cast Web · Zero-Install Browser Receiver & LAN Activation Hub',
    viTitle: 'ZDesk Cast Web · Trình nhận trên trình duyệt & Kích hoạt qua mạng nội bộ',
    enDesc: 'Hosted directly on GitHub Pages with zero-build ES Modules & WebCodecs. Daemon port :19878 sniffs OPD1 vs HTTP/WSS on the same TLS socket for instant cross-platform browser casting.',
    viDesc: 'Chạy trực tiếp trên GitHub Pages bằng ES Modules và WebCodecs không cần cài đặt; cổng :19878 tự nhận diện giao thức OPD1 và WSS trên cùng kết nối TLS.',
    enBullets: [
      'WebCodecs VideoDecoder (H.264/HEVC) + AAC-LC AudioWorklet playback',
      'Mouse, touch, IME bridge, clipboard, file manager, and standalone app windows',
      'Opt-in QR LAN Activation can hand off directly into a live Web Cast session'
    ],
    viBullets: [
      'Giải mã video phần cứng WebCodecs (H.264/HEVC) cùng âm thanh AAC-LC AudioWorklet',
      'Hỗ trợ chuột, cảm ứng đa điểm, cầu nối bộ gõ, bảng nhớ tạm, quản lý tệp và cửa sổ độc lập',
      'Kích hoạt qua mạng nội bộ bằng mã QR và tự động chuyển thẳng sang truyền màn hình Web'
    ]
  },
  receiver: {
    path: 'receiver/src/io/github/lengsukq/opalcast/',
    enTitle: 'ZDesk Cast · Standalone Android Receiver',
    viTitle: 'ZDesk Cast · Ứng dụng nhận Android độc lập',
    enDesc: 'Standalone Android receiver for Android 5.0 and later. The receiving device does not need the ZDesk daemon.',
    viDesc: 'Ứng dụng nhận độc lập hỗ trợ từ Android 5.0 trở lên; thiết bị nhận không cần kích hoạt dịch vụ nền ZDesk.',
    enBullets: [
      'Discover senders with mDNS or manual connection',
      'Supports fullscreen receiving and standalone floating app windows',
      'Overlay, microphone, and camera capabilities request permission when needed'
    ],
    viBullets: [
      'Tự động phát hiện thiết bị phát qua mDNS hoặc nhập địa chỉ thủ công',
      'Hỗ trợ nhận toàn màn hình và mở ứng dụng dưới dạng cửa sổ nổi độc lập',
      'Chỉ yêu cầu quyền cửa sổ nổi, micro và máy ảnh khi người dùng bật tính năng'
    ]
  },
  windows: {
    path: 'windows/src-tauri/',
    enTitle: 'ZDesk Cast Windows · Tauri Desktop Client',
    viTitle: 'ZDesk Cast Windows · Ứng dụng máy tính Tauri v2',
    enDesc: 'Windows 10/11 x64 client reuses the Web Cast frontend and adds native discovery, certificate trust, and USB ADB support.',
    viDesc: 'Ứng dụng Windows 10/11 x64 kết hợp giao diện Web Cast với lớp hệ thống gốc cho tìm kiếm mDNS, lưu chứng chỉ tin cậy và kết nối USB ADB.',
    enBullets: [
      'Uses WebView2 for hardware-accelerated playback and low-latency input',
      'Pins the TLS fingerprint after the first approved connection',
      'Supports system tray Companion Mode, notifications, Call HUD, and file transfers'
    ],
    viBullets: [
      'Sử dụng WebView2 giải mã phần cứng và phản hồi phím chuột độ trễ thấp',
      'Ghim vân tay chứng chỉ TLS sau lần xác nhận kết nối đầu tiên',
      'Hỗ trợ chạy nền trên khay hệ thống, đồng bộ thông báo, Call HUD và truyền tệp'
    ]
  }
};

/* Multi-Channel Activation & Build Code Studio Snippets */
export const CODE_SNIPPETS = {
  wireless: {
    en: `# 1. Built-in Wireless Debugging (No PC, Rootless)
1. Install and launch the latest ZDesk APK on Android 11–17
2. Open Developer Options -> Wireless Debugging -> Pair device with pairing code
3. Enter the 6-digit pairing code directly in ZDesk's notification prompt
4. Built-in libadb.so extracts assets/opaldesk.jar and starts the uid=2000 daemon`,
    vi: `# ① Gỡ lỗi không dây ngay trên máy (Không cần máy tính, không cần Root)
1. Cài đặt và mở ZDesk APK phiên bản mới nhất trên Android 11–17
2. Vào Cài đặt → Tùy chọn nhà phát triển → Gỡ lỗi không dây → Ghép nối bằng mã ghép nối
3. Nhập trực tiếp mã ghép nối 6 chữ số ngay trên thông báo của ZDesk (không cần thoát cài đặt)
4. Thư viện libadb.so tích hợp sẽ tự giải nén assets/opaldesk.jar và khởi chạy dịch vụ uid=2000`
  },
  webact: {
    en: `# 2. Web LAN Activation (No Cable, No PC ADB CLI, No Split-Screen)
1. Open ZDesk on phone -> Activate -> "Web Activate" -> Start LAN Activation Service (5m timeout)
2. Scan the QR code with Chrome/Edge on PC or tablet (https://zane-tv.github.io/ZDesk/cast/)
3. Leave phone on Android "Wireless Debugging -> Pair with pairing code"; browser auto-discovers ports
4. Type the 6-digit pairing code on PC to activate and seamlessly transition into live Web Cast`,
    vi: `# ② Kích hoạt Web qua mạng nội bộ (Không cần cáp, không cần cài ADB trên máy tính)
1. Trên điện thoại mở ZDesk → Kích hoạt → "Kích hoạt qua Web" → Bật dịch vụ mạng nội bộ (tự tắt sau 5 phút)
2. Quét mã QR bằng Chrome/Edge trên máy tính hoặc máy tính bảng (https://zane-tv.github.io/ZDesk/cast/)
3. Giữ điện thoại ở màn hình "Gỡ lỗi không dây → Ghép nối bằng mã"; trình duyệt tự tìm cổng kết nối
4. Nhập mã ghép nối 6 số trên máy tính để kích hoạt và tự chuyển thẳng sang Web Cast`
  },
  shizuku: {
    en: `# 3. Shizuku / Sui One-Tap Activation (No PC)
1. Ensure Shizuku (Wireless ADB or Sui) is running on the device
2. Open ZDesk -> tap "Activate via Shizuku" in the activation modal
3. Grant Shizuku permission to verify signature and start OpalDeskDaemon (uid=2000)`,
    vi: `# ③ Kích hoạt một chạm bằng Shizuku / Sui (Không cần máy tính)
1. Đảm bảo Shizuku (qua Gỡ lỗi không dây hoặc Sui) đang chạy trên thiết bị
2. Mở ZDesk → nhấn "Kích hoạt qua Shizuku" trong hộp thoại kích hoạt
3. Cấp quyền cho Shizuku để xác thực chữ ký và khởi chạy OpalDeskDaemon (uid=2000)`
  },
  adb: {
    en: `# 4. One-Line PC ADB Activation (plus optional zero-cert USB Web Cast forward)
adb shell "(test ! -L /data/local/tmp/opaldesk && (mkdir -m 700 /data/local/tmp/opaldesk 2>/dev/null || test -d /data/local/tmp/opaldesk) && test -d /data/local/tmp/opaldesk && test -O /data/local/tmp/opaldesk && chmod 700 /data/local/tmp/opaldesk && test ! -L /data/local/tmp/opaldesk/bin && (mkdir -m 700 /data/local/tmp/opaldesk/bin 2>/dev/null || test -d /data/local/tmp/opaldesk/bin) && test -d /data/local/tmp/opaldesk/bin && test -O /data/local/tmp/opaldesk/bin && chmod 700 /data/local/tmp/opaldesk/bin && test ! -L /data/local/tmp/opaldesk/config && (mkdir -m 700 /data/local/tmp/opaldesk/config 2>/dev/null || test -d /data/local/tmp/opaldesk/config) && test -d /data/local/tmp/opaldesk/config && test -O /data/local/tmp/opaldesk/config && chmod 700 /data/local/tmp/opaldesk/config && test ! -L /data/local/tmp/opaldesk/logs && (mkdir -m 700 /data/local/tmp/opaldesk/logs 2>/dev/null || test -d /data/local/tmp/opaldesk/logs) && test -d /data/local/tmp/opaldesk/logs && test -O /data/local/tmp/opaldesk/logs && chmod 700 /data/local/tmp/opaldesk/logs && test ! -L /data/local/tmp/opaldesk/cache && (mkdir -m 700 /data/local/tmp/opaldesk/cache 2>/dev/null || test -d /data/local/tmp/opaldesk/cache) && test -d /data/local/tmp/opaldesk/cache && test -O /data/local/tmp/opaldesk/cache && chmod 700 /data/local/tmp/opaldesk/cache && test ! -L /data/local/tmp/opaldesk/backup && (mkdir -m 700 /data/local/tmp/opaldesk/backup 2>/dev/null || test -d /data/local/tmp/opaldesk/backup) && test -d /data/local/tmp/opaldesk/backup && test -O /data/local/tmp/opaldesk/backup && chmod 700 /data/local/tmp/opaldesk/backup) && rm -f /data/local/tmp/opaldesk/cache/opd_src.apk /data/local/tmp/opaldesk/bin/opaldesk.jar.new && pm path io.github.lengsukq.opaldesk | grep '^package:' | cut -d: -f2 | head -n1 | xargs cat > /data/local/tmp/opaldesk/cache/opd_src.apk && unzip -p /data/local/tmp/opaldesk/cache/opd_src.apk assets/opaldesk.jar > /data/local/tmp/opaldesk/bin/opaldesk.jar.new && rm -f /data/local/tmp/opaldesk/cache/opd_src.apk && chmod 444 /data/local/tmp/opaldesk/bin/opaldesk.jar.new && mv -f /data/local/tmp/opaldesk/bin/opaldesk.jar.new /data/local/tmp/opaldesk/bin/opaldesk.jar && (CLASSPATH=/data/local/tmp/opaldesk/bin/opaldesk.jar nohup app_process /data/local/tmp io.github.lengsukq.opaldesk.daemon.OpalDeskDaemon >>/data/local/tmp/opaldesk/logs/opaldesk.log 2>&1 </dev/null &)"

# Optional: Zero-cert wired USB loopback for GitHub Pages Web Cast (ws://127.0.0.1:19878/ws)
adb forward tcp:19878 localabstract:opaldesk_stream`,
    vi: `# ④ Lệnh ADB một dòng từ máy tính (kèm tùy chọn chuyển tiếp USB không cần chứng chỉ cho Web Cast)
adb shell "(test ! -L /data/local/tmp/opaldesk && (mkdir -m 700 /data/local/tmp/opaldesk 2>/dev/null || test -d /data/local/tmp/opaldesk) && test -d /data/local/tmp/opaldesk && test -O /data/local/tmp/opaldesk && chmod 700 /data/local/tmp/opaldesk && test ! -L /data/local/tmp/opaldesk/bin && (mkdir -m 700 /data/local/tmp/opaldesk/bin 2>/dev/null || test -d /data/local/tmp/opaldesk/bin) && test -d /data/local/tmp/opaldesk/bin && test -O /data/local/tmp/opaldesk/bin && chmod 700 /data/local/tmp/opaldesk/bin && test ! -L /data/local/tmp/opaldesk/config && (mkdir -m 700 /data/local/tmp/opaldesk/config 2>/dev/null || test -d /data/local/tmp/opaldesk/config) && test -d /data/local/tmp/opaldesk/config && test -O /data/local/tmp/opaldesk/config && chmod 700 /data/local/tmp/opaldesk/config && test ! -L /data/local/tmp/opaldesk/logs && (mkdir -m 700 /data/local/tmp/opaldesk/logs 2>/dev/null || test -d /data/local/tmp/opaldesk/logs) && test -d /data/local/tmp/opaldesk/logs && test -O /data/local/tmp/opaldesk/logs && chmod 700 /data/local/tmp/opaldesk/logs && test ! -L /data/local/tmp/opaldesk/cache && (mkdir -m 700 /data/local/tmp/opaldesk/cache 2>/dev/null || test -d /data/local/tmp/opaldesk/cache) && test -d /data/local/tmp/opaldesk/cache && test -O /data/local/tmp/opaldesk/cache && chmod 700 /data/local/tmp/opaldesk/cache && test ! -L /data/local/tmp/opaldesk/backup && (mkdir -m 700 /data/local/tmp/opaldesk/backup 2>/dev/null || test -d /data/local/tmp/opaldesk/backup) && test -d /data/local/tmp/opaldesk/backup && test -O /data/local/tmp/opaldesk/backup && chmod 700 /data/local/tmp/opaldesk/backup) && rm -f /data/local/tmp/opaldesk/cache/opd_src.apk /data/local/tmp/opaldesk/bin/opaldesk.jar.new && pm path io.github.lengsukq.opaldesk | grep '^package:' | cut -d: -f2 | head -n1 | xargs cat > /data/local/tmp/opaldesk/cache/opd_src.apk && unzip -p /data/local/tmp/opaldesk/cache/opd_src.apk assets/opaldesk.jar > /data/local/tmp/opaldesk/bin/opaldesk.jar.new && rm -f /data/local/tmp/opaldesk/cache/opd_src.apk && chmod 444 /data/local/tmp/opaldesk/bin/opaldesk.jar.new && mv -f /data/local/tmp/opaldesk/bin/opaldesk.jar.new /data/local/tmp/opaldesk/bin/opaldesk.jar && (CLASSPATH=/data/local/tmp/opaldesk/bin/opaldesk.jar nohup app_process /data/local/tmp io.github.lengsukq.opaldesk.daemon.OpalDeskDaemon >>/data/local/tmp/opaldesk/logs/opaldesk.log 2>&1 </dev/null &)"

# Tùy chọn: Chuyển tiếp USB không cần chứng chỉ cho Web Cast (ws://127.0.0.1:19878/ws)
adb forward tcp:19878 localabstract:opaldesk_stream`
  },
  build: {
    en: `# 5. Build, Test & Deploy from Source
./scripts/init-signing.sh                         # Initialize local PKCS12 key once
./gradlew :bridge:test :helper:testDebugUnitTest  # Run full JVM unit test suite
node --test site/cast/test/*.test.mjs             # Run Web Cast protocol & Annex-B tests
./gradlew :helper:assembleRelease                 # Auto-embeds assets/opaldesk.jar
./scripts/dev-deploy.sh --logs                    # Install APK & launch daemon

# Build native Swift 6 macOS Companion
./scripts/build-macos-app.sh                      # Build & package ZDesk.app`,
    vi: `# ⑤ Biên dịch, kiểm thử và triển khai từ mã nguồn
./scripts/init-signing.sh                         # Tạo khóa ký PKCS12 cục bộ lần đầu
./gradlew :bridge:test :helper:testDebugUnitTest  # Chạy toàn bộ kiểm thử đơn vị JVM
node --test site/cast/test/*.test.mjs             # Chạy kiểm thử giao thức Web Cast & Annex-B
./gradlew :helper:assembleRelease                 # Tự đóng gói assets/opaldesk.jar và ký bản phát hành
./scripts/dev-deploy.sh --logs                    # Cài đặt APK và khởi chạy dịch vụ nền

# Biên dịch ứng dụng macOS Swift 6 gốc
./scripts/build-macos-app.sh                      # Biên dịch và đóng gói ZDesk.app`
  }
};

/* Bilingual Dictionary (English & Vietnamese) */
export const I18N = {
  en: {
    page_title: 'ZDesk — Android Desktop Workstation, Real Hardware Gallery & Layout Demo',
    nav_sim: 'Layout Demo', nav_gallery: 'Device Photos', nav_compare: 'Architecture', nav_features: 'Features', nav_arch: 'Modules', nav_dl: 'Downloads',
    nav_3d: '3D Stage', nav_web: 'Web Cast', theme_light: 'Light Frost', theme_dark: 'Obsidian', nav_get: 'View Downloads',
    hero_badge: 'DUAL WORK MODES · ANDROID 11–17 · ROOTLESS-FIRST · WEB CAST',
    hero_t1: 'One VirtualDisplay per window.', hero_t2: 'Universal Android desktop workstation.',
    hero_sub: 'Manage Android windows with separate VirtualDisplays and a client workspace. Background snapshots, external displays, and cross-device receivers are available; display, refresh rate, codecs, and input depend on the device.',
    cta_dl: 'View all clients & downloads', cta_web: 'Open Web Cast & LAN Activation', cta_gallery: 'Browse Real Hardware Captures', cta_3d: 'Enter 3D WebGL Stage →',
    sim_label: 'Interactive layout illustration (no Android device connection):', sim_focused_default: 'Desktop Workstation', sim_canvas_label: 'Layout demo · not a device display', sim_demo_status: 'Illustrative state · no device connected', lay_split2: '50/50 Split', lay_master: 'Master 2:1', lay_cols3: '3 Columns', lay_grid4: '2×2 Grid', lay_cascade: 'Free Cascade', lay_hib: 'Toggle snapshot illustration', sim_reset: 'Reset',
    release_tag: 'WORKSPACE · TWO MODES', release_title: 'A free desktop. A focused stage.', release_desc: 'Desktop mode offers icons, widgets and free windows. Stage Manager (preview) adds dedicated task groups, assisted split view, layout memory and an auto-hide Dock. Personalize your workspace with the theme center, searchable settings and Control Center.', release_link: 'View releases & changelog',
    gal_eyebrow: 'REAL HARDWARE CAPTURES · ZERO MOCKUPS', gal_title: 'Captured live on real devices.',
    gal_desc: 'All 9 screenshots were captured directly from <strong>Xiaomi Pad 8 Pro (Android 17)</strong> and <strong>Xiaomi 14 Pro (Android 16)</strong>. Click any image to inspect full-resolution Liquid Glass details.',
    hw_tab_title: 'Local Liquid Glass Multi-Window Workstation', hw_tab_light: 'Light Frost', hw_tab_dark: 'Obsidian Dark', hw_tab_ctrl: 'Control Center', hw_tab_cast: 'Desktop Cast', hw_tab_float: 'Floating App',
    hw_ph_title: 'Phone Precision Trackpad & Cast Hub', hw_ph_tp: 'Trackpad', hw_ph_cast: 'Casting State',
    flt_all: 'All Captures (9)', flt_dex: 'Multi-Window Desk (3)', flt_cast: 'Cross-Device & Float (3)', flt_console: 'Console & Settings (3)',
    cmp_eyebrow: 'ARCHITECTURE TRADE-OFFS', cmp_title: 'How does ZDesk manage windows and displays?',
    cmp_desc: 'This comparison describes ZDesk design choices. Other implementations and device behavior vary by vendor and system version.',
    cmp_h_dim: 'Dimension', cmp_h_opal: 'ZDesk', cmp_h_old: 'Common Freeform + Overlay Designs', cmp_h_oem: 'Vendor Desktop Modes',
    cmp_r1_d: 'Windowing Mode', cmp_r1_o: '<strong>Standard AOSP FULLSCREEN (1)</strong>, one dedicated VirtualDisplay per managed window', cmp_r1_old: 'Window mode and permission requirements depend on the implementation', cmp_r1_oem: 'System desktop features are provided by the vendor',
    cmp_r2_d: 'Chrome Composition', cmp_r2_o: '<strong>Client workspace composition</strong>: movement updates client geometry; size applies after commit', cmp_r2_old: 'Coordination between app content and chrome depends on the implementation', cmp_r2_oem: 'Integrated with the system desktop; layout and chrome are vendor-defined',
    cmp_r3_d: 'Display Resource Management', cmp_r3_o: '<strong>VirtualDisplayPool snapshots</strong>: background windows can release slots; capacity and restore time vary by device', cmp_r3_old: 'Window concurrency and resource policy depend on system and app', cmp_r3_oem: 'Window limits and restore policy are vendor-defined',
    cmp_r4_d: 'Cross-Device Cast', cmp_r4_o: '<strong>ZDesk Cast receivers for Android, macOS, Windows, and Web</strong>; capabilities vary by client', cmp_r4_old: 'Common solutions use their own protocols or third-party apps', cmp_r4_oem: 'Features depend on the vendor ecosystem',
    cmp_r5_d: 'External & Mouse', cmp_r5_o: '<strong>External workstation and cross-display input policies</strong>; modes depend on the device', cmp_r5_old: 'External display and input behavior vary by ROM', cmp_r5_oem: 'Monitor and peripheral support varies',
    cmp_r6_d: 'Security & Perms', cmp_r6_o: '<strong>Rootless-first</strong>; the shell daemon verifies the host APK signature', cmp_r6_old: 'Permission requirements depend on the implementation', cmp_r6_oem: 'System implementation is provided by the device vendor',
    feat_eyebrow: 'UNIVERSAL COMPOSITOR ARCHITECTURE', feat_title: 'Desktop, window, and cross-device features',
    feat_desc: 'These are the main product capabilities. Actual support depends on the device, Android version, ROM, network, and receiver.',
    f1_t: 'Adaptive Windows and Per-App Scaling', f1_d: 'Resize windows freely without choosing phone or tablet presets. Adjust and remember each app’s interface scale as a percentage. Responsive apps can use more space; some need to reload to switch layouts.',
    f2_t: 'VirtualDisplayPool Snapshot Hibernation', f2_d: 'Active windows use live displays; inactive windows can keep <code>TaskSnapshot</code> previews and release slots. Android version, ROM, memory, and task state affect capacity and restore time.',
    f3_t: 'Android, Desktop, and Web Receivers', f3_d: 'Share a desktop or app through an approved encrypted session. Choose Android, macOS, Windows, or the <a href="./cast/" style="color:var(--accent-text);text-decoration:underline">Web receiver</a>; codec, clipboard, and input support varies by client.',
    f4_t: 'Trackpad, Mouse Routing, and Display Controls', f4_d: 'Use the host as a trackpad during casting and switch the target for a physical mouse. Available actions and refresh rate depend on the device and session.',
    f5_t: 'Cross-Display Input and Compatibility Fallback', f5_d: 'Routes touch, keyboard, mouse, scroll, and stylus input. Where device access permits, <code>/dev/uhid</code> can be used when a ROM blocks cross-display injection.',
    f6_t: 'Rootless-First Activation and Verified Updates', f6_d: 'Supports on-device Wireless Debugging, <strong>Web LAN activation</strong>, Shizuku/Sui, and computer ADB. The daemon verifies the host APK signature; in-app updates check SHA-256 and package name.',
    arch_eyebrow: 'CLEAN MODULAR ARCHITECTURE', arch_title: 'Architecture modules (select one to inspect)',
    arch_desc: 'The diagram shows the main runtime modules and receivers. Platform adapters handle device-specific capabilities.',
    arch_bus_ipc: '↕ SHA-256 Verified Binder IPC · Zero-Copy GL_TEXTURE_EXTERNAL_OES ↕',
    arch_bus_stream: '↕ HEVC/H.264 + AAC · Wi-Fi TLS 1.3 / WSS WebSocket / USB ADB Forwarding ↕',
    dl_eyebrow: 'MIT OPEN SOURCE', dl_title: 'ZDesk for the host, ZDesk Cast for receivers',
    dl_desc: 'The host supports Android 11–17, with separate Android, macOS, and Windows receivers plus a Web receiver. Check each client’s system requirements.',
    dl_android_t: 'ZDesk Android Host (APK)',
    dl_android_d: 'Embeds matching signed <code>opaldesk.jar</code> daemon. Supports local multi-window workstation, external monitors, cross-device casting, Web LAN activation & verified GitHub OTA.',
    dl_cast_t: 'ZDesk Cast Android Receiver (APK)', dl_cast_d: 'Standalone Android receiver for Android 5.0 and later. The receiving device does not need the ZDesk daemon.',
    dl_mac_t: 'ZDesk macOS Companion (ZIP)',
    dl_mac_d: 'Pure native Swift 6 macOS companion app featuring USB & Wi-Fi TLS low-latency HEVC video, AAC audio, real Android app icons, clipboard sync, and Command→Ctrl mapping.',
    dl_windows_t: 'ZDesk Cast Windows Client', dl_windows_d: 'Windows 10/11 x64 desktop client built with Tauri v2 and WebView2.',
    dl_web_t: 'ZDesk Cast Web Receiver & LAN Hub',
    dl_web_d: 'Open directly in Chrome/Edge on Windows, Linux, macOS, or tablets: WebCodecs H.264/HEVC + AAC audio, mouse/touch/IME, file drop, and cable-free QR LAN engine activation.',
    dl_android_btn: 'Download Latest APK on Releases', dl_cast_btn: 'View Android Receiver Releases', dl_mac_btn: 'View macOS Releases', dl_windows_btn: 'View Windows Releases', dl_web_btn: 'Launch Web Cast Receiver →',
    tab_wireless: '① On-Device Wireless ADB', tab_webact: '② Web LAN Activation', tab_shizuku: '③ Shizuku / Sui', tab_adb: '④ One-Line PC ADB', tab_build: '⑤ Build from Source',
    btn_copy: 'Copy', ft_web: 'Web Cast Receiver', ft_3d: '3D Interactive Stage'
  },
  vi: {
    page_title: 'ZDesk — Bàn làm việc Android đa cửa sổ, Thư viện ảnh thực tế & Mô phỏng bố cục',
    nav_sim: 'Mô phỏng', nav_gallery: 'Ảnh thực tế', nav_compare: 'Kiến trúc', nav_features: 'Tính năng', nav_arch: 'Mô-đun', nav_dl: 'Tải về',
    nav_3d: 'Sân khấu 3D', nav_web: 'Truyền Web', theme_light: 'Sáng tinh khôi', theme_dark: 'Tối Obsidian', nav_get: 'Xem bản tải',
    hero_badge: 'HAI CHẾ ĐỘ LÀM VIỆC · ANDROID 11–17 · KHÔNG CẦN ROOT · WEB CAST',
    hero_t1: 'Mỗi cửa sổ một VirtualDisplay riêng.', hero_t2: 'Bàn làm việc Android đa nền tảng.',
    hero_sub: 'Quản lý cửa sổ Android trên các VirtualDisplay độc lập cùng không gian làm việc mượt mà. Hỗ trợ ảnh chụp nền, màn hình ngoài và trình nhận đa thiết bị; hiển thị, tần số quét và bộ giải mã tùy thuộc thiết bị.',
    cta_dl: 'Xem tất cả ứng dụng & tải về', cta_web: 'Mở Truyền Web & Kích hoạt LAN', cta_gallery: 'Xem ảnh chụp thiết bị thật', cta_3d: 'Vào sân khấu 3D WebGL →',
    sim_label: 'Mô phỏng bố cục đa cửa sổ tương tác (chạy trên trình duyệt, không nối thiết bị):', sim_focused_default: 'Bàn làm việc', sim_canvas_label: 'Mô phỏng bố cục · không phải màn hình thật', sim_demo_status: 'Trạng thái minh họa · chưa nối thiết bị', lay_split2: 'Chia đôi 50/50', lay_master: 'Chính phụ 2:1', lay_cols3: 'Chia 3 cột', lay_grid4: 'Lưới 2×2', lay_cascade: 'Xếp tầng tự do', lay_hib: 'Chuyển trạng thái ngủ đông', sim_reset: 'Đặt lại',
    release_tag: 'KHÔNG GIAN LÀM VIỆC · HAI CHẾ ĐỘ', release_title: 'Bàn làm việc tự do. Điều phối tập trung.', release_desc: 'Chế độ Bàn làm việc mang đến biểu tượng, tiện ích và cửa sổ tự do. Stage Manager (xem trước) bổ sung nhóm tác vụ riêng, chia màn hình thông minh, ghi nhớ bố cục và thanh Dock tự ẩn. Dễ dàng cá nhân hóa qua trung tâm chủ đề, cài đặt tìm kiếm nhanh và Trung tâm điều khiển.', release_link: 'Xem phát hành & nhật ký thay đổi',
    gal_eyebrow: 'ẢNH CHỤP THIẾT BỊ THẬT · KHÔNG DÙNG MOCKUP', gal_title: 'Trải nghiệm thực tế, thấy sao dùng vậy.',
    gal_desc: 'Toàn bộ 9 ảnh chụp đều lấy trực tiếp từ <strong>Xiaomi Pad 8 Pro (Android 17)</strong> và <strong>Xiaomi 14 Pro (Android 16)</strong>. Nhấn vào bất kỳ ảnh nào để phóng to chi tiết giao diện kính mờ độ phân giải gốc.',
    hw_tab_title: 'Bàn làm việc đa cửa sổ kính mờ trên máy', hw_tab_light: 'Sáng tinh khôi', hw_tab_dark: 'Tối Obsidian', hw_tab_ctrl: 'Trung tâm ĐK', hw_tab_cast: 'Truyền không dây', hw_tab_float: 'Cửa sổ nổi',
    hw_ph_title: 'Bàn di chuột chính xác & Trung tâm truyền trên điện thoại', hw_ph_tp: 'Bàn di chuột', hw_ph_cast: 'Đang truyền',
    flt_all: 'Tất cả ảnh (9)', flt_dex: 'Bàn làm việc đa cửa sổ (3)', flt_cast: 'Liên thiết bị & Cửa sổ nổi (3)', flt_console: 'Bảng điều khiển & Cài đặt (3)',
    cmp_eyebrow: 'SO SÁNH KIẾN TRÚC', cmp_title: 'ZDesk quản lý cửa sổ và màn hình như thế nào?',
    cmp_desc: 'Bảng so sánh dưới đây làm rõ lựa chọn thiết kế của ZDesk. Cách hoạt động của các giải pháp khác tùy thuộc hãng sản xuất và phiên bản hệ điều hành.',
    cmp_h_dim: 'Tiêu chí', cmp_h_opal: 'ZDesk', cmp_h_old: 'Giải pháp Freeform + Lớp phủ phổ thông', cmp_h_oem: 'Chế độ máy tính của hãng',
    cmp_r1_d: 'Chế độ chạy cửa sổ', cmp_r1_o: '<strong>Chuẩn AOSP FULLSCREEN (1)</strong>, mỗi cửa sổ được cấp một VirtualDisplay độc lập', cmp_r1_old: 'Chế độ cửa sổ và quyền hệ thống tùy thuộc từng giải pháp', cmp_r1_oem: 'Gắn chặt với khung hệ thống riêng của từng hãng',
    cmp_r2_d: 'Kết xuất khung cửa sổ', cmp_r2_o: '<strong>Kết xuất trong không gian máy khách</strong>: kéo cửa sổ chỉ cập nhật tọa độ, thả tay mới đổi kích thước', cmp_r2_old: 'Sự đồng bộ giữa nội dung và khung cửa sổ tùy cách cài đặt', cmp_r2_oem: 'Tích hợp sẵn nhưng khó tùy biến giao diện và mẫu chia khung',
    cmp_r3_d: 'Quản lý tài nguyên đa cửa sổ', cmp_r3_o: '<strong>VirtualDisplayPool ngủ đông bằng ảnh chụp</strong>: cửa sổ nền giải phóng khe màn hình; số khe tùy thiết bị', cmp_r3_old: 'Giới hạn cửa sổ và chính sách tài nguyên phụ thuộc hệ thống', cmp_r3_oem: 'Giới hạn số cửa sổ và cơ chế khôi phục do hãng quyết định',
    cmp_r4_d: 'Kết nối đa thiết bị', cmp_r4_o: '<strong>Trình nhận ZDesk Cast cho Android, macOS, Windows và Web</strong>; tính năng tùy từng nền tảng', cmp_r4_old: 'Thường phải dùng giao thức riêng hoặc ứng dụng bên thứ ba', cmp_r4_oem: 'Phụ thuộc hệ sinh thái đóng của từng hãng',
    cmp_r5_d: 'Màn hình ngoài & Phím chuột', cmp_r5_o: '<strong>Hỗ trợ bàn làm việc màn hình ngoài & định tuyến nhập liệu liên màn hình</strong>; chế độ tùy thiết bị', cmp_r5_old: 'Màn hình ngoài và điều khiển chuột khác nhau tùy ROM', cmp_r5_oem: 'Phạm vi hỗ trợ màn hình và thiết bị ngoại vi khác nhau',
    cmp_r6_d: 'Quyền hạn & Bảo mật', cmp_r6_o: '<strong>Ưu tiên không cần Root</strong>; dịch vụ nền shell xác thực chữ ký APK máy chủ', cmp_r6_old: 'Yêu cầu quyền hạn tùy từng cách triển khai', cmp_r6_oem: 'Cung cấp ở cấp độ hệ thống bởi nhà sản xuất thiết bị',
    feat_eyebrow: 'KIẾN TRÚC KẾT XUẤT ĐA NỀN TẢNG', feat_title: 'Tính năng bàn làm việc, cửa sổ và liên thiết bị',
    feat_desc: 'Tổng hợp các năng lực chính của sản phẩm. Hỗ trợ thực tế phụ thuộc vào thiết bị, phiên bản Android, ROM, mạng và thiết bị nhận.',
    f1_t: 'Cửa sổ thích ứng & Thu phóng từng ứng dụng', f1_d: 'Tự do kéo chỉnh kích thước cửa sổ mà không cần chọn sẵn kiểu điện thoại hay máy tính bảng. Chỉnh và ghi nhớ tỷ lệ phần trăm giao diện cho từng ứng dụng.',
    f2_t: 'VirtualDisplayPool ngủ đông bằng ảnh chụp', f2_d: 'Cửa sổ hoạt động dùng màn hình trực tiếp; cửa sổ nền lưu <code>TaskSnapshot</code> và giải phóng khe hiển thị. Số khe và tốc độ mở lại tùy thuộc thiết bị và ROM.',
    f3_t: 'Trình nhận Android, máy tính và Web', f3_d: 'Chia sẻ toàn bộ bàn làm việc hoặc một ứng dụng qua phiên mã hóa đã cấp phép trên Android, macOS, Windows hoặc <a href="./cast/" style="color:var(--accent-text);text-decoration:underline">trình nhận Web</a>.',
    f4_t: 'Bàn di chuột, định tuyến chuột & điều khiển màn hình', f4_d: 'Dùng điện thoại làm bàn di chuột khi đang truyền màn hình và chuyển đích cho chuột vật lý; hỗ trợ tắt màn hình máy chủ tiết kiệm pin.',
    f5_t: 'Nhập liệu liên màn hình & Dự phòng tương thích', f5_d: 'Định tuyến cảm ứng, bàn phím, chuột, con lăn và bút cảm ứng. Khi ROM chặn tiêm sự kiện liên màn hình, tự động hỗ trợ dự phòng <code>/dev/uhid</code> nếu thiết bị cho phép.',
    f6_t: 'Kích hoạt không Root & Cập nhật có xác thực', f6_d: 'Hỗ trợ Gỡ lỗi không dây ngay trên máy, <strong>Kích hoạt Web qua LAN</strong>, Shizuku/Sui và ADB máy tính. Dịch vụ nền kiểm tra chữ ký APK; cập nhật ứng dụng xác minh SHA-256.',
    arch_eyebrow: 'KIẾN TRÚC MÔ-ĐUN RÕ RÀNG', arch_title: 'Các mô-đun kiến trúc (chọn một khối để xem chi tiết)',
    arch_desc: 'Sơ đồ thể hiện các mô-đun vận hành chính và nhóm trình nhận. Tầng thích ứng nền tảng xử lý sự khác biệt giữa từng thiết bị.',
    arch_bus_ipc: '↕ Binder IPC xác thực chữ ký SHA-256 · GL_TEXTURE_EXTERNAL_OES không sao chép ↕',
    arch_bus_stream: '↕ HEVC/H.264 + AAC · Wi-Fi TLS 1.3 / WSS WebSocket / Chuyển tiếp cổng USB ADB ↕',
    dl_eyebrow: 'MÃ NGUỒN MỞ MIT', dl_title: 'ZDesk cho thiết bị chủ, ZDesk Cast cho thiết bị nhận',
    dl_desc: 'Thiết bị chủ hỗ trợ Android 11–17, đi kèm trình nhận Android, macOS, Windows và trình nhận Web không cần cài đặt.',
    dl_android_t: 'ZDesk máy chủ Android (APK)',
    dl_android_d: 'Tích hợp sẵn dịch vụ nền <code>opaldesk.jar</code> cùng chữ ký. Hỗ trợ bàn làm việc đa cửa sổ, màn hình ngoài, truyền liên thiết bị, kích hoạt Web LAN và cập nhật GitHub OTA.',
    dl_cast_t: 'ZDesk Cast trình nhận Android (APK)', dl_cast_d: 'Ứng dụng nhận Android độc lập từ Android 5.0 trở lên; thiết bị nhận không cần kích hoạt dịch vụ nền ZDesk.',
    dl_mac_t: 'ZDesk đồng hành macOS (ZIP)',
    dl_mac_d: 'Ứng dụng macOS Swift 6 gốc hỗ trợ truyền USB & Wi-Fi TLS độ trễ thấp, video HEVC, âm thanh AAC, biểu tượng ứng dụng Android thật và đồng bộ bảng nhớ tạm.',
    dl_windows_t: 'ZDesk Cast cho Windows', dl_windows_d: 'Ứng dụng máy tính Windows 10/11 x64 xây dựng bằng Tauri v2 và WebView2.',
    dl_web_t: 'ZDesk Cast Web & Kích hoạt LAN',
    dl_web_d: 'Mở ngay bằng Chrome/Edge trên Windows, Linux, macOS hoặc máy tính bảng: WebCodecs H.264/HEVC + âm thanh AAC, chuột/cảm ứng/bộ gõ, kéo thả tệp và kích hoạt qua mã QR.',
    dl_android_btn: 'Tải APK mới nhất trên Releases', dl_cast_btn: 'Xem bản tải Android Receiver', dl_mac_btn: 'Xem bản tải macOS', dl_windows_btn: 'Xem bản tải Windows', dl_web_btn: 'Mở trình nhận Web Cast →',
    tab_wireless: '① Gỡ lỗi không dây', tab_webact: '② Kích hoạt Web LAN', tab_shizuku: '③ Shizuku / Sui', tab_adb: '④ ADB một dòng', tab_build: '⑤ Biên dịch nguồn',
    btn_copy: 'Sao chép', ft_web: 'Trình nhận Web Cast', ft_3d: 'Sân khấu 3D tương tác'
  }
};
