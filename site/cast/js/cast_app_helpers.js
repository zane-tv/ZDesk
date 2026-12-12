/**
 * URL parameter parsing, toast notification island, and clipboard copy helpers
 * extracted from `app.js` to keep modules modular and concise.
 */

import { loadSavedDevices } from './cast_storage.js';
import { t } from './i18n.js';
import { startActivationConnection } from './lan_activation_controller.js';
import { SESSION_ROLE_STANDALONE_APP } from './protocol.js';
import { getProfileBadgeText } from './standalone_pip_window.js';

const $ = (id) => document.getElementById(id);

export function applyAppUrlParams(app) {
  const url = new URL(window.location.href);
  const params = url.searchParams;
  const hashParams = new URLSearchParams(url.hash.replace(/^#/, ''));
  const mode = params.get('mode') || '';
  const host = params.get('host') || '';
  const port = params.get('port') || params.get('castPort') || '';
  const actPort = params.get('actPort') || '';
  const transport = params.get('transport') || '';
  const role = params.get('role') || '';
  const pkg = params.get('pkg') || '';
  const cls = params.get('cls') || '';
  const appLabel = params.get('appLabel') || '';
  const userId = Math.max(0, Math.round(Number(params.get('userId') || 0)));
  const profileType = params.get('profileType') || '';
  const deviceKey = params.get('deviceKey') || '';
  const deviceName = params.get('deviceName') || '';
  const pin = params.get('pin') || '';
  const fp = params.get('fp') || '';
  const sessionCode = hashParams.get('code') || '';
  if (fp) app.explicitCertPin = fp;
  if (sessionCode) {
    try { url.hash = ''; window.history.replaceState(null, '', url.toString()); } catch {}
  }

  if (host) {
    $('castHostInput').value = host;
    $('actHostInput').value = host;
  } else {
    const recent = (app.desktop.enabled && app.desktop.trustedDevices[0]) || loadSavedDevices()[0];
    if (recent) {
      $('castHostInput').value = recent.host;
      $('castPortInput').value = String(recent.port || 19878);
      $('actHostInput').value = recent.host;
    }
  }
  if (port) $('castPortInput').value = port;
  if (actPort) $('actPortInput').value = actPort;
  if (sessionCode) $('actCodeInput').value = sessionCode;
  if (transport === 'usb') app.selectTransportMode('usb');

  if (role === SESSION_ROLE_STANDALONE_APP && pkg) {
    app.sessionRole = SESSION_ROLE_STANDALONE_APP;
    app.standaloneAppPkg = pkg;
    app.standaloneAppCls = cls;
    app.standaloneAppUserId = userId;
    app.standaloneAppProfileType = profileType;
    app.standaloneAppLabel = appLabel || pkg;
    app.standaloneDeviceKey = deviceKey;
    app.standaloneDeviceName = deviceName;
    const appKey = userId > 0 ? `${pkg}#u${userId}` : pkg;
    const profileBadge = getProfileBadgeText(userId, profileType);
    const titleDisplay = profileBadge && !app.standaloneAppLabel.includes(profileBadge)
      ? `${app.standaloneAppLabel} (${profileBadge})`
      : app.standaloneAppLabel;
    document.title = `ZDesk · ${titleDisplay}`;
    const preset = params.get('preset') || '';
    const dpiParam = Number(params.get('dpi') || 0);
    const compatParam = params.get('compat') === '1';
    if (preset || dpiParam > 0 || compatParam) {
      const patch = {};
      if (preset) patch.preferredPreset = preset;
      if (dpiParam > 0) patch.customDpi = dpiParam;
      if (compatParam) patch.compatibilityResolution = true;
      app.standalone.prefsStore.updatePref(deviceKey, appKey, patch);
    }
    app.standalone.applyInitialStandalonePin(pin === '1');
    app.standalone.syncStandaloneToolbarPrefsUi();
    if (host) { setTimeout(() => app.startCastConnection(), 200); return; }
  }
  if (mode === 'activate') {
    app.selectLobbyTab('activate');
    if (host && sessionCode) setTimeout(() => startActivationConnection(app), 250);
  }
}

export function showAppToast(app, text, actionLabelOrOpts = '', actionFn = null) {
  let actionLabel = '';
  let resolvedFn = actionFn;
  if (actionLabelOrOpts && typeof actionLabelOrOpts === 'object') {
    actionLabel = String(actionLabelOrOpts.actionText || actionLabelOrOpts.actionLabel || '');
    resolvedFn = typeof actionLabelOrOpts.actionFn === 'function' ? actionLabelOrOpts.actionFn : null;
  } else {
    actionLabel = String(actionLabelOrOpts || '');
  }
  $('toastText').textContent = text;
  const btn = $('toastActionBtn');
  app.toastActionFn = resolvedFn;
  if (actionLabel && resolvedFn) { btn.textContent = actionLabel; btn.hidden = false; }
  else { btn.hidden = true; }
  $('toastIsland').hidden = false;
  clearTimeout(app.toastTimer);
  app.toastTimer = setTimeout(() => { $('toastIsland').hidden = true; }, actionLabel ? 6500 : 3200);
}

export function copyAppText(app, text, successMsg) {
  if (!text) return;
  if (app.desktop?.enabled && typeof app.desktop.writeClipboardText === 'function') {
    app.desktop.writeClipboardText(text).then(
      (ok) => {
        if (ok) {
          app.showToast(successMsg);
        } else {
          navigator.clipboard?.writeText(text).then(
            () => app.showToast(successMsg),
            () => app.showToast(t('cast.clipboardWriteRestricted'))
          );
        }
      },
      () => {
        navigator.clipboard?.writeText(text).then(
          () => app.showToast(successMsg),
          () => app.showToast(t('cast.clipboardWriteRestricted'))
        );
      }
    );
    return;
  }
  navigator.clipboard?.writeText(text).then(
    () => app.showToast(successMsg),
    () => app.showToast(t('cast.clipboardWriteRestricted'))
  );
}
