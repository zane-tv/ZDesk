import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';

import { OpalDesktopBridge } from '../js/desktop_bridge.js';
import {
  createDeveloperModeStateMachine,
  createTelemetryRingBuffer,
  DESTRUCTIVE_DEV_ACTIONS,
  DEV_PORT_PRESETS,
  isDeveloperModeShortcut,
  matchesLogcatFilter,
  parseAdbPortList,
  parseLogcatThreadtimeLine,
  requiresDestructiveConfirmation,
} from '../js/dev_mode_parsers.js';
import devEn from '../js/locales/dev_en.js';
import devVi from '../js/locales/dev_vi.js';
import enDict from '../js/locales/en.js';
import viDict from '../js/locales/vi.js';
import {
  DEFAULT_DEVELOPER_PREFS,
  loadDeveloperModePref,
  normalizeDeveloperPrefs,
  resolveDeveloperModeEnabled,
  saveDeveloperModePref,
} from '../js/standalone_prefs.js';

function createMemoryStorage() {
  const map = new Map();
  return {
    getItem: (k) => (map.has(k) ? map.get(k) : null),
    setItem: (k, v) => map.set(k, String(v)),
    removeItem: (k) => map.delete(k),
  };
}

test('Developer Mode defaults to OFF, persists to storage, and syncs with native desktop prefs', () => {
  const storage = createMemoryStorage();
  assert.equal(DEFAULT_DEVELOPER_PREFS.developerModeEnabled, false);
  assert.deepEqual(normalizeDeveloperPrefs(), { developerModeEnabled: false });
  assert.equal(loadDeveloperModePref(storage), false);
  assert.equal(resolveDeveloperModeEnabled({ storage }), false);

  saveDeveloperModePref(true, storage);
  assert.equal(loadDeveloperModePref(storage), true);
  assert.equal(resolveDeveloperModeEnabled({ storage }), true);

  // Explicit native desktop preference wins over stale localStorage value
  assert.equal(
    resolveDeveloperModeEnabled({ nativePrefs: { developerModeEnabled: false }, storage }),
    false
  );
  assert.equal(
    resolveDeveloperModeEnabled({ nativePrefs: { developerModeEnabled: true }, storage: createMemoryStorage() }),
    true
  );

  saveDeveloperModePref(false, storage);
  assert.equal(loadDeveloperModePref(storage), false);
});

test('Ctrl+Shift+D / Cmd+Shift+D shortcut toggles Dev Mode and auto-stops logcat + hides HUD on disable', () => {
  assert.equal(isDeveloperModeShortcut({ ctrlKey: true, shiftKey: true, altKey: false, code: 'KeyD', key: 'D' }), true);
  assert.equal(isDeveloperModeShortcut({ metaKey: true, shiftKey: true, altKey: false, code: 'KeyD', key: 'd' }), true);
  assert.equal(isDeveloperModeShortcut({ ctrlKey: true, shiftKey: false, altKey: false, code: 'KeyD', key: 'd' }), false);
  assert.equal(isDeveloperModeShortcut({ ctrlKey: true, shiftKey: true, altKey: true, code: 'KeyD', key: 'D' }), false);

  const events = [];
  let stopLogcatCalls = 0;
  const sm = createDeveloperModeStateMachine({
    initialEnabled: false,
    onToggle: (next) => events.push(next),
    onStopLogcat: () => { stopLogcatCalls++; },
  });

  // Default OFF blocks HUD and logcat
  assert.equal(sm.state.enabled, false);
  assert.equal(sm.setHudVisible(true), false);
  assert.equal(sm.setLogcatRunning(true), false);

  // Ignored while typing inside inputs
  assert.equal(
    sm.handleKeydown({ ctrlKey: true, shiftKey: true, altKey: false, code: 'KeyD' }, { isTyping: true }),
    false
  );
  assert.equal(sm.state.enabled, false);

  // Ctrl+Shift+D enables Dev Mode
  assert.equal(
    sm.handleKeydown({ ctrlKey: true, shiftKey: true, altKey: false, code: 'KeyD' }, { isTyping: false }),
    true
  );
  assert.equal(sm.state.enabled, true);
  assert.equal(sm.setHudVisible(true), true);
  assert.equal(sm.setLogcatRunning(true), true);

  // Cmd+Shift+D disables Dev Mode -> hides HUD & immediately stops active logcat stream
  assert.equal(
    sm.handleKeydown({ metaKey: true, shiftKey: true, altKey: false, code: 'KeyD' }, { isTyping: false }),
    true
  );
  assert.equal(sm.state.enabled, false);
  assert.equal(sm.state.hudVisible, false);
  assert.equal(sm.state.logcatRunning, false);
  assert.equal(stopLogcatCalls, 1);
  assert.deepEqual(events, [true, false]);
});

