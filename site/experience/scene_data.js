/* ==========================================================================
   ZDesk 3D Stage Static Data, EN/VI Bilingual Dictionary & Three.js Loader
   ========================================================================== */

export const THEME_KEY = 'opaldesk-showcase-theme-v1';
export const LANG_KEY = 'opaldesk-showcase-lang-v1';

const ESM_CANDIDATES = [
  'https://cdn.jsdelivr.net/npm/three@0.170.0/build/three.module.js',
  'https://unpkg.com/three@0.170.0/build/three.module.js'
];
const UMD_CANDIDATES = [
  'https://cdnjs.cloudflare.com/ajax/libs/three.js/0.158.0/three.min.js',
  'https://cdn.jsdelivr.net/npm/three@0.158.0/build/three.min.js'
];

/* Stage 02: Illustrative VirtualDisplayPool states using generated workspace interfaces. */
export const POOL_SLOTS = [
  { id: 'win-1', en: 'Light Desk · Example', vi: 'Bàn sáng · Minh họa', titleEn: 'Light Workstation', titleVi: 'Bàn làm việc sáng', subEn: 'VirtualDisplay · Demo', subVi: 'VirtualDisplay · Minh họa', live: true, accent: '#0071E3', shot: 'dexLight' },
  { id: 'win-2', en: 'Dark Desk · Example', vi: 'Bàn tối · Minh họa', titleEn: 'Dark Workstation', titleVi: 'Bàn làm việc tối', subEn: 'VirtualDisplay · Demo', subVi: 'VirtualDisplay · Minh họa', live: true, accent: '#22B8CF', shot: 'dexDark' },
  { id: 'win-3', en: 'Control · Example', vi: 'Điều khiển · Minh họa', titleEn: 'Control Center', titleVi: 'Trung tâm điều khiển', subEn: 'DPI Preset Demo', subVi: 'Cấu hình DPI mẫu', live: true, accent: '#5E7CE2', shot: 'dexCtrlDark' },
  { id: 'win-4', en: 'Wireless Cast · Example', vi: 'Truyền không dây · Mẫu', titleEn: 'Wireless Desktop Cast', titleVi: 'Truyền bàn làm việc', subEn: 'Wireless Session Demo', subVi: 'Phiên không dây mẫu', live: true, accent: '#2997FF', shot: 'castDesktop' },
  { id: 'win-5', en: 'Console · Snap', vi: 'Điều khiển · Ảnh chụp', titleEn: 'Console', titleVi: 'Bảng điều khiển', subEn: 'TaskSnapshot · Preview', subVi: 'TaskSnapshot · Ngủ đông', live: false, accent: '#30D158', shot: 'console' },
  { id: 'win-6', en: 'Settings · Snap', vi: 'Cài đặt · Ảnh chụp', titleEn: 'Settings', titleVi: 'Cài đặt hệ thống', subEn: 'TaskSnapshot · Preview', subVi: 'TaskSnapshot · Ngủ đông', live: false, accent: '#34D399', shot: 'settings' }
];

