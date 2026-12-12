/**
 * Liquid Glass DOM template builder and Canvas sparkline renderer for ZDesk Developer Mode.
 * Renders cleanly inside `#paneDev` using existing CSS variables (`pure-frost` & `prism-pulse`).
 */

import { DEV_LOGCAT_LEVELS, DEV_PORT_PRESETS, DEV_SHELL_PRESETS } from './dev_mode_parsers.js';
import { t } from './i18n.js';

function el(tag, attrs = {}, children = []) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (v === undefined || v === null || v === false) continue;
    if (k === 'className') node.className = v;
    else if (k === 'text') node.textContent = v;
    else if (k === 'dataset' && typeof v === 'object') {
      for (const [dk, dv] of Object.entries(v)) node.dataset[dk] = String(dv);
    } else if (k === 'checked' || k === 'disabled' || k === 'hidden') {
      node[k] = Boolean(v);
    } else {
      node.setAttribute(k, String(v));
    }
  }
  for (const child of children) {
    if (child !== null && child !== undefined) {
      node.append(typeof child === 'string' ? document.createTextNode(child) : child);
    }
  }
  return node;
}

function makeToggleCard(inputId, labelKey, descKey) {
  return el('label', { className: 'dev-toggle-card' }, [
    el('div', { className: 'dev-toggle-copy' }, [
      el('strong', { 'data-i18n': labelKey, text: t(labelKey) }),
      el('span', { className: 'hint-text', 'data-i18n': descKey, text: t(descKey) }),
    ]),
    el('input', { id: inputId, type: 'checkbox', className: 'dev-toggle-input' }),
  ]);
}

function makeKpiCard(valueId, labelKey, defaultVal = '--') {
  return el('div', { className: 'dev-kpi-card' }, [
    el('span', { className: 'dev-kpi-label', 'data-i18n': labelKey, text: t(labelKey) }),
    el('strong', { id: valueId, className: 'dev-kpi-value mono', text: defaultVal }),
  ]);
}

function makeSparkCard(canvasId, titleKey, metaId) {
  return el('div', { className: 'dev-spark-card' }, [
    el('div', { className: 'dev-spark-head' }, [
      el('span', { 'data-i18n': titleKey, text: t(titleKey) }),
      el('span', { id: metaId, className: 'mono small-muted', text: '--' }),
    ]),
    el('canvas', { id: canvasId, className: 'dev-spark-canvas', width: 320, height: 74 }),
  ]);
}

/**
 * Builds the complete Developer Mode workspace DOM inside the target container (`#paneDev`).
 */