test('logcat threadtime parser and severity/keyword filters handle structured and header lines', () => {
  const warnLine = parseLogcatThreadtimeLine(
    '04-12 18:24:05.123  1420  1498 W ActivityManager: Slow launch: 52ms for com.demo'
  );
  assert.equal(warnLine.structured, true);
  assert.equal(warnLine.timestamp, '04-12 18:24:05.123');
  assert.equal(warnLine.pid, '1420');
  assert.equal(warnLine.tid, '1498');
  assert.equal(warnLine.level, 'W');
  assert.equal(warnLine.tag, 'ActivityManager');
  assert.equal(warnLine.message, 'Slow launch: 52ms for com.demo');

  const headerLine = parseLogcatThreadtimeLine('--------- beginning of main');
  assert.equal(headerLine.structured, false);
  assert.equal(headerLine.level, 'I');
  assert.equal(headerLine.message, '--------- beginning of main');

  assert.equal(matchesLogcatFilter(warnLine, { minLevel: 'V', query: '' }), true);
  assert.equal(matchesLogcatFilter(warnLine, { minLevel: 'W', query: 'com.demo' }), true);
  assert.equal(matchesLogcatFilter(warnLine, { minLevel: 'W', query: '1420' }), true);
  assert.equal(matchesLogcatFilter(warnLine, { minLevel: 'E', query: '' }), false);
  assert.equal(matchesLogcatFilter(warnLine, { minLevel: 'D', query: 'nonexistent' }), false);
});

test('ADB forward & reverse port list parser and dev server presets work accurately', () => {
  const fwdRaw = [
    'f8a92b11 tcp:9100 tcp:9100',
    'adb-R52X10 (2)._adb-tls-connect._tcp tcp:19878 localabstract:opaldesk_stream',
    'other-serial tcp:8080 tcp:8080',
  ].join('\n');

  const fwdForPrimary = parseAdbPortList(fwdRaw, 'forward', 'f8a92b11');
  assert.deepEqual(fwdForPrimary, [
    { direction: 'forward', serial: 'f8a92b11', source: 'tcp:9100', target: 'tcp:9100' },
  ]);

  const fwdAll = parseAdbPortList(fwdRaw, 'forward');
  assert.equal(fwdAll.length, 3);
  assert.equal(fwdAll[1].serial, 'adb-R52X10 (2)._adb-tls-connect._tcp');

  const revRaw = 'UsbFfs tcp:8081 tcp:8081\n(reverse) tcp:5173 tcp:5173\n';
  const revRules = parseAdbPortList(revRaw, 'reverse', 'f8a92b11');
  assert.deepEqual(revRules, [
    { direction: 'reverse', serial: 'f8a92b11', source: 'tcp:8081', target: 'tcp:8081' },
    { direction: 'reverse', serial: 'f8a92b11', source: 'tcp:5173', target: 'tcp:5173' },
  ]);

  const presetPorts = DEV_PORT_PRESETS.map((p) => p.port);
  assert.deepEqual(presetPorts, [8081, 5173, 3000, 8080, 9100]);
});