export const TOPO_PRESETS = {
  cast: {
    enQuote: '"A phone and tablet can share a desktop over LAN, with trackpad controls available on the sender. Support depends on the devices and connection."',
    viQuote: '"Điện thoại và máy tính bảng có thể chia sẻ bàn làm việc qua mạng nội bộ, kết hợp bàn di chuột chính xác ngay trên máy phát."',
    enMeta: 'Wi-Fi TLS 1.3 · TOFU Fingerprint · Anti-Loop Cast Lock',
    viMeta: 'Wi-Fi TLS 1.3 · Vân tay TOFU · Khóa chống lặp chiều truyền'
  },
  float: {
    enQuote: '"Any phone app lifts into a macOS Liquid Glass floating window hovering directly over your tablet at razor-sharp 1:1 host DPI."',
    viQuote: '"Mọi ứng dụng điện thoại có thể nổi trực tiếp trên máy tính bảng dưới dạng cửa sổ kính mờ độc lập, sắc nét theo tỷ lệ DPI gốc 1:1."',
    enMeta: 'PeerFloatingAppService · TYPE_IME_REQUEST Remote IME Forwarding',
    viMeta: 'PeerFloatingAppService · TYPE_IME_REQUEST Chuyển tiếp bộ gõ tự động'
  },
  mac: {
    enQuote: '"USB-C / HDMI output depends on the device, dock, and monitor. The Swift 6 Mac companion or Web receiver can also receive desktop video and audio."',
    viQuote: '"Xuất màn hình ngoài USB-C / HDMI độ phân giải cao, hoặc kết nối ứng dụng macOS Swift 6 gốc và trình nhận Web để truyền cả hình ảnh lẫn âm thanh."',
    enMeta: 'ExternalMonitor · ZDesk macOS Swift 6 · GitHub Pages WebCodecs Receiver',
    viMeta: 'ExternalMonitor · ZDesk macOS Swift 6 · Trình nhận WebCodecs không cài đặt'
  }
};

export const WAFER_SPECS = [
  {
    id: 'wafer-mac',
    y: 1.56,
    z: 0.30,
    accent: '#D99B43',
    en: 'LAYER 04 · ZDesk macOS (Swift 6) / Web Receiver & 2K/4K Monitor',
    vi: 'TẦNG 04 · ZDesk macOS (Swift 6) / Trình nhận Web & Màn hình 2K/4K',
    tag: '04 · OUTPUT',
    titleEn: 'Mac · Web Receiver · 2K/4K Display',
    titleVi: 'Mac · Trình nhận Web · Màn hình 2K/4K',
    subEn: 'Native Swift 6 · WebCodecs + WSS · Two-Way Clipboard',
    subVi: 'Swift 6 gốc · WebCodecs + WSS · Bảng nhớ tạm hai chiều',
    pill: 'HEVC · WSS'
  },
  {
    id: 'wafer-helper',
    y: 0.52,
    z: 0.10,
    accent: '#2997FF',
    en: 'LAYER 03 · :helper Compose GPU Workspace',
    vi: 'TẦNG 03 · Không gian kết xuất GPU Compose (:helper)',
    tag: '03 · CLIENT',
    titleEn: 'OpalCompositorWorkspace',
    titleVi: 'OpalCompositorWorkspace',
    subEn: 'Unified window content & chrome · Commit-on-release resize',
    subVi: 'Kết xuất nội dung & khung đồng nhất · Đổi kích thước khi thả tay',
    pill: 'GPU Composition'
  },
  {
    id: 'wafer-pool',
    y: -0.52,
    z: -0.10,
    accent: '#30D158',
    en: 'LAYER 02 · VirtualDisplayPool LRU + InputManager & /dev/uhid',
    vi: 'TẦNG 02 · Nhóm VirtualDisplayPool LRU + InputManager & /dev/uhid',
    tag: '02 · ENGINE',
    titleEn: 'VirtualDisplayPool & InputRouter',
    titleVi: 'VirtualDisplayPool & InputRouter',
    subEn: 'Standard FULLSCREEN (1) · Snapshot sleep · /dev/uhid fallback',
    subVi: 'Chuẩn FULLSCREEN (1) · Ngủ đông ảnh chụp · Dự phòng /dev/uhid',
    pill: 'LRU · /dev/uhid'
  },
  {
    id: 'wafer-daemon',
    y: -1.56,
    z: -0.30,
    accent: '#5E7CE2',
    en: 'LAYER 01 · :bridge Shell Daemon (uid=2000 · SHA-256 Verified)',
    vi: 'TẦNG 01 · Dịch vụ nền Shell (:bridge · uid=2000 · Xác thực SHA-256)',
    tag: '01 · DAEMON',
    titleEn: 'OpalDeskDaemon · uid=2000',
    titleVi: 'OpalDeskDaemon · uid=2000',
    subEn: 'Java 11 · Fail-closed shell drop · APK signature verify',
    subVi: 'Java 11 · Hạ quyền Shell an toàn · Kiểm tra chữ ký APK',
    pill: 'SHA-256 IPC'
  }
];

