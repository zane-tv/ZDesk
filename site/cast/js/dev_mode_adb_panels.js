/**
 * Native ADB panel operations (Logcat, Shell & Ports, Apps & Deep Links, UI Debug)
 * delegated from `OpalDevModeController`.
 */

import {
  matchesLogcatFilter,
  normalizeLogcatLevel,
  parseLogcatThreadtimeLine,
  requiresDestructiveConfirmation,
} from './dev_mode_parsers.js';
import { t } from './i18n.js';

const $ = (id) => document.getElementById(id);
const MAX_LOGCAT_ENTRIES = 2000;

export async function startDevLogcat(ctrl) {
  const serial = ctrl.requireDesktopAndSerial();
  if (!serial) return;
  const minLevel = normalizeLogcatLevel($('devLogcatLevelSelect')?.value || 'V');
  try {
    if (!ctrl.logcatUnlisten) {
      ctrl.logcatUnlisten = await ctrl.app.desktop.listenDevLogcat((payload) =>
        handleDevLogcatEvent(ctrl, payload)
      );
    }
    const status = await ctrl.app.desktop.devLogcatStart({ serial, minLevel });
    ctrl.logcatGen = Number(status?.generation || 0);
    ctrl.machine.setLogcatRunning(true);
    syncDevLogcatControlsUi(ctrl);
  } catch (err) {
    ctrl.machine.setLogcatRunning(false);
    syncDevLogcatControlsUi(ctrl);
    ctrl.app.showToast(err?.message || t('dev.logcatStartFail'));
  }
}

export async function stopDevLogcat(ctrl, { silent = false } = {}) {
  ctrl.machine.setLogcatRunning(false);
  syncDevLogcatControlsUi(ctrl);
  if (ctrl.logcatUnlisten) {
    try { ctrl.logcatUnlisten(); } catch {}
    ctrl.logcatUnlisten = null;
  }
  if (ctrl.app.desktop?.enabled) {
    await ctrl.app.desktop.devLogcatStop();
  }
  if (!silent) ctrl.app.showToast(t('dev.logcatStoppedToast'));
}

export function handleDevLogcatEvent(ctrl, payload) {
  if (!payload || !ctrl.enabled) return;
  if (payload.generation && ctrl.logcatGen && Number(payload.generation) !== ctrl.logcatGen) {
    return;
  }
  if (payload.kind === 'stopped') {
    ctrl.machine.setLogcatRunning(false);
    syncDevLogcatControlsUi(ctrl);
    return;
  }
  if (payload.kind === 'error') {
    ctrl.app.showToast(payload.message || t('dev.logcatStartFail'));
    ctrl.machine.setLogcatRunning(false);
    syncDevLogcatControlsUi(ctrl);
    return;
  }
  const entry = payload.raw
    ? {
        raw: payload.raw,
        timestamp: payload.timestamp || '',
        pid: payload.pid || '',
        tid: payload.tid || '',
        level: payload.level || 'I',
        tag: payload.tag || '',
        message: payload.message ?? payload.raw,
      }
    : parseLogcatThreadtimeLine(String(payload));
  ctrl.logcatEntries.push(entry);
  if (ctrl.logcatEntries.length > MAX_LOGCAT_ENTRIES) {
    ctrl.logcatEntries.splice(0, ctrl.logcatEntries.length - MAX_LOGCAT_ENTRIES);
  }
  if (!ctrl.machine.state.logcatPaused) {
    renderDevLogcatLines(ctrl);
  }
}

export function syncDevLogcatControlsUi(ctrl) {
  const running = ctrl.machine.state.logcatRunning;
  const paused = ctrl.machine.state.logcatPaused;
  const toggleBtn = $('devLogcatToggleBtn');
  const pauseBtn = $('devLogcatPauseBtn');
  if (toggleBtn) {
    toggleBtn.textContent = running ? t('dev.logcatStopBtn') : t('dev.logcatStartBtn');
    toggleBtn.classList.toggle('danger-btn', running);
  }
  if (pauseBtn) {
    pauseBtn.disabled = !running;
    pauseBtn.textContent = paused ? t('dev.logcatResumeBtn') : t('dev.logcatPauseBtn');
  }
}

