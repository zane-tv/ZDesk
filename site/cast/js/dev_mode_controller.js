/**
 * ZDesk Developer Mode Controller (Windows Tauri Desktop & Web Cast Telemetry).
 * Manages:
 *  - Developer Mode toggle state (default OFF), Settings checkbox, Ctrl+Shift+D shortcut
 *  - Auto-stop of native `adb logcat` stream on toggle OFF or unload
 *  - 5 sub-tabs (Logcat, Shell & Ports, Apps & Deep Links, UI Debug, Telemetry)
 *  - Stage Toolbar Dev HUD toggle + translucent floating overlay + slide-over Stage Dev Drawer
 *  - Destructive action confirmation modal
 */

import {
  addDevPortRule,
  clearDevLogcat,
  exportDevLogcat,
  openDevDeeplink,
  quickToggleDevLayoutBounds,
  refreshDevForegroundActivity,
  refreshDevPackages,
  refreshDevPorts,
  refreshDevUiDebug,
  renderDevLogcatLines,
  renderDevPackagesList,
  runDevShellCommand,
  setDevUiDebugSetting,
  startDevLogcat,
  stopDevLogcat,
  syncDevLogcatControlsUi,
} from './dev_mode_adb_panels.js';
import {
  createDeveloperModeStateMachine,
  createTelemetryRingBuffer,
} from './dev_mode_parsers.js';
import { drawTelemetrySparkline, renderDevWorkspaceShell } from './dev_mode_view.js';
import { t } from './i18n.js';
import { VIDEO_CODEC_HEVC } from './protocol.js';
import {
  resolveDeveloperModeEnabled,
  saveDeveloperModePref,
} from './standalone_prefs.js';

const $ = (id) => document.getElementById(id);

export class OpalDevModeController {
  constructor(app) {
    this.app = app;
    this.machine = createDeveloperModeStateMachine({
      initialEnabled: false,
      onToggle: (enabled) => this.handleModeChanged(enabled),
      onStopLogcat: () => void this.stopLogcat({ silent: true }),
    });
    this.telemetry = createTelemetryRingBuffer(60);
    this.adbDevices = [];
    this.logcatEntries = [];
    this.logcatUnlisten = null;
    this.logcatGen = 0;
    this.packages = [];
    this.uiDebugState = null;
    this.confirmResolver = null;
    this.videoBytesWindow = 0;
    this.lastBitrateKbps = 0;
    this.audioFramesWindow = 0;
    this.telemetryTimer = null;
    this.drawerOpen = false;
    this.initialized = false;
  }

  get enabled() {
    return this.machine.state.enabled;
  }

  initialize() {
    if (this.initialized) return;
    this.initialized = true;
    const pane = $('paneDev');
    if (pane) {
      renderDevWorkspaceShell(pane);
    }
    const initial = resolveDeveloperModeEnabled({
      nativePrefs: this.app.desktop?.clientPrefs || null,
    });
    this.machine.setEnabled(initial, { silent: true });
    this.syncVisibilityUi();
    this.syncDesktopAvailabilityUi();
    this.bindPaneEvents();
    this.startTelemetryTicker();
    window.addEventListener('beforeunload', () => {
      if (this.machine.state.logcatRunning) {
        void this.app.desktop?.devLogcatStop?.();
      }
    });
  }

  syncFromNativePrefs(prefs) {
    if (!prefs || typeof prefs.developerModeEnabled !== 'boolean') return;
    this.machine.setEnabled(prefs.developerModeEnabled, { silent: true });
    saveDeveloperModePref(prefs.developerModeEnabled);
    this.syncVisibilityUi();
    this.syncDesktopAvailabilityUi();
  }

