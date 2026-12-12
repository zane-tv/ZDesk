/* ==========================================================================
   ZDesk 2D Interactive Showcase Controller
   - Illustrative Draggable Multi-Window Layout Demo
   - Real-Device Interactive Gallery + Lightbox
   - Architecture Blueprint Inspector · Multi-Channel Activation Studio
   - Shared Dual-Theme Circular Iris Transition & EN/VI Bilingual Sync
   ========================================================================== */

import {
  SHOTS,
  TABLET_VIEWS,
  PHONE_VIEWS,
  ARCH_DETAILS,
  CODE_SNIPPETS,
  I18N,
} from './app_data.js';

const THEME_KEY = 'opaldesk-showcase-theme-v1';
const LANG_KEY = 'opaldesk-showcase-lang-v1';

function safeGet(k, fb = null) {
  try { const v = window.localStorage.getItem(k); return v !== null ? v : fb; } catch (_) { return fb; }
}
function safeSet(k, v) { try { window.localStorage.setItem(k, v); } catch (_) {} }

function detectInitialLang() {
  const saved = safeGet(LANG_KEY);
  if (saved === 'en' || saved === 'vi') return saved;
  const navLang = (navigator.language || '').toLowerCase();
  return navLang.startsWith('vi') ? 'vi' : 'en';
}

const reducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
const savedTheme = safeGet(THEME_KEY);
const state = {
  theme: (savedTheme === 'pure-frost' || savedTheme === 'prism-pulse')
    ? savedTheme
    : (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches ? 'prism-pulse' : 'pure-frost'),
  lang: detectInitialLang(),
  layout: 'split2',
  filter: 'all',
  archId: 'daemon',
  codeTab: 'wireless',
  lbIndex: 0
};

/* Toast Helper */
const toastEl = document.getElementById('glassToastIsland');
const toastText = document.getElementById('glassToastText');
let toastTimer = 0;
function showToast(msg) {
  if (!toastEl || !toastText) return;
  toastText.textContent = msg;
  toastEl.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.remove('show'), 2200);
}

/* ========================================================================
   1. Interactive Multi-Window Compositor Simulator
   ======================================================================== */
const simCanvas = document.getElementById('simCanvas');
const simFocusedApp = document.getElementById('simFocusedApp');
const simTelemetry = document.getElementById('simTelemetry');
const PROFILES = {
  en: ['Desktop', 'Portrait', 'Tablet 4:3'],
  vi: ['Bàn làm việc', 'Màn hình dọc', 'Máy tính bảng 4:3']
};

const SIM_WINDOWS = [
  { id: 'clock', en: 'World Clock', vi: 'Đồng hồ thế giới', kpi: '14:51:31', subEn: 'London 06:51 · New York 01:51', subVi: 'Hà Nội 14:51 · London 07:51', profileIdx: 0, hibernated: false, z: 2 },
  { id: 'calc', en: 'Calculator', vi: 'Máy tính khoa học', kpi: '120 × 100 = 12,000', subEn: '1:1 Host-DPI Supersampling', subVi: 'Siêu lấy mẫu 1:1 Host DPI · sắc nét', profileIdx: 0, hibernated: false, z: 3 },
  { id: 'browser', en: 'ZDesk GitHub', vi: 'Kho GitHub ZDesk', kpi: 'MIT Open Source', subEn: 'Universal Wayland Compositor', subVi: 'Trình kết xuất đa cửa sổ kiểu Wayland', profileIdx: 0, hibernated: false, z: 1 },
  { id: 'phone', en: 'Phone Float App', vi: 'Cửa sổ nổi điện thoại', kpi: '23116PN5BC', subEn: 'Wi-Fi TLS 1.3 · 560dpi Portrait', subVi: 'Wi-Fi TLS 1.3 · Màn hình dọc 560dpi', profileIdx: 1, hibernated: true, z: 4 }
];

let topZ = 5;
const winEls = new Map();

function getWinLabel(win) {
  return state.lang === 'vi' ? win.vi : win.en;
}
function getWinSub(win) {
  return state.lang === 'vi' ? win.subVi : win.subEn;
}
function getProfileLabel(idx) {
  const list = PROFILES[state.lang] || PROFILES.en;
  return list[idx] || list[0];
}

