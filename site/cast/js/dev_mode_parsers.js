/**
 * Pure, DOM-free parsers, telemetry ring buffer, destructive-action policy,
 * and Ctrl+Shift+D toggle state machine for ZDesk Developer Mode.
 */

export const DEV_LOGCAT_LEVELS = Object.freeze(['V', 'D', 'I', 'W', 'E', 'F']);
export const DEV_SUBTABS = Object.freeze(['logcat', 'shell', 'apps', 'uidebug', 'telemetry']);

const LEVEL_RANK = Object.freeze({
  V: 0,
  D: 1,
  I: 2,
  W: 3,
  E: 4,
  F: 5,
  A: 5,
  S: 6,
});

export const DEV_PORT_PRESETS = Object.freeze([
  Object.freeze({ id: 'metro', label: 'Metro', port: 8081, direction: 'reverse', source: 'tcp:8081', target: 'tcp:8081' }),
  Object.freeze({ id: 'vite', label: 'Vite', port: 5173, direction: 'reverse', source: 'tcp:5173', target: 'tcp:5173' }),
  Object.freeze({ id: 'nextjs', label: 'Next.js', port: 3000, direction: 'reverse', source: 'tcp:3000', target: 'tcp:3000' }),
  Object.freeze({ id: 'api', label: 'API', port: 8080, direction: 'reverse', source: 'tcp:8080', target: 'tcp:8080' }),
  Object.freeze({ id: 'devtools', label: 'DevTools', port: 9100, direction: 'forward', source: 'tcp:9100', target: 'tcp:9100' }),
]);

export const DEV_SHELL_PRESETS = Object.freeze([
  Object.freeze({ id: 'android_ver', labelKey: 'dev.shellPresetVersion', command: 'getprop ro.build.version.release && getprop ro.build.version.sdk', destructive: false }),
  Object.freeze({ id: 'battery', labelKey: 'dev.shellPresetBattery', command: 'dumpsys battery | head -n 16', destructive: false }),
  Object.freeze({ id: 'wifi_ip', labelKey: 'dev.shellPresetIp', command: 'ip route get 1.1.1.1 2>/dev/null || ip addr show wlan0 | head -n 10', destructive: false }),
  Object.freeze({ id: 'display', labelKey: 'dev.shellPresetDisplay', command: 'wm size && wm density', destructive: false }),
  Object.freeze({ id: 'reboot', labelKey: 'dev.shellPresetReboot', command: 'reboot', destructive: true }),
]);

export const DESTRUCTIVE_DEV_ACTIONS = Object.freeze([
  'clear_data',
  'uninstall',
  'reboot',
  'reset_display',
]);

const DESTRUCTIVE_ACTION_ALIASES = new Set([
  'clear',
  'clear_data',
  'cleardata',
  'uninstall',
  'reboot',
  'reset_display',
  'display_reset',
  'displayreset',
]);

const DESTRUCTIVE_SHELL_PATTERNS = [
  /(?:^|[;&|]\s*)reboot(?:\s|$)/i,
  /(?:^|[;&|]\s*)svc\s+power\s+reboot(?:\s|$)/i,
  /(?:^|[;&|]\s*)pm\s+clear(?:\s|$)/i,
  /(?:^|[;&|]\s*)pm\s+uninstall(?:\s|$)/i,
  /(?:^|[;&|]\s*)wm\s+(?:size|density)\s+reset(?:\s|$)/i,
  /(?:^|[;&|]\s*)rm\s+-[a-z]*r[a-z]*f?(?:\s|$)/i,
  /(?:^|[;&|]\s*)wipe(?:\s|$)/i,
];

const THREADTIME_RE = /^(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3})\s+(\d+)\s+(\d+)\s+([VDIWEFAS])\s+([^:]*?)\s*:\s?(.*)$/;

/**
 * Parses a single Android `logcat -v threadtime` line.
 * Gracefully handles header lines (e.g. `--------- beginning of main`) and raw output.
 */
export function parseLogcatThreadtimeLine(rawLine) {
  const raw = String(rawLine ?? '').replace(/\r?\n$/, '');
  const trimmed = raw.trim();
  const match = THREADTIME_RE.exec(trimmed);
  if (match) {
    return {
      raw,
      timestamp: match[1],
      pid: match[2],
      tid: match[3],
      level: match[4],
      tag: match[5].trim(),
      message: match[6],
      structured: true,
    };
  }
  return {
    raw,
    timestamp: '',
    pid: '',
    tid: '',
    level: 'I',
    tag: '',
    message: raw,
    structured: false,
  };
}