  bindEvents() {
    $('devModeToggleCheck')?.addEventListener('change', (e) => {
      this.setEnabled(Boolean(e.target.checked));
    });
    $('tbDevHudBtn')?.addEventListener('click', () => {
      if (!this.enabled) return;
      this.machine.toggleHud();
      this.syncHudUi();
      this.app.bumpToolbarVisibility?.();
    });
    $('devHudCloseBtn')?.addEventListener('click', () => {
      this.machine.setHudVisible(false);
      this.syncHudUi();
    });
    $('devHudLayoutBoundsBtn')?.addEventListener('click', () => {
      void this.quickToggleLayoutBounds();
    });
    $('devHudLogcatBtn')?.addEventListener('click', () => {
      this.openStageDrawer('logcat');
    });
    $('devStageDrawerCloseBtn')?.addEventListener('click', () => {
      this.closeStageDrawer();
    });
    $('devStageDrawerOverlay')?.addEventListener('click', (e) => {
      if (e.target === $('devStageDrawerOverlay')) this.closeStageDrawer();
    });
    $('devConfirmOkBtn')?.addEventListener('click', () => this.resolveConfirmModal(true));
    $('devConfirmCancelBtn')?.addEventListener('click', () => this.resolveConfirmModal(false));
    $('devConfirmModalOverlay')?.addEventListener('click', (e) => {
      if (e.target === $('devConfirmModalOverlay')) this.resolveConfirmModal(false);
    });
  }