function computeLayoutFrames(mode) {
  const pad = 16;
  const w = simCanvas.clientWidth || 1000;
  const h = simCanvas.clientHeight || 440;
  const usableW = w - pad * 2;
  const usableH = h - pad * 2;
  const g = 12;

  if (mode === 'split2') {
    const half = (usableW - g) / 2;
    return {
      clock: { x: pad, y: pad, w: half, h: usableH, show: true },
      calc: { x: pad + half + g, y: pad, w: half, h: usableH, show: true },
      browser: { x: pad + 40, y: pad + 40, w: half * 0.85, h: usableH * 0.8, show: false },
      phone: { x: w - 260, y: pad + 18, w: 230, h: usableH - 36, show: false }
    };
  }
  if (mode === 'master21') {
    const left = (usableW - g) * 0.64;
    const right = usableW - g - left;
    const rh = (usableH - g) / 2;
    return {
      browser: { x: pad, y: pad, w: left, h: usableH, show: true },
      clock: { x: pad + left + g, y: pad, w: right, h: rh, show: true },
      calc: { x: pad + left + g, y: pad + rh + g, w: right, h: rh, show: true },
      phone: { x: w - 250, y: pad + 20, w: 220, h: usableH - 40, show: false }
    };
  }
  if (mode === 'cols3') {
    const col = (usableW - g * 2) / 3;
    return {
      clock: { x: pad, y: pad, w: col, h: usableH, show: true },
      calc: { x: pad + col + g, y: pad, w: col, h: usableH, show: true },
      browser: { x: pad + (col + g) * 2, y: pad, w: col, h: usableH, show: true },
      phone: { x: pad + 20, y: pad + 20, w: 220, h: usableH - 40, show: false }
    };
  }
  if (mode === 'grid4') {
    const cw = (usableW - g) / 2;
    const ch = (usableH - g) / 2;
    return {
      clock: { x: pad, y: pad, w: cw, h: ch, show: true },
      calc: { x: pad + cw + g, y: pad, w: cw, h: ch, show: true },
      browser: { x: pad, y: pad + ch + g, w: cw, h: ch, show: true },
      phone: { x: pad + cw + g, y: pad + ch + g, w: cw, h: ch, show: true }
    };
  }
  // cascade
  return {
    browser: { x: pad + 12, y: pad + 10, w: Math.min(480, usableW * 0.56), h: usableH * 0.78, show: true },
    clock: { x: pad + 130, y: pad + 42, w: Math.min(430, usableW * 0.48), h: usableH * 0.76, show: true },
    calc: { x: pad + 270, y: pad + 72, w: Math.min(400, usableW * 0.44), h: usableH * 0.74, show: true },
    phone: { x: Math.max(pad + 30, usableW - 230), y: pad + 24, w: 224, h: usableH * 0.84, show: true }
  };
}

function updateSimTelemetry() {
  if (simTelemetry) {
    simTelemetry.textContent = state.lang === 'vi'
      ? 'Mô phỏng tương tác · chưa nối thiết bị Android'
      : 'Illustrative preview · no Android device connection';
  }
}