export function renderDevWorkspaceShell(container) {
  if (!container) return;
  container.replaceChildren();

  // 1. Header bar: device selector, refresh, reveal IP, ADB status
  const headerBar = el('div', { className: 'info-box dev-header-bar' }, [
    el('div', { className: 'dev-header-left' }, [
      el('label', { className: 'field dev-device-field' }, [
        el('span', { 'data-i18n': 'dev.targetDeviceLabel', text: t('dev.targetDeviceLabel') }),
        el('select', { id: 'devDeviceSelect' }, [
          el('option', { value: '', 'data-i18n': 'dev.noDeviceOption', text: t('dev.noDeviceOption') }),
        ]),
      ]),
      el('div', { className: 'dev-header-actions' }, [
        el('button', { id: 'devRefreshDevicesBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.refreshDevicesBtn', text: t('dev.refreshDevicesBtn') }),
        el('button', { id: 'devRevealIpBtn', type: 'button', className: 'mini-btn', 'aria-pressed': 'false', 'data-i18n': 'dev.revealIpBtn', text: t('dev.revealIpBtn') }),
        el('span', { id: 'devAdbStatusPill', className: 'status-pill mono', 'data-i18n': 'dev.adbIdle', text: t('dev.adbIdle') }),
      ]),
    ]),
    el('div', { id: 'devWebOnlyBanner', className: 'alert-banner info dev-web-banner', hidden: true }, [
      el('div', { className: 'banner-body' }, [
        el('strong', { 'data-i18n': 'dev.webOnlyTitle', text: t('dev.webOnlyTitle') }),
        el('p', { 'data-i18n': 'dev.webOnlyDesc', text: t('dev.webOnlyDesc') }),
      ]),
    ]),
  ]);

  // 2. Sub-tab navigation bar (5 tabs matching macOS)
  const subtabBar = el('div', { className: 'segmented-bar dev-subtabs', role: 'tablist' }, [
    el('button', { id: 'devSubLogcatBtn', type: 'button', className: 'seg-btn active', role: 'tab', 'aria-selected': 'true', dataset: { devSubtab: 'logcat' }, 'data-i18n': 'dev.subLogcat', text: t('dev.subLogcat') }),
    el('button', { id: 'devSubShellBtn', type: 'button', className: 'seg-btn', role: 'tab', 'aria-selected': 'false', dataset: { devSubtab: 'shell' }, 'data-i18n': 'dev.subShell', text: t('dev.subShell') }),
    el('button', { id: 'devSubAppsBtn', type: 'button', className: 'seg-btn', role: 'tab', 'aria-selected': 'false', dataset: { devSubtab: 'apps' }, 'data-i18n': 'dev.subApps', text: t('dev.subApps') }),
    el('button', { id: 'devSubUiBtn', type: 'button', className: 'seg-btn', role: 'tab', 'aria-selected': 'false', dataset: { devSubtab: 'uidebug' }, 'data-i18n': 'dev.subUiDebug', text: t('dev.subUiDebug') }),
    el('button', { id: 'devSubTelemetryBtn', type: 'button', className: 'seg-btn', role: 'tab', 'aria-selected': 'false', dataset: { devSubtab: 'telemetry' }, 'data-i18n': 'dev.subTelemetry', text: t('dev.subTelemetry') }),
  ]);

  // Sub-pane 1: Logcat
  const logcatPane = el('section', { id: 'devSubLogcatPane', className: 'info-box dev-subpane' }, [
    el('div', { className: 'dev-toolbar-row' }, [
      el('button', { id: 'devLogcatToggleBtn', type: 'button', className: 'primary-btn compact', 'data-i18n': 'dev.logcatStartBtn', text: t('dev.logcatStartBtn') }),
      el('button', { id: 'devLogcatPauseBtn', type: 'button', className: 'mini-btn', disabled: true, 'data-i18n': 'dev.logcatPauseBtn', text: t('dev.logcatPauseBtn') }),
      el('select', { id: 'devLogcatLevelSelect', className: 'dev-compact-select', 'data-i18n-aria': 'dev.logcatLevelAria', 'aria-label': t('dev.logcatLevelAria') },
        DEV_LOGCAT_LEVELS.slice(0, 5).map((lvl) => el('option', { value: lvl, text: `${lvl} · ${t(`dev.level${lvl}`)}` }))
      ),
      el('input', {
        id: 'devLogcatSearchInput',
        type: 'search',
        className: 'dev-search-input',
        autocomplete: 'off',
        'data-i18n-placeholder': 'dev.logcatSearchPlaceholder',
        placeholder: t('dev.logcatSearchPlaceholder'),
      }),
      el('span', { id: 'devLogcatCountPill', className: 'status-pill mono', text: '0' }),
      el('button', { id: 'devLogcatClearBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.logcatClearBtn', text: t('dev.logcatClearBtn') }),
      el('button', { id: 'devLogcatExportBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.logcatExportBtn', text: t('dev.logcatExportBtn') }),
    ]),
    el('div', { id: 'devLogcatOutput', className: 'dev-log-console mono', role: 'log', 'aria-live': 'off' }, [
      el('div', { className: 'hint-text', 'data-i18n': 'dev.logcatEmpty', text: t('dev.logcatEmpty') }),
    ]),
  ]);

  // Sub-pane 2: Shell & Ports
  const shellPresetsRow = el(
    'div',
    { className: 'dev-chip-row' },
    DEV_SHELL_PRESETS.map((preset) =>
      el('button', {
        type: 'button',
        className: preset.destructive ? 'chip-btn compact-chip danger-chip' : 'chip-btn compact-chip',
        dataset: { devShellPreset: preset.command, devDestructive: preset.destructive ? '1' : '0' },
        'data-i18n': preset.labelKey,
        text: t(preset.labelKey),
      })
    )
  );

  const portPresetsRow = el(
    'div',
    { className: 'dev-chip-row' },
    DEV_PORT_PRESETS.map((preset) =>
      el('button', {
        type: 'button',
        className: 'chip-btn compact-chip',
        dataset: {
          devPortDirection: preset.direction,
          devPortSource: preset.source,
          devPortTarget: preset.target,
        },
        text: `${preset.label} :${preset.port} (${preset.direction})`,
      })
    )
  );

  const shellPane = el('section', { id: 'devSubShellPane', className: 'dev-split-grid dev-subpane', hidden: true }, [
    el('div', { className: 'info-box dev-card' }, [
      el('div', { className: 'info-box-head' }, [
        el('strong', { 'data-i18n': 'dev.shellTitle', text: t('dev.shellTitle') }),
        el('span', { id: 'devShellMeta', className: 'small-muted mono', text: '' }),
      ]),
      shellPresetsRow,
      el('div', { className: 'dev-input-row' }, [
        el('input', {
          id: 'devShellInput',
          type: 'text',
          className: 'mono',
          autocomplete: 'off',
          'data-i18n-placeholder': 'dev.shellPlaceholder',
          placeholder: t('dev.shellPlaceholder'),
        }),
        el('button', { id: 'devShellRunBtn', type: 'button', className: 'primary-btn compact', 'data-i18n': 'dev.shellRunBtn', text: t('dev.shellRunBtn') }),
        el('button', { id: 'devShellClearBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.shellClearBtn', text: t('dev.shellClearBtn') }),
      ]),
      el('pre', { id: 'devShellOutput', className: 'dev-shell-output mono', text: t('dev.shellOutputHint') }),
    ]),
    el('div', { className: 'info-box dev-card' }, [
      el('div', { className: 'info-box-head' }, [
        el('strong', { 'data-i18n': 'dev.portsTitle', text: t('dev.portsTitle') }),
        el('button', { id: 'devPortRefreshBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.portsRefreshBtn', text: t('dev.portsRefreshBtn') }),
      ]),
      el('p', { className: 'hint-text', 'data-i18n': 'dev.portsPresetHint', text: t('dev.portsPresetHint') }),
      portPresetsRow,
      el('div', { className: 'dev-port-form' }, [
        el('select', { id: 'devPortDirectionSelect', className: 'dev-compact-select' }, [
          el('option', { value: 'reverse', text: 'reverse (Phone -> PC)' }),
          el('option', { value: 'forward', text: 'forward (PC -> Phone)' }),
        ]),
        el('input', { id: 'devPortSourceInput', type: 'text', className: 'mono', value: 'tcp:8081', placeholder: 'tcp:8081' }),
        el('input', { id: 'devPortTargetInput', type: 'text', className: 'mono', value: 'tcp:8081', placeholder: 'tcp:8081' }),
        el('button', { id: 'devPortAddBtn', type: 'button', className: 'primary-btn compact', 'data-i18n': 'dev.portsAddBtn', text: t('dev.portsAddBtn') }),
      ]),
      el('div', { id: 'devPortList', className: 'dev-list' }, [
        el('span', { className: 'hint-text', 'data-i18n': 'dev.portsEmpty', text: t('dev.portsEmpty') }),
      ]),
    ]),
  ]);

  // Sub-pane 3: Apps & Deep Links
  const appsPane = el('section', { id: 'devSubAppsPane', className: 'dev-stack dev-subpane', hidden: true }, [
    el('div', { className: 'dev-split-grid' }, [
      el('div', { className: 'info-box dev-card' }, [
        el('div', { className: 'info-box-head' }, [
          el('strong', { 'data-i18n': 'dev.deeplinkTitle', text: t('dev.deeplinkTitle') }),
        ]),
        el('div', { className: 'dev-input-row' }, [
          el('input', {
            id: 'devDeeplinkInput',
            type: 'text',
            className: 'mono',
            autocomplete: 'off',
            'data-i18n-placeholder': 'dev.deeplinkPlaceholder',
            placeholder: t('dev.deeplinkPlaceholder'),
          }),
          el('button', { id: 'devDeeplinkOpenBtn', type: 'button', className: 'primary-btn compact', 'data-i18n': 'dev.deeplinkOpenBtn', text: t('dev.deeplinkOpenBtn') }),
        ]),
        el('div', { id: 'devDeeplinkResult', className: 'small-muted mono' }),
      ]),
      el('div', { className: 'info-box dev-card' }, [
        el('div', { className: 'info-box-head' }, [
          el('strong', { 'data-i18n': 'dev.foregroundTitle', text: t('dev.foregroundTitle') }),
          el('button', { id: 'devForegroundRefreshBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.foregroundRefreshBtn', text: t('dev.foregroundRefreshBtn') }),
        ]),
        el('div', { id: 'devForegroundBadge', className: 'dev-foreground-badge mono', text: t('dev.foregroundUnknown') }),
      ]),
    ]),
    el('div', { className: 'info-box dev-card' }, [
      el('div', { className: 'info-box-head' }, [
        el('strong', { 'data-i18n': 'dev.packagesTitle', text: t('dev.packagesTitle') }),
        el('div', { className: 'dev-header-actions' }, [
          el('button', { id: 'devInstallApkBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.installApkBtn', text: t('dev.installApkBtn') }),
          el('button', { id: 'devPkgRefreshBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.packagesRefreshBtn', text: t('dev.packagesRefreshBtn') }),
        ]),
      ]),
      el('div', { className: 'dev-toolbar-row' }, [
        el('input', {
          id: 'devPkgSearchInput',
          type: 'search',
          className: 'dev-search-input',
          autocomplete: 'off',
          'data-i18n-placeholder': 'dev.packagesSearchPlaceholder',
          placeholder: t('dev.packagesSearchPlaceholder'),
        }),
        el('label', { className: 'switch-row compact-switch' }, [
          el('input', { id: 'devPkgThirdPartyCheck', type: 'checkbox', checked: true }),
          el('span', { 'data-i18n': 'dev.packagesThirdPartyLabel', text: t('dev.packagesThirdPartyLabel') }),
        ]),
      ]),
      el('div', { id: 'devPkgList', className: 'dev-list dev-pkg-list' }, [
        el('span', { className: 'hint-text', 'data-i18n': 'dev.packagesEmpty', text: t('dev.packagesEmpty') }),
      ]),
    ]),
  ]);

  // Sub-pane 4: UI Debug
  const uiDebugPane = el('section', { id: 'devSubUiPane', className: 'dev-stack dev-subpane', hidden: true }, [
    el('div', { className: 'info-box dev-card' }, [
      el('div', { className: 'info-box-head' }, [
        el('strong', { 'data-i18n': 'dev.uiTogglesTitle', text: t('dev.uiTogglesTitle') }),
        el('button', { id: 'devUiRefreshBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.uiRefreshBtn', text: t('dev.uiRefreshBtn') }),
      ]),
      el('div', { className: 'dev-toggle-grid' }, [
        makeToggleCard('devUiLayoutBoundsCheck', 'dev.uiLayoutBounds', 'dev.uiLayoutBoundsDesc'),
        makeToggleCard('devUiShowTapsCheck', 'dev.uiShowTaps', 'dev.uiShowTapsDesc'),
        makeToggleCard('devUiPointerLocationCheck', 'dev.uiPointerLocation', 'dev.uiPointerLocationDesc'),
        makeToggleCard('devUiDarkModeCheck', 'dev.uiDarkMode', 'dev.uiDarkModeDesc'),
        makeToggleCard('devUiStayAwakeCheck', 'dev.uiStayAwake', 'dev.uiStayAwakeDesc'),
        makeToggleCard('devUiDemoModeCheck', 'dev.uiDemoMode', 'dev.uiDemoModeDesc'),
      ]),
      el('div', { className: 'dev-anim-row' }, [
        el('span', { 'data-i18n': 'dev.uiAnimScaleLabel', text: t('dev.uiAnimScaleLabel') }),
        el('div', { className: 'dev-chip-row', id: 'devAnimScaleGroup' }, [
          el('button', { type: 'button', className: 'chip-btn compact-chip', dataset: { devAnimScale: '0' }, text: '0x' }),
          el('button', { type: 'button', className: 'chip-btn compact-chip', dataset: { devAnimScale: '0.5' }, text: '0.5x' }),
          el('button', { type: 'button', className: 'chip-btn compact-chip active', dataset: { devAnimScale: '1' }, text: '1x' }),
        ]),
      ]),
    ]),
    el('div', { className: 'info-box dev-card' }, [
      el('div', { className: 'info-box-head' }, [
        el('strong', { 'data-i18n': 'dev.uiDisplayTitle', text: t('dev.uiDisplayTitle') }),
        el('button', { id: 'devUiDisplayResetBtn', type: 'button', className: 'mini-btn danger-outline', 'data-i18n': 'dev.uiDisplayResetBtn', text: t('dev.uiDisplayResetBtn') }),
      ]),
      el('div', { id: 'devUiDisplayStatus', className: 'small-muted mono', text: t('dev.uiDisplayUnknown') }),
      el('div', { className: 'dev-chip-row' },
        ['1080x2400', '1080x1920', '720x1600', '1440x3200'].map((sz) =>
          el('button', { type: 'button', className: 'chip-btn compact-chip', dataset: { devSizePreset: sz }, text: sz })
        )
      ),
      el('div', { className: 'dev-display-override-grid' }, [
        el('div', { className: 'dev-input-row' }, [
          el('input', { id: 'devUiSizeInput', type: 'text', className: 'mono', placeholder: '1080x2400', autocomplete: 'off' }),
          el('button', { id: 'devUiSizeApplyBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.uiApplySizeBtn', text: t('dev.uiApplySizeBtn') }),
        ]),
        el('div', { className: 'dev-input-row' }, [
          el('input', { id: 'devUiDpiInput', type: 'number', min: 120, max: 720, step: 20, className: 'mono', placeholder: '400' }),
          el('button', { id: 'devUiDpiApplyBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.uiApplyDpiBtn', text: t('dev.uiApplyDpiBtn') }),
        ]),
      ]),
    ]),
  ]);

  // Sub-pane 5: Telemetry
  const telemetryPane = el('section', { id: 'devSubTelemetryPane', className: 'dev-stack dev-subpane', hidden: true }, [
    el('div', { className: 'info-box dev-card' }, [
      el('div', { className: 'info-box-head' }, [
        el('strong', { 'data-i18n': 'dev.telemetryTitle', text: t('dev.telemetryTitle') }),
        el('div', { className: 'dev-header-actions' }, [
          el('button', { id: 'devTelExportBtn', type: 'button', className: 'primary-btn compact', 'data-i18n': 'dev.telemetryExportBtn', text: t('dev.telemetryExportBtn') }),
          el('button', { id: 'devTelResetBtn', type: 'button', className: 'mini-btn', 'data-i18n': 'dev.telemetryResetBtn', text: t('dev.telemetryResetBtn') }),
        ]),
      ]),
      el('div', { className: 'dev-kpi-grid' }, [
        makeKpiCard('devTelFps', 'dev.metricFps', '0 fps'),
        makeKpiCard('devTelBitrate', 'dev.metricBitrate', '0.0 Mbps'),
        makeKpiCard('devTelRtt', 'dev.metricRtt', '0 ms'),
        makeKpiCard('devTelDropped', 'dev.metricDropped', '0'),
        makeKpiCard('devTelAudioBuf', 'dev.metricAudioBuf', '0 ms'),
        makeKpiCard('devTelStreamInfo', 'dev.metricStream', '--'),
      ]),
      el('div', { className: 'dev-spark-grid' }, [
        makeSparkCard('devSparkFps', 'dev.metricFps', 'devSparkFpsMeta'),
        makeSparkCard('devSparkBitrate', 'dev.metricBitrate', 'devSparkBitrateMeta'),
        makeSparkCard('devSparkRtt', 'dev.metricRtt', 'devSparkRttMeta'),
        makeSparkCard('devSparkAudio', 'dev.metricAudioBuf', 'devSparkAudioMeta'),
      ]),
    ]),
  ]);

  container.append(headerBar, subtabBar, logcatPane, shellPane, appsPane, uiDebugPane, telemetryPane);
}