export function renderDevLogcatLines(ctrl) {
  const box = $('devLogcatOutput');
  if (!box) return;
  const minLevel = $('devLogcatLevelSelect')?.value || 'V';
  const query = $('devLogcatSearchInput')?.value || '';
  const filtered = ctrl.logcatEntries.filter((e) => matchesLogcatFilter(e, { minLevel, query }));
  if ($('devLogcatCountPill')) $('devLogcatCountPill').textContent = String(filtered.length);

  const frag = document.createDocumentFragment();
  if (!filtered.length) {
    const empty = document.createElement('div');
    empty.className = 'hint-text';
    empty.textContent = t('dev.logcatEmpty');
    frag.append(empty);
  } else {
    for (const entry of filtered.slice(-400)) {
      const row = document.createElement('div');
      row.className = `dev-log-row lvl-${String(entry.level || 'I').toLowerCase()}`;
      const badge = document.createElement('span');
      badge.className = 'dev-log-lvl';
      badge.textContent = entry.level || 'I';
      const txt = document.createElement('span');
      txt.className = 'dev-log-text';
      txt.textContent = entry.timestamp
        ? `${entry.timestamp} ${entry.pid}/${entry.tag}: ${entry.message}`
        : entry.raw;
      row.append(badge, txt);
      frag.append(row);
    }
  }
  box.replaceChildren(frag);
  if (!ctrl.machine.state.logcatPaused) {
    box.scrollTop = box.scrollHeight;
  }
}

export async function clearDevLogcat(ctrl) {
  ctrl.logcatEntries = [];
  renderDevLogcatLines(ctrl);
  const serial = ctrl.getSelectedSerial();
  if (ctrl.app.desktop?.enabled && serial) {
    try {
      await ctrl.app.desktop.devLogcatClear(serial);
      ctrl.app.showToast(t('dev.logcatClearedToast'));
    } catch (err) {
      ctrl.app.showToast(err?.message || t('dev.actionFailedToast'));
    }
  }
}

export function exportDevLogcat(ctrl) {
  const content = ctrl.logcatEntries
    .map((e) => e.raw || `${e.timestamp} ${e.level}/${e.tag}: ${e.message}`)
    .join('\n');
  if (!content) {
    ctrl.app.showToast(t('dev.logcatEmpty'));
    return;
  }
  ctrl.downloadTextFile(`zdesk_logcat_${Date.now()}.log`, content);
  ctrl.app.showToast(t('dev.logcatExportedToast'));
}

export async function runDevShellCommand(ctrl, rawCommand) {
  const serial = ctrl.requireDesktopAndSerial();
  if (!serial) return;
  const cmd = String(rawCommand || '').trim();
  if (!cmd) return;
  if (requiresDestructiveConfirmation(cmd)) {
    const ok = await ctrl.confirmDestructiveAction({
      action: cmd,
      title: t('dev.confirmShellTitle'),
      message: t('dev.confirmShellDesc', { cmd }),
    });
    if (!ok) return;
  }
  const outEl = $('devShellOutput');
  const metaEl = $('devShellMeta');
  if (metaEl) metaEl.textContent = t('dev.runningLabel');
  try {
    const res = await ctrl.app.desktop.devRunAdbShell(serial, cmd);
    const combined = [res.stdout, res.stderr].filter((s) => s && s.trim()).join('\n--- stderr ---\n');
    if (outEl) outEl.textContent = combined || t('dev.shellNoOutput');
    if (metaEl) metaEl.textContent = t('dev.shellMetaFmt', { code: res.exitCode, ms: res.durationMs });
  } catch (err) {
    if (outEl) outEl.textContent = err?.message || String(err);
    if (metaEl) metaEl.textContent = t('dev.actionFailedToast');
  }
}

export async function refreshDevPorts(ctrl) {
  const serial = ctrl.getSelectedSerial();
  const listEl = $('devPortList');
  if (!listEl || !ctrl.app.desktop?.enabled || !serial) return;
  try {
    const rules = await ctrl.app.desktop.devListPorts(serial);
    listEl.replaceChildren();
    if (!rules.length) {
      const empty = document.createElement('span');
      empty.className = 'hint-text';
      empty.textContent = t('dev.portsEmpty');
      listEl.append(empty);
      return;
    }
    for (const rule of rules) {
      const row = document.createElement('div');
      row.className = 'dev-list-row';
      const badge = document.createElement('span');
      badge.className = `status-pill mono ${rule.direction === 'reverse' ? 'ok' : ''}`;
      badge.textContent = rule.direction.toUpperCase();
      const spec = document.createElement('code');
      spec.className = 'mono';
      spec.textContent = `${rule.source} -> ${rule.target}`;
      const rmBtn = document.createElement('button');
      rmBtn.type = 'button';
      rmBtn.className = 'mini-btn danger-outline';
      rmBtn.textContent = t('dev.portsRemoveBtn');
      rmBtn.addEventListener('click', () => void removeDevPortRule(ctrl, rule));
      row.append(badge, spec, rmBtn);
      listEl.append(row);
    }
  } catch (err) {
    ctrl.app.showToast(err?.message || t('dev.actionFailedToast'));
  }
}