test('telemetry 60-sample ring buffer caps history, computes stats, and exports diagnostics', () => {
  const ring = createTelemetryRingBuffer(60);
  for (let i = 1; i <= 75; i++) {
    ring.push({
      ts: 1_700_000_000_000 + i * 1000,
      fps: 60 + (i % 5),
      bitrateKbps: i * 500,
      rttMs: 10 + (i % 10),
      droppedFrames: i,
      audioBufferMs: 24,
    });
  }

  const samples = ring.samples();
  assert.equal(samples.length, 60);
  assert.equal(samples[0].droppedFrames, 16);
  assert.equal(samples[59].droppedFrames, 75);

  const summary = ring.summary();
  assert.equal(summary.count, 60);
  assert.equal(summary.capacity, 60);
  assert.equal(summary.droppedFrames.latest, 75);
  assert.equal(summary.bitrateKbps.max, 37500);
  assert.equal(summary.audioBufferMs.avg, 24);

  const report = ring.toDiagnosticsText({
    mode: 'ZDesk Windows Desktop',
    device: 'Pixel 9',
    codec: 'HEVC',
    resolution: '1920x1080',
  });
  assert.match(report, /ZDesk Developer Telemetry Diagnostics/);
  assert.match(report, /Codec: HEVC/);
  assert.match(report, /Samples: 60\/60/);
  assert.match(report, /ts,fps,bitrateKbps,rttMs,droppedFrames,audioBufferMs/);
});

test('destructive action policy guards clear_data, uninstall, reboot, reset_display, and dangerous shell cmds', () => {
  for (const action of DESTRUCTIVE_DEV_ACTIONS) {
    assert.equal(requiresDestructiveConfirmation(action), true, `Expected ${action} to require confirmation`);
  }
  assert.equal(requiresDestructiveConfirmation('clear'), true);
  assert.equal(requiresDestructiveConfirmation('display_reset'), true);
  assert.equal(requiresDestructiveConfirmation('reboot'), true);
  assert.equal(requiresDestructiveConfirmation('pm clear com.example.app'), true);
  assert.equal(requiresDestructiveConfirmation('pm uninstall com.example.app'), true);
  assert.equal(requiresDestructiveConfirmation('wm size reset'), true);
  assert.equal(requiresDestructiveConfirmation('rm -rf /data/local/tmp/foo'), true);

  // Safe non-destructive operations should NOT trigger confirmation
  assert.equal(requiresDestructiveConfirmation('force_stop'), false);
  assert.equal(requiresDestructiveConfirmation('getprop ro.build.version.release'), false);
  assert.equal(requiresDestructiveConfirmation('dumpsys battery'), false);
  assert.equal(requiresDestructiveConfirmation('wm size && wm density'), false);
});