function renderSimWindows() {
  if (!simCanvas) return;
  simCanvas.innerHTML = '';
  winEls.clear();

  document.querySelectorAll('[data-dock-win]').forEach((btn) => {
    const id = btn.getAttribute('data-dock-win');
    const win = SIM_WINDOWS.find((w) => w.id === id);
    if (win) btn.title = getWinLabel(win);
  });

  SIM_WINDOWS.forEach((win) => {
    const el = document.createElement('div');
    el.className = `sim-win${win.hibernated ? ' hibernated' : ''}`;
    el.style.zIndex = String(win.z);
    el.innerHTML = `
      <div class="sim-win-bar">
        <span class="win-lights"><span></span><span></span><span></span></span>
        <span class="sim-win-title">${getWinLabel(win)}</span>
        <button type="button" class="win-profile-btn mono">${getProfileLabel(win.profileIdx)}</button>
      </div>
      <div class="sim-win-body">
        <div>
          <div class="sim-win-kpi mono">${win.kpi}</div>
          <div class="sim-win-sub">${getWinSub(win)}</div>
        </div>
        <span class="sim-win-badge mono">VirtualDisplay · FULLSCREEN (1)</span>
        ${win.hibernated ? `
          <div class="sim-hib-overlay">
            <span class="sim-hib-pill mono">${state.lang === 'vi' ? 'Ảnh chụp nền' : 'Snapshot preview'}</span>
            <span class="sim-win-sub">${state.lang === 'vi' ? 'Nhấn để đánh thức cửa sổ' : 'Click to wake window'}</span>
          </div>` : ''}
      </div>
    `;

    // Profile toggle button
    const profBtn = el.querySelector('.win-profile-btn');
    profBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      win.profileIdx = (win.profileIdx + 1) % PROFILES.en.length;
      profBtn.textContent = getProfileLabel(win.profileIdx);
      if (window.OpalSound) window.OpalSound.playClick('pill');
      showToast(`${getWinLabel(win)} → ${getProfileLabel(win.profileIdx)}`);
    });

    // Wake hibernated window on click
    const overlay = el.querySelector('.sim-hib-overlay');
    if (overlay) {
      overlay.addEventListener('click', () => {
        win.hibernated = false;
        win.z = ++topZ;
        if (window.OpalSound) window.OpalSound.playPulse(2, 0);
        showToast(getWinLabel(win) + (state.lang === 'vi' ? ' đã được đánh thức' : ' preview is active'));
        renderSimWindows();
        applySimLayout(state.layout);
      });
    }

    // Focus & GPU-matrix drag on titlebar
    el.addEventListener('pointerdown', () => {
      win.z = ++topZ;
      el.style.zIndex = String(win.z);
      if (simFocusedApp) simFocusedApp.textContent = getWinLabel(win);
    });

    const bar = el.querySelector('.sim-win-bar');
    bar.addEventListener('pointerdown', (e) => {
      if (e.target.closest('button')) return;
      e.preventDefault();
      el.classList.add('dragging');
      const startX = e.clientX;
      const startY = e.clientY;
      const origL = parseFloat(el.style.left) || 0;
      const origT = parseFloat(el.style.top) || 0;
      const onMove = (ev) => {
        const maxL = Math.max(0, simCanvas.clientWidth - el.offsetWidth);
        const maxT = Math.max(0, simCanvas.clientHeight - el.offsetHeight);
        const nl = Math.max(0, Math.min(maxL, origL + (ev.clientX - startX)));
        const nt = Math.max(0, Math.min(maxT, origT + (ev.clientY - startY)));
        el.style.left = `${nl}px`;
        el.style.top = `${nt}px`;
      };
      const onUp = () => {
        el.classList.remove('dragging');
        window.removeEventListener('pointermove', onMove);
        window.removeEventListener('pointerup', onUp);
      };
      window.addEventListener('pointermove', onMove);
      window.addEventListener('pointerup', onUp);
    });

    simCanvas.appendChild(el);
    winEls.set(win.id, el);
  });
}

function applySimLayout(mode) {
  state.layout = mode;
  const frames = computeLayoutFrames(mode);
  SIM_WINDOWS.forEach((win) => {
    const el = winEls.get(win.id);
    const f = frames[win.id];
    if (!el || !f) return;
    el.style.display = f.show ? 'flex' : 'none';
    el.style.left = `${f.x}px`;
    el.style.top = `${f.y}px`;
    el.style.width = `${f.w}px`;
    el.style.height = `${f.h}px`;
  });
  document.querySelectorAll('.preset-chip[data-layout]').forEach((btn) => {
    btn.classList.toggle('active', btn.getAttribute('data-layout') === mode);
  });
  updateSimTelemetry();
}

document.querySelectorAll('.preset-chip[data-layout]').forEach((btn) => {
  btn.addEventListener('click', () => {
    const lay = btn.getAttribute('data-layout');
    if (window.OpalSound) window.OpalSound.playClick('pill');
    applySimLayout(lay);
  });
});

const simHibernateBtn = document.getElementById('simHibernateBtn');
if (simHibernateBtn) {
  simHibernateBtn.addEventListener('click', () => {
    const target = SIM_WINDOWS[2]; // browser
    target.hibernated = !target.hibernated;
    if (state.layout === 'split2') state.layout = 'cols3';
    if (window.OpalSound) window.OpalSound.playPulse(2, 0.2);
    renderSimWindows();
    applySimLayout(state.layout);
    showToast(target.hibernated
      ? (state.lang === 'vi' ? 'Đã chuyển sang trạng thái ảnh chụp nền' : 'Preview switched to snapshot state')
      : (state.lang === 'vi' ? 'Đã chuyển sang trạng thái hoạt động' : 'Preview switched to active state'));
  });
}

const simResetBtn = document.getElementById('simResetBtn');
if (simResetBtn) {
  simResetBtn.addEventListener('click', () => {
    SIM_WINDOWS.forEach((w, i) => { w.hibernated = i === 3; });
    renderSimWindows();
    applySimLayout(state.layout);
    if (window.OpalSound) window.OpalSound.playClick('pill');
  });
}