export const STAGE_TAGS = {
  en: [
    '00 · INTERACTIVE 3D WORKSTATION',
    '01 · TWO WORK MODES',
    '02 · LRU SNAPSHOT CAROUSEL',
    '03 · PHONE ↔ TABLET ↔ MAC CAST',
    '04 · 4-TIER ROOTLESS ARCHITECTURE',
    '05 · DOWNLOAD LATEST & OPEN SOURCE'
  ],
  vi: [
    '00 · BÀN LÀM VIỆC 3D TƯƠNG TÁC',
    '01 · HAI CHẾ ĐỘ & ĐỘNG CƠ CỬA SỔ',
    '02 · VÒNG XOAY ẢNH CHỤP LRU',
    '03 · TRUYỀN ĐA THIẾT BỊ KHÔNG GIAN',
    '04 · KIẾN TRÚC 4 TẦNG KHÔNG ROOT',
    '05 · TẢI BẢN MỚI NHẤT & MÃ NGUỒN MỞ'
  ]
};

export const I18N = {
  en: {
    page_title: 'ZDesk — Android Desktop Workstation & Cross-Device Receivers',
    ch_0: 'Prologue · Interactive 3D Workstation',
    ch_1: 'Desktop · Stage Manager · Window Engine',
    ch_2: 'VirtualDisplayPool LRU Snapshot Carousel',
    ch_3: 'Spatial Phone ↔ Tablet ↔ Mac ↔ Web Casting',
    ch_4: '4-Tier Rootless uid=2000 Architecture',
    ch_5: 'Download Latest APK, Mac App & Web Cast',
    nav_overview: '2D View',
    nav_web: 'Web Cast',
    theme_light: 'Light Frost',
    theme_dark: 'Obsidian',
    sound_on: 'Sound',
    sound_off: 'Muted',
    btn_play: 'Auto Tour',
    btn_pause: 'Pause Tour',
    nav_get: 'Get APK',
    rail_0: '00 · Interactive Workstation',
    rail_1: '01 · Work Modes',
    rail_2: '02 · LRU Carousel',
    rail_3: '03 · Spatial Cast',
    rail_4: '04 · 4-Wafer Arch',
    rail_5: '05 · Download',
    s0_eyebrow: 'DUAL WORK MODES · ANDROID 11–17 · ROOTLESS-FIRST · MIT OPEN SOURCE',
    s0_title: '<span class="title-clause">A free desktop. A focused stage.</span><span class="title-clause">Android desktop, reborn.</span>',
    s0_desc: '<span class="prose-clause">Android windows run on separate VirtualDisplays and are arranged in the client workspace.</span><span class="prose-clause">Connect Android, macOS, Windows, or Web receivers; display and input support varies by device.</span>',
    s0_trigger: 'Toggle 3D Exploded Layer View',
    s0_web_cta: 'Open Web Cast & LAN Activation',
    s0_overview_cta: 'Open 2D Gallery & Layout Illustration',
    s0_scroll: 'Scroll or drag stage to inspect hardware · Keys ↑ / ↓ & 1–6',
    s1_eyebrow: '01 / 05 · WORKSPACE',
    s1_title: 'One engine.<br/>Two ways to work.',
    s1_desc: 'Move from a free desktop to a focused stage. Task groups, snapping and assisted split view share one virtual-display engine. Resize windows and scale each app independently without phone or tablet display presets.',
    mode_desktop: 'Desktop', mode_stage: 'Stage', mode_split: 'Split view', mode_engine: 'Engine',
    mode_caption: 'Click apps, task groups or the Dock on the screen. Drag the split divider. Browser simulation, not a device connection.',
    s1_m1: 'Window movement updates client geometry',
    s1_m2: 'Adaptive layout · Per-app scale',
    s1_m3: 'Light / dark display examples',
    s1_link: 'View the interactive 2D layout illustration',
    s2_eyebrow: '02 / 05 · VIRTUALDISPLAYPOOL LRU',
    s2_title: 'Manage display resources.<br/>Keep snapshots for inactive windows.',
    s2_desc: 'The 3D window arc illustrates VirtualDisplayPool states. Available slots and restore time vary with Android version, ROM, and app behavior.',
    s2_link: 'Browse all 9 real Xiaomi Pad 8 Pro & Xiaomi 14 Pro captures',
    s3_eyebrow: '03 / 05 · ZDESK CAST · MAC · WEB',
    s3_title: 'Phone, tablet, and receiver clients.<br/>Connected across devices.',
    s3_desc: 'Share a desktop or single app between Android devices, or connect macOS, Windows, and Web receivers. Display, codec, and input support depend on the device and client:',
    t_cast: 'Phone → Tablet Wireless Desktop + Precision Trackpad',
    t_float: 'Standalone Floating App Lifting from Phone to Tablet',
    t_mac: 'USB-C 2K/4K Monitor + Native Mac App & Web Browser Cast',
    s3_web_link: 'Launch Web Cast Receiver (Zero-Install Browser)',
    s3_link: 'Inspect live casting, floating app & trackpad captures',
    s4_eyebrow: '04 / 05 · FOUR-WAFER ROOTLESS STACK',
    s4_title: 'Layered architecture.<br/>Rootless-first operation.',
    s4_desc: 'Explore the shell daemon, VirtualDisplay pool, input router, Android workspace, and Android, macOS, Windows, and Web receivers by hovering over a layer.',
    s4_m1: 'Daemon runs as Android shell',
    s4_m2: 'Conditional /dev/uhid fallback',
    s4_m3: 'SHA-256 Binder auth + GitHub OTA',
    s4_link: 'Open Multi-Tier Module Inspector on 2D Page',
    s5_eyebrow: 'ZDESK · ANDROID 11–17 · MACOS · WINDOWS · WEB · MIT',
    s5_title: '<span class="title-clause">An Android desktop workstation.</span><span class="title-clause">Connect compatible receiver clients.</span>',
    s5_desc: 'Free MIT open source. Activate with built-in Wireless Debugging or QR-guided Web LAN Activation, with SHA-256 verified GitHub Releases OTA.',
    s5_cta_apk: 'View all clients & downloads',
    s5_cta_web: 'Open Web Cast & LAN Activation →',
    s5_cta_home: 'Open the 2D gallery & layout illustration →',
    p_web: 'Web Cast & LAN Activation',
    p_sim: 'Interactive Layout Demo',
    p_gallery: 'Real Device Gallery',
    p_compare: 'Architecture Compare',
    p_features: 'Core Capabilities',
    p_arch: 'System Blueprint',
    p_dl: 'Activation Guide'
  },
  vi: {
    page_title: 'ZDesk — Bàn làm việc Android đa cửa sổ & Hệ sinh thái trình nhận đa thiết bị',
    ch_0: 'Mở đầu · Bàn làm việc 3D tương tác',
    ch_1: 'Bàn làm việc · Stage Manager · Động cơ cửa sổ',
    ch_2: 'Vòng xoay ảnh chụp ngủ đông VirtualDisplayPool LRU',
    ch_3: 'Truyền không dây Điện thoại ↔ Máy tính bảng ↔ Mac ↔ Web',
    ch_4: 'Kiến trúc 4 tầng không Root (uid=2000)',
    ch_5: 'Tải APK, Ứng dụng Mac & Mở Web Cast',
    nav_overview: 'Xem bản 2D',
    nav_web: 'Truyền Web',
    theme_light: 'Sáng tinh khôi',
    theme_dark: 'Tối Obsidian',
    sound_on: 'Âm thanh',
    sound_off: 'Tắt tiếng',
    btn_play: 'Tự động dẫn',
    btn_pause: 'Tạm dừng',
    nav_get: 'Tải APK',
    rail_0: '00 · Bàn làm việc 3D',
    rail_1: '01 · Hai chế độ',
    rail_2: '02 · Vòng xoay LRU',
    rail_3: '03 · Truyền đa thiết bị',
    rail_4: '04 · Kiến trúc 4 tầng',
    rail_5: '05 · Tải về',
    s0_eyebrow: 'HAI CHẾ ĐỘ LÀM VIỆC · ANDROID 11–17 · KHÔNG CẦN ROOT · MÃ NGUỒN MỞ MIT',
    s0_title: '<span class="title-clause">Bàn làm việc tự do. Điều phối tập trung.</span><span class="title-clause">Tái định nghĩa máy tính Android.</span>',
    s0_desc: '<span class="prose-clause">Mỗi cửa sổ Android chạy trên một VirtualDisplay độc lập trong không gian làm việc mượt mà.</span><span class="prose-clause">Kết nối trình nhận Android, macOS, Windows hoặc Web; khả năng hiển thị tùy thuộc thiết bị.</span>',
    s0_trigger: 'Bật / Tắt chế độ tách lớp 3D',
    s0_web_cta: 'Mở Truyền Web & Kích hoạt LAN',
    s0_overview_cta: 'Xem thư viện ảnh 2D & Mô phỏng bố cục',
    s0_scroll: 'Cuộn trang hoặc kéo nền để xoay thiết bị · Phím ↑ / ↓ và 1–6',
    s1_eyebrow: '01 / 05 · KHÔNG GIAN LÀM VIỆC',
    s1_title: 'Một động cơ.<br/>Hai cách làm việc.',
    s1_desc: 'Chuyển mượt mà giữa Bàn làm việc tự do và Stage Manager tập trung. Nhóm tác vụ, hút cạnh và chia đôi thông minh dùng chung một động cơ màn hình ảo; tự do đổi kích thước và chỉnh tỷ lệ từng ứng dụng.',
    mode_desktop: 'Bàn làm việc', mode_stage: 'Stage', mode_split: 'Chia đôi', mode_engine: 'Động cơ',
    mode_caption: 'Nhấn trực tiếp vào ứng dụng, nhóm tác vụ hoặc thanh Dock trên màn hình, hay kéo thanh chia giữa. Mô phỏng trên trình duyệt, không kết nối máy thật.',
    s1_m1: 'Kéo cửa sổ chỉ cập nhật tọa độ máy khách',
    s1_m2: 'Bố cục tự động · Tỷ lệ riêng từng ứng dụng',
    s1_m3: 'Hỗ trợ chủ đề sáng và tối',
    s1_link: 'Xem bản mô phỏng bố cục tương tác 2D',
    s2_eyebrow: '02 / 05 · VIRTUALDISPLAYPOOL LRU',
    s2_title: 'Quản lý tài nguyên màn hình ảo.<br/>Lưu ảnh chụp cho cửa sổ nền.',
    s2_desc: 'Vòng cung 3D minh họa vòng đời VirtualDisplayPool: thẻ chuyển đổi giữa trạng thái trực tiếp và ảnh chụp ngủ đông. Số khe khả dụng và tốc độ mở lại tùy thuộc Android, ROM và ứng dụng.',
    s2_link: 'Xem đủ 9 ảnh chụp thực tế trên Xiaomi Pad 8 Pro & Xiaomi 14 Pro',
    s3_eyebrow: '03 / 05 · ZDESK CAST · MAC · WEB',
    s3_title: 'Điện thoại, máy tính bảng và đa nền tảng.<br/>Kết nối xuyên suốt.',
    s3_desc: 'Chia sẻ toàn bộ bàn làm việc hoặc từng ứng dụng đơn lẻ giữa các máy Android, hoặc kết nối macOS, Windows và trình duyệt Web:',
    t_cast: 'Truyền không dây Điện thoại → Máy tính bảng + Bàn di chuột chính xác',
    t_float: 'Cửa sổ ứng dụng nổi độc lập bay từ điện thoại sang máy tính bảng',
    t_mac: 'Màn hình ngoài USB-C 2K/4K + Ứng dụng Mac gốc & Trình nhận Web',
    s3_web_link: 'Mở trình nhận Web Cast ngay (Không cần cài đặt)',
    s3_link: 'Xem ảnh thực tế truyền màn hình, cửa sổ nổi và bàn di chuột',
    s4_eyebrow: '04 / 05 · KIẾN TRÚC 4 TẦNG KHÔNG ROOT',
    s4_title: 'Kiến trúc phân tầng.<br/>Ưu tiên vận hành không Root.',
    s4_desc: 'Di chuột qua từng tầng để khám phá dịch vụ nền shell, nhóm VirtualDisplay, bộ định tuyến nhập liệu, không gian Android và các trình nhận macOS, Windows, Web.',
    s4_m1: 'Dịch vụ nền chạy ở quyền Shell',
    s4_m2: 'Tự động dự phòng /dev/uhid khi cần',
    s4_m3: 'Xác thực Binder SHA-256 + GitHub OTA',
    s4_link: 'Mở bảng kiểm tra kiến trúc chi tiết ở trang 2D',
    s5_eyebrow: 'ZDESK · ANDROID 11–17 · MACOS · WINDOWS · WEB · MIT',
    s5_title: '<span class="title-clause">Bàn làm việc Android đa cửa sổ.</span><span class="title-clause">Kết nối mọi thiết bị nhận tương thích.</span>',
    s5_desc: 'Mã nguồn mở MIT miễn phí vĩnh viễn. Kích hoạt dễ dàng bằng Gỡ lỗi không dây ngay trên máy hoặc quét QR qua Web LAN, hỗ trợ cập nhật GitHub Releases có xác thực SHA-256.',
    s5_cta_apk: 'Xem tất cả ứng dụng & tải về',
    s5_cta_web: 'Mở Truyền Web & Kích hoạt LAN →',
    s5_cta_home: 'Vào trang 2D xem ảnh thực tế & mô phỏng →',
    p_web: 'Truyền Web & Kích hoạt LAN',
    p_sim: 'Mô phỏng bố cục tương tác',
    p_gallery: 'Thư viện ảnh thiết bị thật',
    p_compare: 'So sánh kiến trúc',
    p_features: 'Tính năng cốt lõi',
    p_arch: 'Sơ đồ hệ thống',
    p_dl: 'Hướng dẫn kích hoạt'
  }
};