test('OpalDesktopBridge routes all 14 Developer Mode Tauri commands and zdesk://dev-logcat event', async () => {
  // Non-desktop browser fallback stays safe
  const webBridge = new OpalDesktopBridge({});
  assert.deepEqual(await webBridge.devListAdbDevices(), []);
  assert.equal((await webBridge.devLogcatStop()).running, false);

  const calls = [];
  const listeners = new Map();
  const fakeWin = {
    __TAURI__: {
      core: {
        async invoke(cmd, args) {
          calls.push({ cmd, args });
          if (cmd === 'dev_list_adb_devices' || cmd === 'dev_list_ports' || cmd === 'dev_list_packages') return [];
          return { ok: true };
        },
      },
      event: {
        async listen(name, cb) {
          listeners.set(name, cb);
          return () => listeners.delete(name);
        },
      },
    },
  };

  const bridge = new OpalDesktopBridge(fakeWin);
  await bridge.devListAdbDevices({ revealIp: false });
  await bridge.devLogcatStart({ serial: 'ser-1', minLevel: 'w' });
  await bridge.devLogcatStop();
  await bridge.devLogcatClear('ser-1');
  await bridge.devRunAdbShell('ser-1', 'getprop ro.product.model');
  await bridge.devListPorts('ser-1');
  await bridge.devAddPort({ serial: 'ser-1', direction: 'reverse', remoteOrLocal: 'tcp:8081', target: 'tcp:8081' });
  await bridge.devRemovePort({ serial: 'ser-1', direction: 'reverse', spec: 'tcp:8081' });
  await bridge.devOpenDeeplink('ser-1', 'myapp://home');
  await bridge.devForegroundActivity('ser-1');
  await bridge.devListPackages('ser-1', { thirdPartyOnly: true });
  await bridge.devPackageAction('ser-1', 'com.demo.app', 'force_stop');
  await bridge.devReadUiDebug('ser-1');
  await bridge.devSetUiDebug('ser-1', 'layout_bounds', 'true');

  const expectedCmds = [
    'dev_list_adb_devices',
    'dev_logcat_start',
    'dev_logcat_stop',
    'dev_logcat_clear',
    'dev_run_adb_shell',
    'dev_list_ports',
    'dev_add_port',
    'dev_remove_port',
    'dev_open_deeplink',
    'dev_foreground_activity',
    'dev_list_packages',
    'dev_package_action',
    'dev_read_ui_debug',
    'dev_set_ui_debug',
  ];
  assert.deepEqual(calls.map((c) => c.cmd), expectedCmds);
  assert.deepEqual(calls[0].args, { revealIp: false });
  assert.deepEqual(calls[1].args, { serial: 'ser-1', minLevel: 'W' });
  assert.deepEqual(calls[6].args, { serial: 'ser-1', direction: 'reverse', remoteOrLocal: 'tcp:8081', target: 'tcp:8081' });
  assert.deepEqual(calls[11].args, { serial: 'ser-1', packageName: 'com.demo.app', action: 'force_stop' });

  const received = [];
  const unlisten = await bridge.listenDevLogcat((payload) => received.push(payload));
  assert.equal(listeners.has('zdesk://dev-logcat'), true);
  listeners.get('zdesk://dev-logcat')({ payload: { kind: 'line', level: 'E', tag: 'Test' } });
  assert.equal(received.length, 1);
  assert.equal(received[0].tag, 'Test');
  unlisten();
  assert.equal(listeners.has('zdesk://dev-logcat'), false);
});

test('Developer Mode EN/VI i18n parity, zero CJK, and hidden-by-default index.html anchors', () => {
  const enKeys = Object.keys(devEn).sort();
  const viKeys = Object.keys(devVi).sort();
  assert.deepEqual(viKeys, enKeys, 'dev_vi.js and dev_en.js must have 100% key parity');
  assert.ok(enKeys.length >= 90, 'Expected full Developer Mode i18n coverage');

  const cjkRe = /[\u4e00-\u9fff]/;
  const placeholders = (str) => [...new Set(str.match(/\{[a-zA-Z0-9_]+\}/g) || [])].sort();

  for (const key of enKeys) {
    assert.equal(enDict[key], devEn[key], `en.js must export ${key}`);
    assert.equal(viDict[key], devVi[key], `vi.js must export ${key}`);
    assert.equal(cjkRe.test(devEn[key]), false, `Unexpected CJK in dev_en.js[${key}]`);
    assert.equal(cjkRe.test(devVi[key]), false, `Unexpected CJK in dev_vi.js[${key}]`);
    assert.deepEqual(placeholders(devVi[key]), placeholders(devEn[key]), `Placeholder mismatch on ${key}`);
  }

  const html = readFileSync(new URL('../index.html', import.meta.url), 'utf8');
  assert.match(html, /id="tabDevBtn"[^>]*hidden/);
  assert.match(html, /id="paneDev"[^>]*hidden/);
  assert.match(html, /id="tbDevHudBtn"[^>]*hidden/);
  assert.match(html, /id="devHudOverlay"[^>]*hidden/);
  assert.match(html, /id="devStageDrawerOverlay"[^>]*hidden/);
  assert.match(html, /id="devConfirmModalOverlay"[^>]*hidden/);
  assert.match(html, /id="devModeToggleCheck"/);
});