document.querySelectorAll('[data-dock-win]').forEach((btn) => {
  btn.addEventListener('click', () => {
    const id = btn.getAttribute('data-dock-win');
    const win = SIM_WINDOWS.find((w) => w.id === id);
    const el = winEls.get(id);
    if (!win || !el) return;
    if (el.style.display === 'none') applySimLayout('cascade');
    if (win.hibernated) {
      win.hibernated = false;
      renderSimWindows();
      applySimLayout(state.layout);
    }
    const nextEl = winEls.get(id);
    if (nextEl) {
      win.z = ++topZ;
      nextEl.style.zIndex = String(win.z);
    }
    if (window.OpalSound) window.OpalSound.playClick('pill');
  });
});

window.addEventListener('resize', () => applySimLayout(state.layout));

/* ========================================================================
   2. Featured Hardware Frames & Real-Device Gallery + Lightbox
   ======================================================================== */
const featuredTabletImg = document.getElementById('featuredTabletImg');
const featuredTabletCaption = document.getElementById('featuredTabletCaption');
const featuredPhoneImg = document.getElementById('featuredPhoneImg');
const featuredPhoneCaption = document.getElementById('featuredPhoneCaption');
let curTabletView = 'light';
let curPhoneView = 'trackpad';

function setTabletView(key) {
  curTabletView = key;
  const v = TABLET_VIEWS[key] || TABLET_VIEWS.light;
  if (featuredTabletImg) featuredTabletImg.src = v.src;
  if (featuredTabletCaption) featuredTabletCaption.textContent = state.lang === 'vi' ? v.vi : v.en;
  document.querySelectorAll('[data-hw-tablet]').forEach((b) => b.classList.toggle('active', b.getAttribute('data-hw-tablet') === key));
}
function setPhoneView(key) {
  curPhoneView = key;
  const v = PHONE_VIEWS[key] || PHONE_VIEWS.trackpad;
  if (featuredPhoneImg) featuredPhoneImg.src = v.src;
  if (featuredPhoneCaption) featuredPhoneCaption.textContent = state.lang === 'vi' ? v.vi : v.en;
  document.querySelectorAll('[data-hw-phone]').forEach((b) => b.classList.toggle('active', b.getAttribute('data-hw-phone') === key));
}
document.querySelectorAll('[data-hw-tablet]').forEach((b) => b.addEventListener('click', () => {
  if (window.OpalSound) window.OpalSound.playClick('pill');
  setTabletView(b.getAttribute('data-hw-tablet'));
}));
document.querySelectorAll('[data-hw-phone]').forEach((b) => b.addEventListener('click', () => {
  if (window.OpalSound) window.OpalSound.playClick('pill');
  setPhoneView(b.getAttribute('data-hw-phone'));
}));

document.getElementById('featuredTabletWrap')?.addEventListener('click', () => openLightbox(TABLET_VIEWS[curTabletView].shotIdx));
document.getElementById('featuredPhoneWrap')?.addEventListener('click', () => openLightbox(PHONE_VIEWS[curPhoneView].shotIdx));

const shotGrid = document.getElementById('shotGrid');
function renderShotGrid() {
  if (!shotGrid) return;
  shotGrid.innerHTML = '';
  SHOTS.forEach((shot, idx) => {
    if (state.filter !== 'all' && shot.cat !== state.filter) return;
    const title = state.lang === 'vi' ? shot.viTitle : shot.enTitle;
    const desc = state.lang === 'vi' ? shot.viDesc : shot.enDesc;
    const card = document.createElement('article');
    card.className = 'shot-card';
    card.innerHTML = `
      <div class="shot-thumb${shot.portrait ? ' portrait-thumb' : ''}">
        <img src="${shot.src}" alt="${title}" loading="lazy" />
      </div>
      <div class="shot-meta">
        <span class="shot-device-inline mono">${shot.device}</span>
        <h4>${title}</h4>
        <p>${desc}</p>
      </div>
    `;
    card.addEventListener('click', () => openLightbox(idx));
    shotGrid.appendChild(card);
  });
}

document.querySelectorAll('.filter-pill').forEach((btn) => {
  btn.addEventListener('click', () => {
    state.filter = btn.getAttribute('data-filter') || 'all';
    document.querySelectorAll('.filter-pill').forEach((b) => b.classList.toggle('active', b === btn));
    if (window.OpalSound) window.OpalSound.playClick('pill');
    renderShotGrid();
  });
});