/**
 * Draws a crisp Liquid Glass area+line sparkline on a <canvas>.
 */
export function drawTelemetrySparkline(canvas, values, { color = '#456bb4', maxFloor = 10 } = {}) {
  if (!canvas || typeof canvas.getContext !== 'function') return;
  const ctx = canvas.getContext('2d');
  if (!ctx) return;

  const w = canvas.width || 320;
  const h = canvas.height || 74;
  ctx.clearRect(0, 0, w, h);

  // Subtle horizontal guide lines
  ctx.strokeStyle = 'rgba(145, 172, 237, 0.16)';
  ctx.lineWidth = 1;
  ctx.beginPath();
  ctx.moveTo(0, h * 0.25);
  ctx.lineTo(w, h * 0.25);
  ctx.moveTo(0, h * 0.65);
  ctx.lineTo(w, h * 0.65);
  ctx.stroke();

  if (!Array.isArray(values) || values.length === 0) return;
  const maxVal = Math.max(maxFloor, ...values) * 1.1;
  const padY = 6;
  const usableH = h - padY * 2;
  const stepX = values.length > 1 ? w / (values.length - 1) : w;

  ctx.beginPath();
  values.forEach((v, idx) => {
    const x = values.length > 1 ? idx * stepX : w;
    const ratio = Math.max(0, Math.min(1, v / maxVal));
    const y = h - padY - ratio * usableH;
    if (idx === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  });

  ctx.strokeStyle = color;
  ctx.lineWidth = 2;
  ctx.lineJoin = 'round';
  ctx.stroke();

  // Fill gradient beneath line
  ctx.lineTo(values.length > 1 ? (values.length - 1) * stepX : w, h);
  ctx.lineTo(0, h);
  ctx.closePath();
  const grad = ctx.createLinearGradient(0, 0, 0, h);
  grad.addColorStop(0, color + '44');
  grad.addColorStop(1, color + '04');
  ctx.fillStyle = grad;
  ctx.fill();
}