export function normalizeLogcatLevel(level) {
  const up = String(level || 'V').trim().toUpperCase();
  return DEV_LOGCAT_LEVELS.includes(up) ? up : 'V';
}

export function matchesLogcatFilter(entry, { minLevel = 'V', query = '' } = {}) {
  if (!entry) return false;
  const entryRank = LEVEL_RANK[String(entry.level || 'I').toUpperCase()] ?? LEVEL_RANK.I;
  const minRank = LEVEL_RANK[normalizeLogcatLevel(minLevel)] ?? LEVEL_RANK.V;
  if (entryRank < minRank) return false;

  const q = String(query || '').trim().toLowerCase();
  if (!q) return true;
  const haystack = `${entry.tag || ''} ${entry.message || ''} ${entry.pid || ''} ${entry.raw || ''}`.toLowerCase();
  return haystack.includes(q);
}

/**
 * Parses `adb forward --list` or `adb reverse --list` output into structured port rules.
 */
export function parseAdbPortList(output, direction = 'forward', filterSerial = '') {
  const dir = String(direction || 'forward').trim().toLowerCase() === 'reverse' ? 'reverse' : 'forward';
  const expectedSerial = String(filterSerial || '').trim();
  const rules = [];
  for (const rawLine of String(output || '').split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line) continue;
    const match = /^(.*\S)\s+(\S+)\s+(\S+)$/.exec(line);
    if (!match) continue;
    const prefix = match[1].trim();
    const source = match[2].trim();
    const target = match[3].trim();
    if (!prefix || !source || !target) continue;
    if (dir === 'forward' && expectedSerial && prefix !== expectedSerial) {
      continue;
    }
    rules.push({
      direction: dir,
      serial: dir === 'reverse' && expectedSerial ? expectedSerial : prefix,
      source,
      target,
    });
  }
  return rules;
}

/**
 * Checks whether an action key or ADB shell command requires explicit user confirmation.
 */
export function requiresDestructiveConfirmation(actionOrCommand) {
  const cleaned = String(actionOrCommand || '').trim();
  if (!cleaned) return false;
  const norm = cleaned.toLowerCase().replace(/[\s-]+/g, '_');
  if (DESTRUCTIVE_ACTION_ALIASES.has(norm)) {
    return true;
  }
  return DESTRUCTIVE_SHELL_PATTERNS.some((re) => re.test(cleaned));
}

/**
 * Detects global Developer Mode shortcut: Ctrl+Shift+D (Windows/Linux) or Cmd+Shift+D (macOS fallback).
 */
export function isDeveloperModeShortcut(event) {
  if (!event) return false;
  const hasPrimaryMod = Boolean(event.ctrlKey || event.metaKey);
  if (!hasPrimaryMod || !event.shiftKey || event.altKey) return false;
  const code = String(event.code || '');
  const key = String(event.key || '').toLowerCase();
  return code === 'KeyD' || key === 'd';
}

/**
 * Fixed-capacity ring buffer (default 60 samples) for live streaming telemetry & sparklines.
 */