function loadScript(src, timeoutMs = 1500) {
  return new Promise((resolve, reject) => {
    if (window.THREE && window.THREE.WebGLRenderer) return resolve(window.THREE);
    const s = document.createElement('script');
    const timer = setTimeout(() => { s.remove(); reject(new Error('timeout')); }, timeoutMs);
    s.src = src;
    s.async = true;
    s.onload = () => {
      clearTimeout(timer);
      if (window.THREE && window.THREE.WebGLRenderer) resolve(window.THREE);
      else reject(new Error('no THREE'));
    };
    s.onerror = () => { clearTimeout(timer); s.remove(); reject(new Error('err')); };
    document.head.appendChild(s);
  });
}

export async function loadThree() {
  if (window.THREE && window.THREE.WebGLRenderer) return window.THREE;
  for (const url of ESM_CANDIDATES) {
    try {
      const mod = await Promise.race([
        import(url),
        new Promise((_, rej) => setTimeout(() => rej(new Error('timeout')), 1600))
      ]);
      if (mod && mod.WebGLRenderer) return mod;
    } catch (_) {}
  }
  for (const url of UMD_CANDIDATES) {
    try {
      const t = await loadScript(url, 1700);
      if (t && t.WebGLRenderer) return t;
    } catch (_) {}
  }
  return null;
}