export async function addDevPortRule(ctrl, { direction, remoteOrLocal, target }) {
  const serial = ctrl.requireDesktopAndSerial();
  if (!serial) return;
  try {
    await ctrl.app.desktop.devAddPort({ serial, direction, remoteOrLocal, target });
    ctrl.app.showToast(t('dev.portsAddedToast', { dir: direction, src: remoteOrLocal, dst: target }));
    await refreshDevPorts(ctrl);
  } catch (err) {
    ctrl.app.showToast(err?.message || t('dev.actionFailedToast'));
  }
}

export async function removeDevPortRule(ctrl, rule) {
  const serial = ctrl.requireDesktopAndSerial();
  if (!serial) return;
  try {
    await ctrl.app.desktop.devRemovePort({ serial, direction: rule.direction, spec: rule.source });
    ctrl.app.showToast(t('dev.portsRemovedToast', { spec: rule.source }));
    await refreshDevPorts(ctrl);
  } catch (err) {
    ctrl.app.showToast(err?.message || t('dev.actionFailedToast'));
  }
}

export async function openDevDeeplink(ctrl) {
  const serial = ctrl.requireDesktopAndSerial();
  if (!serial) return;
  const uri = ($('devDeeplinkInput')?.value || '').trim();
  if (!uri) return;
  try {
    const res = await ctrl.app.desktop.devOpenDeeplink(serial, uri);
    if ($('devDeeplinkResult')) {
      $('devDeeplinkResult').textContent = (res.stdout || res.stderr || t('dev.deeplinkOpenedToast')).trim();
    }
    ctrl.app.showToast(t('dev.deeplinkOpenedToast'));
  } catch (err) {
    ctrl.app.showToast(err?.message || t('dev.actionFailedToast'));
  }
}

export async function refreshDevForegroundActivity(ctrl) {
  const serial = ctrl.getSelectedSerial();
  if (!ctrl.app.desktop?.enabled || !serial) return;
  try {
    const fg = await ctrl.app.desktop.devForegroundActivity(serial);
    if ($('devForegroundBadge')) {
      $('devForegroundBadge').textContent = fg?.component || fg?.raw || t('dev.foregroundUnknown');
    }
  } catch (err) {
    if ($('devForegroundBadge')) $('devForegroundBadge').textContent = err?.message || t('dev.foregroundUnknown');
  }
}

export async function refreshDevPackages(ctrl) {
  const serial = ctrl.getSelectedSerial();
  if (!ctrl.app.desktop?.enabled || !serial) return;
  const thirdPartyOnly = $('devPkgThirdPartyCheck')?.checked !== false;
  try {
    ctrl.packages = await ctrl.app.desktop.devListPackages(serial, { thirdPartyOnly });
    renderDevPackagesList(ctrl);
  } catch (err) {
    ctrl.app.showToast(err?.message || t('dev.actionFailedToast'));
  }
}

export function renderDevPackagesList(ctrl) {
  const listEl = $('devPkgList');
  if (!listEl) return;
  const q = ($('devPkgSearchInput')?.value || '').trim().toLowerCase();
  const filtered = q
    ? ctrl.packages.filter((p) => p.packageName.toLowerCase().includes(q))
    : ctrl.packages;
  listEl.replaceChildren();
  if (!filtered.length) {
    const empty = document.createElement('span');
    empty.className = 'hint-text';
    empty.textContent = t('dev.packagesEmpty');
    listEl.append(empty);
    return;
  }
  const frag = document.createDocumentFragment();
  for (const pkg of filtered.slice(0, 150)) {
    const row = document.createElement('div');
    row.className = 'dev-list-row';
    const name = document.createElement('code');
    name.className = 'mono dev-pkg-name';
    name.textContent = pkg.packageName;
    const actions = document.createElement('div');
    actions.className = 'dev-row-actions';

    const stopBtn = document.createElement('button');
    stopBtn.type = 'button';
    stopBtn.className = 'mini-btn';
    stopBtn.textContent = t('dev.pkgForceStopBtn');
    stopBtn.addEventListener('click', () => void runDevPackageAction(ctrl, pkg.packageName, 'force_stop'));

    const clearBtn = document.createElement('button');
    clearBtn.type = 'button';
    clearBtn.className = 'mini-btn';
    clearBtn.textContent = t('dev.pkgClearDataBtn');
    clearBtn.addEventListener('click', () => void runDevPackageAction(ctrl, pkg.packageName, 'clear'));

    const uninstBtn = document.createElement('button');
    uninstBtn.type = 'button';
    uninstBtn.className = 'mini-btn danger-outline';
    uninstBtn.textContent = t('dev.pkgUninstallBtn');
    uninstBtn.addEventListener('click', () => void runDevPackageAction(ctrl, pkg.packageName, 'uninstall'));

    actions.append(stopBtn, clearBtn, uninstBtn);
    row.append(name, actions);
    frag.append(row);
  }
  listEl.append(frag);
}