export function createTelemetryRingBuffer(capacity = 60) {
  const cap = Math.max(1, Math.round(Number(capacity) || 60));
  const items = [];

  function sanitizeNum(val) {
    const n = Number(val);
    return Number.isFinite(n) && n >= 0 ? n : 0;
  }

  function push(sample = {}) {
    const entry = {
      ts: Number.isFinite(Number(sample.ts)) ? Number(sample.ts) : Date.now(),
      fps: sanitizeNum(sample.fps),
      bitrateKbps: sanitizeNum(sample.bitrateKbps),
      rttMs: sanitizeNum(sample.rttMs),
      droppedFrames: Math.round(sanitizeNum(sample.droppedFrames)),
      audioBufferMs: sanitizeNum(sample.audioBufferMs),
    };
    if (items.length >= cap) {
      items.shift();
    }
    items.push(entry);
    return entry;
  }

  function samples() {
    return items.slice();
  }

  function latest() {
    return items.length ? items[items.length - 1] : null;
  }

  function metricStats(field) {
    if (!items.length) return { min: 0, max: 0, avg: 0, latest: 0 };
    let min = Infinity;
    let max = -Infinity;
    let sum = 0;
    for (const item of items) {
      const v = item[field];
      if (v < min) min = v;
      if (v > max) max = v;
      sum += v;
    }
    return {
      min,
      max,
      avg: Math.round((sum / items.length) * 10) / 10,
      latest: items[items.length - 1][field],
    };
  }

  function summary() {
    return {
      count: items.length,
      capacity: cap,
      fps: metricStats('fps'),
      bitrateKbps: metricStats('bitrateKbps'),
      rttMs: metricStats('rttMs'),
      droppedFrames: metricStats('droppedFrames'),
      audioBufferMs: metricStats('audioBufferMs'),
    };
  }

  function clear() {
    items.length = 0;
  }

  function toDiagnosticsText(meta = {}) {
    const s = summary();
    const lines = [
      '=== ZDesk Developer Telemetry Diagnostics ===',
      `ExportedAt: ${new Date().toISOString()}`,
      `Mode: ${meta.mode || 'Unknown'}`,
      `Device: ${meta.device || 'None'}`,
      `Codec: ${meta.codec || 'Unknown'}`,
      `Resolution: ${meta.resolution || 'Unknown'}`,
      `Samples: ${s.count}/${s.capacity}`,
      `FPS: latest=${s.fps.latest} avg=${s.fps.avg} min=${s.fps.min} max=${s.fps.max}`,
      `Bitrate(kbps): latest=${s.bitrateKbps.latest} avg=${s.bitrateKbps.avg} max=${s.bitrateKbps.max}`,
      `RTT(ms): latest=${s.rttMs.latest} avg=${s.rttMs.avg} max=${s.rttMs.max}`,
      `DroppedFrames: latest=${s.droppedFrames.latest} max=${s.droppedFrames.max}`,
      `AudioBuffer(ms): latest=${s.audioBufferMs.latest} avg=${s.audioBufferMs.avg} max=${s.audioBufferMs.max}`,
      '',
      'ts,fps,bitrateKbps,rttMs,droppedFrames,audioBufferMs',
    ];
    for (const row of items) {
      lines.push(
        `${new Date(row.ts).toISOString()},${row.fps},${row.bitrateKbps},${row.rttMs},${row.droppedFrames},${row.audioBufferMs}`
      );
    }
    return lines.join('\n');
  }

  return {
    capacity: cap,
    push,
    samples,
    latest,
    summary,
    clear,
    toDiagnosticsText,
  };
}

/**
 * Pure state machine governing Developer Mode visibility, HUD state,
 * shortcut toggle, and automatic logcat teardown when disabled.
 */
export function createDeveloperModeStateMachine({
  initialEnabled = false,
  onToggle = null,
  onStopLogcat = null,
} = {}) {
  const state = {
    enabled: Boolean(initialEnabled),
    hudVisible: false,
    logcatRunning: false,
    logcatPaused: false,
    activeSubTab: 'logcat',
    selectedSerial: '',
    revealWirelessIp: false,
  };

  function setEnabled(nextValue, { silent = false } = {}) {
    const next = Boolean(nextValue);
    const changed = next !== state.enabled;
    state.enabled = next;
    if (!next) {
      state.hudVisible = false;
      state.logcatRunning = false;
      state.logcatPaused = false;
      if (typeof onStopLogcat === 'function') {
        onStopLogcat();
      }
    }
    if (changed && !silent && typeof onToggle === 'function') {
      onToggle(next);
    }
    return state.enabled;
  }

  function toggle() {
    return setEnabled(!state.enabled);
  }

  function setHudVisible(visible) {
    state.hudVisible = state.enabled ? Boolean(visible) : false;
    return state.hudVisible;
  }

  function toggleHud() {
    return setHudVisible(!state.hudVisible);
  }

  function setActiveSubTab(tab) {
    if (DEV_SUBTABS.includes(tab)) {
      state.activeSubTab = tab;
    }
    return state.activeSubTab;
  }

  function setLogcatRunning(running) {
    state.logcatRunning = state.enabled ? Boolean(running) : false;
    if (!state.logcatRunning) state.logcatPaused = false;
    return state.logcatRunning;
  }

  function handleKeydown(event, { isTyping = false } = {}) {
    if (isTyping || !isDeveloperModeShortcut(event)) return false;
    toggle();
    return true;
  }

  function snapshot() {
    return { ...state };
  }

  return {
    state,
    setEnabled,
    toggle,
    setHudVisible,
    toggleHud,
    setActiveSubTab,
    setLogcatRunning,
    handleKeydown,
    snapshot,
  };
}