  bindPaneEvents() {
    const pane = $('paneDev');
    if (!pane) return;

    pane.querySelectorAll('[data-dev-subtab]').forEach((btn) => {
      btn.addEventListener('click', () => this.selectSubTab(btn.dataset.devSubtab));
    });

    $('devDeviceSelect')?.addEventListener('change', (e) => {
      this.machine.state.selectedSerial = e.target.value;
      if (this.machine.state.logcatRunning) {
        void this.stopLogcat({ silent: true });
      }
      if (this.machine.state.activeSubTab === 'shell') void this.refreshPorts();
      else if (this.machine.state.activeSubTab === 'apps') {
        void this.refreshForegroundActivity();
        void this.refreshPackages();
      } else if (this.machine.state.activeSubTab === 'uidebug') {
        void this.refreshUiDebug();
      }
    });

    $('devRefreshDevicesBtn')?.addEventListener('click', () => void this.refreshAdbDevices(true));
    $('devRevealIpBtn')?.addEventListener('click', () => {
      this.machine.state.revealWirelessIp = !this.machine.state.revealWirelessIp;
      const btn = $('devRevealIpBtn');
      if (btn) {
        btn.setAttribute('aria-pressed', String(this.machine.state.revealWirelessIp));
        btn.classList.toggle('active', this.machine.state.revealWirelessIp);
        btn.textContent = this.machine.state.revealWirelessIp ? t('dev.hideIpBtn') : t('dev.revealIpBtn');
      }
      void this.refreshAdbDevices(false);
    });

    // Logcat events
    $('devLogcatToggleBtn')?.addEventListener('click', () => {
      if (this.machine.state.logcatRunning) void this.stopLogcat();
      else void this.startLogcat();
    });
    $('devLogcatPauseBtn')?.addEventListener('click', () => {
      this.machine.state.logcatPaused = !this.machine.state.logcatPaused;
      this.syncLogcatControlsUi();
      if (!this.machine.state.logcatPaused) this.renderLogcatLines();
    });
    $('devLogcatLevelSelect')?.addEventListener('change', () => this.renderLogcatLines());
    $('devLogcatSearchInput')?.addEventListener('input', () => this.renderLogcatLines());
    $('devLogcatClearBtn')?.addEventListener('click', () => void this.clearLogcat());
    $('devLogcatExportBtn')?.addEventListener('click', () => this.exportLogcat());

    // Shell & Ports events
    pane.querySelectorAll('[data-dev-shell-preset]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const cmd = btn.dataset.devShellPreset || '';
        if ($('devShellInput')) $('devShellInput').value = cmd;
        void this.runShellCommand(cmd);
      });
    });
    $('devShellRunBtn')?.addEventListener('click', () => void this.runShellCommand($('devShellInput')?.value || ''));
    $('devShellInput')?.addEventListener('keydown', (e) => {
      if (e.key === 'Enter') {
        e.preventDefault();
        void this.runShellCommand($('devShellInput')?.value || '');
      }
    });
    $('devShellClearBtn')?.addEventListener('click', () => {
      if ($('devShellOutput')) $('devShellOutput').textContent = '';
      if ($('devShellMeta')) $('devShellMeta').textContent = '';
    });

    pane.querySelectorAll('[data-dev-port-direction]').forEach((btn) => {
      btn.addEventListener('click', () => {
        void this.addPortRule({
          direction: btn.dataset.devPortDirection,
          remoteOrLocal: btn.dataset.devPortSource,
          target: btn.dataset.devPortTarget,
        });
      });
    });
    $('devPortAddBtn')?.addEventListener('click', () => {
      void this.addPortRule({
        direction: $('devPortDirectionSelect')?.value || 'reverse',
        remoteOrLocal: $('devPortSourceInput')?.value || '',
        target: $('devPortTargetInput')?.value || '',
      });
    });
    $('devPortRefreshBtn')?.addEventListener('click', () => void this.refreshPorts());

    // Apps & Deep Links events
    $('devDeeplinkOpenBtn')?.addEventListener('click', () => void this.openDeeplink());
    $('devDeeplinkInput')?.addEventListener('keydown', (e) => {
      if (e.key === 'Enter') {
        e.preventDefault();
        void this.openDeeplink();
      }
    });
    $('devForegroundRefreshBtn')?.addEventListener('click', () => void this.refreshForegroundActivity());
    $('devPkgRefreshBtn')?.addEventListener('click', () => void this.refreshPackages());
    $('devPkgThirdPartyCheck')?.addEventListener('change', () => void this.refreshPackages());
    $('devPkgSearchInput')?.addEventListener('input', () => this.renderPackagesList());
    $('devInstallApkBtn')?.addEventListener('click', () => {
      if (this.app.hasControlChannel?.()) {
        if (this.drawerOpen) this.closeStageDrawer();
        this.app.fileBrowser?.open('apk');
      } else {
        this.app.showToast(t('dev.installApkNeedConn'));
      }
    });

    // UI Debug events
    $('devUiRefreshBtn')?.addEventListener('click', () => void this.refreshUiDebug());
    const uiCheckBindings = [
      ['devUiLayoutBoundsCheck', 'layout_bounds'],
      ['devUiShowTapsCheck', 'show_taps'],
      ['devUiPointerLocationCheck', 'pointer_location'],
      ['devUiDarkModeCheck', 'dark_mode'],
      ['devUiStayAwakeCheck', 'stay_awake'],
      ['devUiDemoModeCheck', 'demo_mode'],
    ];
    for (const [elId, setting] of uiCheckBindings) {
      $(elId)?.addEventListener('change', (e) => {
        void this.setUiDebugSetting(setting, e.target.checked ? 'true' : 'false');
      });
    }
    pane.querySelectorAll('[data-dev-anim-scale]').forEach((btn) => {
      btn.addEventListener('click', () => {
        void this.setUiDebugSetting('animation_scale', btn.dataset.devAnimScale || '1');
      });
    });
    pane.querySelectorAll('[data-dev-size-preset]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const size = btn.dataset.devSizePreset || '';
        if ($('devUiSizeInput')) $('devUiSizeInput').value = size;
        void this.setUiDebugSetting('display_size', size);
      });
    });
    $('devUiSizeApplyBtn')?.addEventListener('click', () => {
      void this.setUiDebugSetting('display_size', $('devUiSizeInput')?.value || '');
    });
    $('devUiDpiApplyBtn')?.addEventListener('click', () => {
      void this.setUiDebugSetting('display_density', $('devUiDpiInput')?.value || '');
    });
    $('devUiDisplayResetBtn')?.addEventListener('click', async () => {
      const ok = await this.confirmDestructiveAction({
        action: 'reset_display',
        title: t('dev.confirmResetDisplayTitle'),
        message: t('dev.confirmResetDisplayDesc'),
      });
      if (ok) void this.setUiDebugSetting('display_reset', 'reset');
    });

    // Telemetry events
    $('devTelExportBtn')?.addEventListener('click', () => void this.exportTelemetryDiagnostics());
    $('devTelResetBtn')?.addEventListener('click', () => {
      this.telemetry.clear();
      this.renderTelemetryView();
      this.app.showToast(t('dev.telemetryClearedToast'));
    });
  }

  handleGlobalKeydown(event, isTyping) {
    return this.machine.handleKeydown(event, { isTyping });
  }

  setEnabled(nextValue) {
    this.machine.setEnabled(nextValue);
  }

  handleModeChanged(enabled) {
    saveDeveloperModePref(enabled);
    if (this.app.desktop?.enabled) {
      void this.app.desktop.updateClientPrefs({ developerModeEnabled: enabled });
    }
    if (!enabled) {
      this.closeStageDrawer();
      if ($('paneDev') && !$('paneDev').hidden) {
        this.app.selectLobbyTab('cast');
      }
      this.app.showToast(t('dev.modeDisabledToast'));
    } else {
      this.app.showToast(t('dev.modeEnabledToast'));
    }
    this.syncVisibilityUi();
  }

  syncVisibilityUi() {
    const on = this.enabled;
    const toggle = $('devModeToggleCheck');
    if (toggle) toggle.checked = on;

    const tabBtn = $('tabDevBtn');
    if (tabBtn) tabBtn.hidden = !on;
    if (!on && $('paneDev')) {
      $('paneDev').hidden = true;
    }

    const hudBtn = $('tbDevHudBtn');
    if (hudBtn) hudBtn.hidden = !on;
    this.syncHudUi();
    this.syncDesktopAvailabilityUi();
  }

  syncDesktopAvailabilityUi() {
    const isDesktop = Boolean(this.app.desktop?.enabled);
    const webBanner = $('devWebOnlyBanner');
    if (webBanner) webBanner.hidden = isDesktop;
    const pill = $('devAdbStatusPill');
    if (pill && !isDesktop) {
      pill.textContent = t('dev.adbWebFallback');
    }
  }

  syncHudUi() {
    const visible = this.enabled && this.machine.state.hudVisible && this.app.authenticated;
    const hud = $('devHudOverlay');
    const btn = $('tbDevHudBtn');
    if (hud) hud.hidden = !visible;
    if (btn) {
      btn.classList.toggle('active', visible);
      btn.setAttribute('aria-pressed', String(visible));
    }
    if (visible) this.renderHudMetrics();
  }

  onStageDisconnected() {
    this.machine.setHudVisible(false);
    this.closeStageDrawer();
    this.syncHudUi();
  }

  onTabActivated() {
    if (!this.enabled) return;
    this.syncDesktopAvailabilityUi();
    if (this.app.desktop?.enabled) {
      void this.refreshAdbDevices(false);
    }
    if (this.machine.state.activeSubTab === 'telemetry') {
      this.renderTelemetryView();
    }
  }

  openStageDrawer(subTab = 'logcat') {
    if (!this.enabled) return;
    const overlay = $('devStageDrawerOverlay');
    const body = $('devStageDrawerBody');
    const pane = $('paneDev');
    if (!overlay || !body || !pane) return;
    this.drawerOpen = true;
    body.append(pane);
    pane.hidden = false;
    overlay.hidden = false;
    this.selectSubTab(subTab);
    if (this.app.desktop?.enabled && this.adbDevices.length === 0) {
      void this.refreshAdbDevices(false);
    }
  }

  closeStageDrawer() {
    if (!this.drawerOpen) return;
    this.drawerOpen = false;
    const overlay = $('devStageDrawerOverlay');
    const host = $('paneDevHost');
    const pane = $('paneDev');
    if (overlay) overlay.hidden = true;
    if (host && pane) {
      host.append(pane);
      const isDevTabActive = $('tabDevBtn')?.classList.contains('active') && this.enabled;
      pane.hidden = !isDevTabActive;
    }
  }

  selectSubTab(tab) {
    const active = this.machine.setActiveSubTab(tab);
    const map = [
      ['logcat', 'devSubLogcatBtn', 'devSubLogcatPane'],
      ['shell', 'devSubShellBtn', 'devSubShellPane'],
      ['apps', 'devSubAppsBtn', 'devSubAppsPane'],
      ['uidebug', 'devSubUiBtn', 'devSubUiPane'],
      ['telemetry', 'devSubTelemetryBtn', 'devSubTelemetryPane'],
    ];
    for (const [key, btnId, paneId] of map) {
      const sel = key === active;
      const btn = $(btnId);
      const pane = $(paneId);
      btn?.classList.toggle('active', sel);
      btn?.setAttribute('aria-selected', String(sel));
      if (pane) pane.hidden = !sel;
    }
    if (active === 'shell' && this.getSelectedSerial()) void this.refreshPorts();
    else if (active === 'apps' && this.getSelectedSerial()) {
      void this.refreshForegroundActivity();
      void this.refreshPackages();
    } else if (active === 'uidebug' && this.getSelectedSerial()) {
      void this.refreshUiDebug();
    } else if (active === 'telemetry') {
      this.renderTelemetryView();
    }
  }

  getSelectedSerial() {
    return this.machine.state.selectedSerial || $('devDeviceSelect')?.value || '';
  }

  requireDesktopAndSerial() {
    if (!this.app.desktop?.enabled) {
      this.app.showToast(t('dev.desktopRequiredToast'));
      return '';
    }
    const serial = this.getSelectedSerial();
    if (!serial) {
      this.app.showToast(t('dev.selectDeviceFirstToast'));
      return '';
    }
    return serial;
  }

  async refreshAdbDevices(showFeedback = false) {
    if (!this.app.desktop?.enabled) {
      this.syncDesktopAvailabilityUi();
      return [];
    }
    const pill = $('devAdbStatusPill');
    try {
      const list = await this.app.desktop.devListAdbDevices({
        revealIp: this.machine.state.revealWirelessIp,
      });
      this.adbDevices = list;
      const sel = $('devDeviceSelect');
      if (sel) {
        const prev = this.machine.state.selectedSerial || this.app.selectedAdbSerial || '';
        sel.replaceChildren();
        if (!list.length) {
          const opt = document.createElement('option');
          opt.value = '';
          opt.textContent = t('dev.noDeviceOption');
          sel.append(opt);
          this.machine.state.selectedSerial = '';
        } else {
          for (const dev of list) {
            const opt = document.createElement('option');
            opt.value = dev.serial;
            opt.textContent = `${dev.displayName || dev.model || dev.displaySerial} (${dev.displaySerial}) · ${dev.state}`;
            sel.append(opt);
          }
          const matched = list.find((d) => d.serial === prev) || list.find((d) => d.state === 'device') || list[0];
          this.machine.state.selectedSerial = matched ? matched.serial : '';
          sel.value = this.machine.state.selectedSerial;
        }
      }
      if (pill) {
        pill.textContent = list.length ? t('dev.adbConnectedCount', { count: list.length }) : t('dev.adbNoDevices');
        pill.classList.toggle('ok', list.length > 0);
      }
      if (showFeedback) {
        this.app.showToast(t('dev.devicesRefreshedToast', { count: list.length }));
      }
      return list;
    } catch (err) {
      if (pill) {
        pill.textContent = t('dev.adbUnavailable');
        pill.classList.remove('ok');
      }
      if (showFeedback) this.app.showToast(err?.message || t('dev.adbUnavailable'));
      return [];
    }
  }

  startLogcat() { return startDevLogcat(this); }
  stopLogcat(opts) { return stopDevLogcat(this, opts); }
  syncLogcatControlsUi() { return syncDevLogcatControlsUi(this); }
  renderLogcatLines() { return renderDevLogcatLines(this); }
  clearLogcat() { return clearDevLogcat(this); }
  exportLogcat() { return exportDevLogcat(this); }
  runShellCommand(cmd) { return runDevShellCommand(this, cmd); }
  refreshPorts() { return refreshDevPorts(this); }
  addPortRule(rule) { return addDevPortRule(this, rule); }
  openDeeplink() { return openDevDeeplink(this); }
  refreshForegroundActivity() { return refreshDevForegroundActivity(this); }
  refreshPackages() { return refreshDevPackages(this); }
  renderPackagesList() { return renderDevPackagesList(this); }
  refreshUiDebug() { return refreshDevUiDebug(this); }
  setUiDebugSetting(setting, value) { return setDevUiDebugSetting(this, setting, value); }
  quickToggleLayoutBounds() { return quickToggleDevLayoutBounds(this); }

  // ---- Telemetry & Dev HUD ----

  recordVideoFrame(byteLength) {
    if (Number.isFinite(byteLength) && byteLength > 0) {
      this.videoBytesWindow += byteLength;
    }
  }

  recordAudioFrame() {
    this.audioFramesWindow += 1;
  }

  startTelemetryTicker() {
    if (this.telemetryTimer) clearInterval(this.telemetryTimer);
    this.telemetryTimer = setInterval(() => {
      const bitrateKbps = Math.round((this.videoBytesWindow * 8) / 1000);
      this.lastBitrateKbps = bitrateKbps;
      this.videoBytesWindow = 0;

      const audioFrames = this.audioFramesWindow;
      this.audioFramesWindow = 0;
      const audioBufferMs = this.app.audio?.configured && !this.app.audio?.muted
        ? Math.min(100, Math.max(0, Math.round((this.app.audio?.audioCtx?.baseLatency || 0.012) * 1000 + Math.min(40, audioFrames * 0.6))))
        : 0;

      if (this.app.authenticated || (this.enabled && this.machine.state.activeSubTab === 'telemetry')) {
        this.telemetry.push({
          fps: this.app.authenticated ? (this.app.remoteFps || 0) : 0,
          bitrateKbps: this.app.authenticated ? bitrateKbps : 0,
          rttMs: this.app.authenticated ? (this.app.lastRttMs || 0) : 0,
          droppedFrames: this.app.video?.droppedFrames || 0,
          audioBufferMs,
        });
        if (this.enabled && this.machine.state.hudVisible && this.app.authenticated) {
          this.renderHudMetrics();
        }
        if (this.enabled && this.machine.state.activeSubTab === 'telemetry') {
          this.renderTelemetryView();
        }
      }
    }, 1000);
  }

  renderHudMetrics() {
    const latest = this.telemetry.latest() || { fps: 0, bitrateKbps: 0, rttMs: 0, droppedFrames: 0 };
    const mbps = (latest.bitrateKbps / 1000).toFixed(1);
    if ($('devHudFps')) $('devHudFps').textContent = `${latest.fps}`;
    if ($('devHudBitrate')) $('devHudBitrate').textContent = `${mbps} Mbps`;
    if ($('devHudRtt')) $('devHudRtt').textContent = `${latest.rttMs} ms`;
    if ($('devHudDropped')) $('devHudDropped').textContent = `${latest.droppedFrames}`;
  }

  renderTelemetryView() {
    const samples = this.telemetry.samples();
    const s = this.telemetry.summary();
    const mbps = (s.bitrateKbps.latest / 1000).toFixed(1);
    const codec = this.app.remoteCodecId === VIDEO_CODEC_HEVC ? 'HEVC' : 'H.264';

    if ($('devTelFps')) $('devTelFps').textContent = `${s.fps.latest} fps`;
    if ($('devTelBitrate')) $('devTelBitrate').textContent = `${mbps} Mbps`;
    if ($('devTelRtt')) $('devTelRtt').textContent = `${s.rttMs.latest} ms`;
    if ($('devTelDropped')) $('devTelDropped').textContent = `${s.droppedFrames.latest}`;
    if ($('devTelAudioBuf')) $('devTelAudioBuf').textContent = `${s.audioBufferMs.latest} ms`;
    if ($('devTelStreamInfo')) {
      $('devTelStreamInfo').textContent = this.app.authenticated
        ? `${this.app.remoteWidth}×${this.app.remoteHeight} · ${codec}`
        : t('dev.telemetryIdle');
    }

    if ($('devSparkFpsMeta')) $('devSparkFpsMeta').textContent = `avg ${s.fps.avg}`;
    if ($('devSparkBitrateMeta')) $('devSparkBitrateMeta').textContent = `max ${(s.bitrateKbps.max / 1000).toFixed(1)} Mbps`;
    if ($('devSparkRttMeta')) $('devSparkRttMeta').textContent = `avg ${s.rttMs.avg} ms`;
    if ($('devSparkAudioMeta')) $('devSparkAudioMeta').textContent = `avg ${s.audioBufferMs.avg} ms`;

    drawTelemetrySparkline($('devSparkFps'), samples.map((r) => r.fps), { color: '#218761', maxFloor: 60 });
    drawTelemetrySparkline($('devSparkBitrate'), samples.map((r) => r.bitrateKbps / 1000), { color: '#456bb4', maxFloor: 10 });
    drawTelemetrySparkline($('devSparkRtt'), samples.map((r) => r.rttMs), { color: '#d97706', maxFloor: 30 });
    drawTelemetrySparkline($('devSparkAudio'), samples.map((r) => r.audioBufferMs), { color: '#7c3aed', maxFloor: 40 });
  }

  async exportTelemetryDiagnostics() {
    const codec = this.app.remoteCodecId === VIDEO_CODEC_HEVC ? 'HEVC' : 'H.264';
    const content = this.telemetry.toDiagnosticsText({
      mode: this.app.desktop?.enabled ? 'ZDesk Windows Desktop' : 'ZDesk Web Cast',
      device: this.app.activeHost || this.getSelectedSerial() || 'Idle',
      codec,
      resolution: `${this.app.remoteWidth}x${this.app.remoteHeight}`,
    });
    if (this.app.desktop?.enabled) {
      try {
        const savedPath = await this.app.desktop.exportDiagnosticReport(content);
        this.app.showToast(t('dev.telemetryExportedDesktop', { path: savedPath }));
        return;
      } catch {
        // Fall through to browser download
      }
    }
    this.downloadTextFile(`zdesk_telemetry_${Date.now()}.txt`, content);
    this.app.showToast(t('dev.telemetryExportedToast'));
  }

  downloadTextFile(filename, text) {
    try {
      const blob = new Blob([text], { type: 'text/plain;charset=utf-8' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = filename;
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch {
      // Ignore in non-DOM test environments
    }
  }

  // ---- Destructive Confirmation Modal ----

  confirmDestructiveAction({ title, message }) {
    const overlay = $('devConfirmModalOverlay');
    if (!overlay) return Promise.resolve(false);
    if (this.confirmResolver) {
      this.confirmResolver(false);
      this.confirmResolver = null;
    }
    if ($('devConfirmTitle')) $('devConfirmTitle').textContent = title || t('dev.confirmDefaultTitle');
    if ($('devConfirmMessage')) $('devConfirmMessage').textContent = message || '';
    overlay.hidden = false;
    return new Promise((resolve) => {
      this.confirmResolver = resolve;
    });
  }

  resolveConfirmModal(accepted) {
    const overlay = $('devConfirmModalOverlay');
    if (overlay) overlay.hidden = true;
    if (this.confirmResolver) {
      const fn = this.confirmResolver;
      this.confirmResolver = null;
      fn(Boolean(accepted));
    }
  }

  refreshLocalizedUi() {
    this.syncLogcatControlsUi();
    this.syncDesktopAvailabilityUi();
    const revealBtn = $('devRevealIpBtn');
    if (revealBtn) {
      revealBtn.textContent = this.machine.state.revealWirelessIp ? t('dev.hideIpBtn') : t('dev.revealIpBtn');
    }
    const levelSel = $('devLogcatLevelSelect');
    if (levelSel) {
      for (const opt of levelSel.options) {
        opt.textContent = `${opt.value} · ${t(`dev.level${opt.value}`)}`;
      }
    }
    if (this.enabled && this.machine.state.activeSubTab === 'telemetry') {
      this.renderTelemetryView();
    }
  }
}