export async function runDevPackageAction(ctrl, packageName, action) {
  const serial = ctrl.requireDesktopAndSerial();
  if (!serial) return;
  if (requiresDestructiveConfirmation(action)) {
    const isUninstall = action === 'uninstall';
    const ok = await ctrl.confirmDestructiveAction({
      action,
      title: isUninstall ? t('dev.confirmUninstallTitle') : t('dev.confirmClearDataTitle'),
      message: isUninstall
        ? t('dev.confirmUninstallDesc', { pkg: packageName })
        : t('dev.confirmClearDataDesc', { pkg: packageName }),
    });
    if (!ok) return;
  }
  try {
    await ctrl.app.desktop.devPackageAction(serial, packageName, action);
    ctrl.app.showToast(t('dev.pkgActionSuccessToast', { action, pkg: packageName }));
    if (action === 'uninstall') void refreshDevPackages(ctrl);
  } catch (err) {
    ctrl.app.showToast(err?.message || t('dev.actionFailedToast'));
  }
}

export async function refreshDevUiDebug(ctrl) {
  const serial = ctrl.getSelectedSerial();
  if (!ctrl.app.desktop?.enabled || !serial) return;
  try {
    const st = await ctrl.app.desktop.devReadUiDebug(serial);
    applyDevUiDebugState(ctrl, st);
  } catch (err) {
    ctrl.app.showToast(err?.message || t('dev.actionFailedToast'));
  }
}

export async function setDevUiDebugSetting(ctrl, setting, value) {
  const serial = ctrl.requireDesktopAndSerial();
  if (!serial) return;
  try {
    const st = await ctrl.app.desktop.devSetUiDebug(serial, setting, value);
    applyDevUiDebugState(ctrl, st);
    ctrl.app.showToast(t('dev.uiUpdatedToast'));
  } catch (err) {
    ctrl.app.showToast(err?.message || t('dev.actionFailedToast'));
    void refreshDevUiDebug(ctrl);
  }
}

export async function quickToggleDevLayoutBounds(ctrl) {
  if (!ctrl.app.desktop?.enabled) {
    ctrl.app.showToast(t('dev.desktopRequiredToast'));
    return;
  }
  if (!ctrl.getSelectedSerial()) {
    await ctrl.refreshAdbDevices(false);
  }
  const next = !(ctrl.uiDebugState?.layoutBounds);
  await setDevUiDebugSetting(ctrl, 'layout_bounds', next ? 'true' : 'false');
}

export function applyDevUiDebugState(ctrl, st) {
  if (!st) return;
  ctrl.uiDebugState = st;
  if ($('devUiLayoutBoundsCheck')) $('devUiLayoutBoundsCheck').checked = Boolean(st.layoutBounds);
  if ($('devUiShowTapsCheck')) $('devUiShowTapsCheck').checked = Boolean(st.showTaps);
  if ($('devUiPointerLocationCheck')) $('devUiPointerLocationCheck').checked = Boolean(st.pointerLocation);
  if ($('devUiDarkModeCheck')) $('devUiDarkModeCheck').checked = Boolean(st.darkMode);
  if ($('devUiStayAwakeCheck')) $('devUiStayAwakeCheck').checked = Boolean(st.stayAwake);
  if ($('devUiDemoModeCheck')) $('devUiDemoModeCheck').checked = Boolean(st.demoMode);
  if ($('devHudLayoutBoundsBtn')) {
    $('devHudLayoutBoundsBtn').classList.toggle('active', Boolean(st.layoutBounds));
  }
  $('devAnimScaleGroup')?.querySelectorAll('[data-dev-anim-scale]').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.devAnimScale === String(st.animationScale || '1'));
  });
  if ($('devUiDisplayStatus')) {
    const sizeStr = st.overrideSize ? `${st.overrideSize} (phys ${st.physicalSize || '--'})` : (st.physicalSize || '--');
    const dpiStr = st.overrideDensity ? `${st.overrideDensity} (phys ${st.physicalDensity || '--'})` : String(st.physicalDensity || '--');
    $('devUiDisplayStatus').textContent = `Size: ${sizeStr} · Density: ${dpiStr} DPI`;
  }
}