/* Lightbox */
const lightbox = document.getElementById('lightbox');
const lbImg = document.getElementById('lbImg');
const lbTitle = document.getElementById('lbTitle');
const lbDevice = document.getElementById('lbDevice');
const lbCaption = document.getElementById('lbCaption');

function updateLightbox() {
  const s = SHOTS[state.lbIndex] || SHOTS[0];
  const title = state.lang === 'vi' ? s.viTitle : s.enTitle;
  const desc = state.lang === 'vi' ? s.viDesc : s.enDesc;
  lbImg.src = s.src;
  lbImg.alt = title;
  lbTitle.textContent = title;
  lbDevice.textContent = s.device;
  lbCaption.textContent = desc;
}
function openLightbox(idx) {
  state.lbIndex = (idx + SHOTS.length) % SHOTS.length;
  updateLightbox();
  lightbox.hidden = false;
  document.body.style.overflow = 'hidden';
  if (window.OpalSound) window.OpalSound.playClick('pill');
}
function closeLightbox() {
  lightbox.hidden = true;
  document.body.style.overflow = '';
}
document.getElementById('lbClose')?.addEventListener('click', closeLightbox);
document.getElementById('lbPrev')?.addEventListener('click', () => { state.lbIndex = (state.lbIndex - 1 + SHOTS.length) % SHOTS.length; updateLightbox(); });
document.getElementById('lbNext')?.addEventListener('click', () => { state.lbIndex = (state.lbIndex + 1) % SHOTS.length; updateLightbox(); });
lightbox?.addEventListener('click', (e) => { if (e.target === lightbox) closeLightbox(); });
window.addEventListener('keydown', (e) => {
  if (lightbox.hidden) return;
  if (e.key === 'Escape') closeLightbox();
  if (e.key === 'ArrowLeft') { state.lbIndex = (state.lbIndex - 1 + SHOTS.length) % SHOTS.length; updateLightbox(); }
  if (e.key === 'ArrowRight') { state.lbIndex = (state.lbIndex + 1) % SHOTS.length; updateLightbox(); }
});

/* ========================================================================
   3. Architecture Blueprint Inspector & Code Studio
   ======================================================================== */
function renderArchInspector() {
  const info = ARCH_DETAILS[state.archId] || ARCH_DETAILS.daemon;
  document.getElementById('archPath').textContent = info.path;
  document.getElementById('archTitle').textContent = state.lang === 'vi' ? info.viTitle : info.enTitle;
  document.getElementById('archDesc').textContent = state.lang === 'vi' ? info.viDesc : info.enDesc;
  const ul = document.getElementById('archBullets');
  ul.innerHTML = '';
  (state.lang === 'vi' ? info.viBullets : info.enBullets).forEach((item) => {
    const li = document.createElement('li');
    li.textContent = item;
    ul.appendChild(li);
  });
  document.querySelectorAll('.arch-node').forEach((n) => n.classList.toggle('active', n.getAttribute('data-arch') === state.archId));
}
document.querySelectorAll('.arch-node').forEach((n) => {
  n.addEventListener('click', () => {
    state.archId = n.getAttribute('data-arch') || 'daemon';
    if (window.OpalSound) window.OpalSound.playClick('pill');
    renderArchInspector();
  });
});

function renderCodeStudio() {
  const block = document.getElementById('studioCodeBlock');
  const snip = CODE_SNIPPETS[state.codeTab] || CODE_SNIPPETS.wireless;
  if (block) block.textContent = state.lang === 'vi' ? snip.vi : snip.en;
  document.querySelectorAll('.studio-tab').forEach((t) => t.classList.toggle('active', t.getAttribute('data-code') === state.codeTab));
}
document.querySelectorAll('.studio-tab').forEach((t) => {
  t.addEventListener('click', () => {
    state.codeTab = t.getAttribute('data-code') || 'wireless';
    if (window.OpalSound) window.OpalSound.playClick('pill');
    renderCodeStudio();
  });
});
document.getElementById('copyCodeBtn')?.addEventListener('click', () => {
  const text = document.getElementById('studioCodeBlock')?.textContent || '';
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text).then(() => showToast(state.lang === 'vi' ? 'Đã sao chép vào bảng nhớ tạm' : 'Copied to clipboard'));
  } else {
    showToast(state.lang === 'vi' ? 'Sẵn sàng sao chép' : 'Ready to copy');
  }
  if (window.OpalSound) window.OpalSound.playClick('primary');
});

/* ========================================================================
   4. Theme, Bilingual (EN | VI), Nav Glider & Scroll Progress
   ======================================================================== */
const themeBtn = document.getElementById('themeToggleBtn');
const themeLabel = document.getElementById('themeToggleLabel');
const langOpts = Array.from(document.querySelectorAll('[data-set-lang]'));

function applyTheme(next, evt) {
  state.theme = next;
  safeSet(THEME_KEY, next);
  const commit = () => {
    document.documentElement.setAttribute('data-theme', next);
    const dict = I18N[state.lang] || I18N.en;
    if (themeLabel) themeLabel.textContent = next === 'pure-frost' ? dict.theme_light : dict.theme_dark;
  };
  if (!reducedMotion && evt && typeof document.startViewTransition === 'function') {
    const x = evt.clientX || window.innerWidth * 0.8;
    const y = evt.clientY || 32;
    const maxR = Math.hypot(Math.max(x, window.innerWidth - x), Math.max(y, window.innerHeight - y)) + 90;
    document.documentElement.style.setProperty('--vt-x', `${x}px`);
    document.documentElement.style.setProperty('--vt-y', `${y}px`);
    document.documentElement.style.setProperty('--vt-max-r', `${maxR}px`);
    document.startViewTransition(commit);
  } else {
    commit();
  }
}
themeBtn?.addEventListener('click', (e) => {
  if (window.OpalSound) window.OpalSound.playClick('pill');
  applyTheme(state.theme === 'pure-frost' ? 'prism-pulse' : 'pure-frost', e);
});

function applyLang(next) {
  const normalized = next === 'vi' ? 'vi' : 'en';
  state.lang = normalized;
  safeSet(LANG_KEY, normalized);
  document.documentElement.lang = normalized;
  const dict = I18N[normalized] || I18N.en;
  if (dict.page_title) document.title = dict.page_title;
  langOpts.forEach((btn) => {
    const active = btn.getAttribute('data-set-lang') === normalized;
    btn.classList.toggle('active', active);
    btn.setAttribute('aria-pressed', String(active));
  });
  document.querySelectorAll('[data-i18n]').forEach((el) => {
    const k = el.getAttribute('data-i18n');
    if (dict[k] !== undefined) el.innerHTML = dict[k];
  });
  if (themeLabel) themeLabel.textContent = state.theme === 'pure-frost' ? dict.theme_light : dict.theme_dark;
  renderSimWindows();
  applySimLayout(state.layout);
  setTabletView(curTabletView);
  setPhoneView(curPhoneView);
  renderShotGrid();
  renderArchInspector();
  renderCodeStudio();
  requestAnimationFrame(moveNavGlider);
}
langOpts.forEach((btn) => {
  btn.addEventListener('click', () => {
    const next = btn.getAttribute('data-set-lang');
    if (!next || next === state.lang) return;
    if (window.OpalSound) window.OpalSound.playClick('pill');
    applyLang(next);
  });
});

/* Nav Glider & Scroll Spy */
const navLinks = Array.from(document.querySelectorAll('#navLinks a'));
const mobileLinks = Array.from(document.querySelectorAll('.mobile-section-bar a'));
const navGlider = document.getElementById('navGlider');
const scrollBeam = document.getElementById('scrollBeam');
const sections = navLinks.map((a) => document.querySelector(a.getAttribute('href'))).filter(Boolean);

function moveNavGlider() {
  if (!navGlider) return;
  const active = document.querySelector('#navLinks a.active') || navLinks[0];
  if (!active || active.offsetWidth === 0) return;
  navGlider.style.width = `${active.offsetWidth}px`;
  navGlider.style.transform = `translateX(${active.offsetLeft - 3}px)`;
}

function onScroll() {
  const maxS = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
  if (scrollBeam) scrollBeam.style.width = `${Math.min(100, (window.scrollY / maxS) * 100)}%`;

  let activeIdx = 0;
  const probe = window.scrollY + 180;
  sections.forEach((sec, i) => {
    if (sec.offsetTop <= probe) activeIdx = i;
  });
  navLinks.forEach((a, i) => a.classList.toggle('active', i === activeIdx));
  mobileLinks.forEach((a, i) => a.classList.toggle('active', i === activeIdx));
  moveNavGlider();
}
window.addEventListener('scroll', onScroll, { passive: true });
window.addEventListener('resize', moveNavGlider);

/* Boot */
applyLang(state.lang);
onScroll();
