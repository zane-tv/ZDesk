/**
 * Diagnostics log filtering, feedback badge resolution, and submit guard helpers.
 * Aligned with Android DiagnosticsLogTab / FeedbackTrackingSection & macOS DiagnosticsLogView.
 */

import { t } from './i18n.js';

export const GITHUB_ISSUES_URL = 'https://github.com/zane-tv/ZDesk/issues';
export const MAX_DAILY_REPORTS = 5;
export const MAX_WEB_LOCAL_LOGS = 600;

export function normalizeFeedbackKind(raw) {
  return String(raw || '').trim().toLowerCase() === 'feature' ? 'feature' : 'bug';
}

export function normalizeShortCode(raw) {
  const cleaned = String(raw || '')
    .trim()
    .replace(/^#/, '')
    .toUpperCase();
  return /^[0-9A-F]{8}$/.test(cleaned) ? cleaned : '';
}

export function extractSemver(raw) {
  let candidate = String(raw || '').trim();
  if (!candidate) return '';
  const atIdx = candidate.lastIndexOf('@');
  if (atIdx >= 0 && atIdx + 1 < candidate.length) {
    candidate = candidate.slice(atIdx + 1);
  }
  const plusIdx = candidate.indexOf('+');
  if (plusIdx >= 0) {
    candidate = candidate.slice(0, plusIdx);
  }
  candidate = candidate.replace(/^[vV]/, '').trim();
  return /^\d+\.\d+(?:\.\d+)?(?:-[0-9A-Za-z.-]+)?$/.test(candidate) ? candidate : '';
}

function parseSemverParts(version) {
  const clean = extractSemver(version) || String(version || '').replace(/^[vV]/, '').trim();
  const [core, pre = ''] = clean.split('-', 2);
  const nums = core.split('.').map((p) => parseInt(p, 10) || 0);
  return { nums, pre };
}

export function compareSemver(lhs, rhs) {
  const l = parseSemverParts(lhs);
  const r = parseSemverParts(rhs);
  const len = Math.max(l.nums.length, r.nums.length);
  for (let i = 0; i < len; i++) {
    const a = l.nums[i] || 0;
    const b = r.nums[i] || 0;
    if (a !== b) return a < b ? -1 : 1;
  }
  if (Boolean(l.pre) !== Boolean(r.pre)) {
    return l.pre ? -1 : 1;
  }
  if (l.pre === r.pre) return 0;
  return l.pre < r.pre ? -1 : 1;
}

export function resolveFeedbackBadge(record, currentVersion = '') {
  const kind = normalizeFeedbackKind(record?.kind);
  const status = String(record?.status || 'open').trim().toLowerCase();
  const fixedVer = extractSemver(record?.fixedVersion);
  const curVer = extractSemver(currentVersion);
  const isNewer = Boolean(fixedVer && curVer && compareSemver(fixedVer, curVer) > 0);

  if (kind === 'feature') {
    switch (status) {
      case 'fixed_pending_release':
        return { label: t('diag.badgeFeaturePlanned'), tone: 'warn', hint: t('diag.badgeFeaturePlannedHint') };
      case 'fixed_in_version':
        return isNewer
          ? {
              label: t('diag.badgeFeatureShippedVer', { ver: fixedVer }),
              tone: 'ok',
              hint: t('diag.badgeFeatureShippedHint', { cur: curVer, ver: fixedVer }),
            }
          : {
              label: fixedVer ? t('diag.badgeFeatureShippedVer', { ver: fixedVer }) : t('diag.badgeFeatureShipped'),
              tone: 'ok',
              hint: '',
            };
      case 'resolved':
        return { label: t('diag.badgeFeatureAccepted'), tone: 'ok', hint: '' };
      case 'ignored':
        return { label: t('diag.badgeFeatureDeclined'), tone: 'muted', hint: '' };
      default:
        return { label: t('diag.badgeFeatureReviewing'), tone: 'info', hint: '' };
    }
  }

  switch (status) {
    case 'fixed_pending_release':
      return { label: t('diag.badgeBugPending'), tone: 'warn', hint: t('diag.badgeBugPendingHint') };
    case 'fixed_in_version':
      return isNewer
        ? {
            label: t('diag.badgeBugFixedInVer', { ver: fixedVer }),
            tone: 'ok',
            hint: t('diag.badgeBugFixedHint', { cur: curVer, ver: fixedVer }),
          }
        : {
            label: fixedVer ? t('diag.badgeBugFixedVer', { ver: fixedVer }) : t('diag.badgeBugFixed'),
            tone: 'ok',
            hint: '',
          };
    case 'resolved':
      return { label: t('diag.badgeBugResolved'), tone: 'ok', hint: '' };
    case 'ignored':
      return { label: t('diag.badgeBugArchived'), tone: 'muted', hint: '' };
    default:
      return { label: t('diag.badgeBugInvestigating'), tone: 'info', hint: '' };
  }
}

export function filterLogEntries(entries, { warningsOnly = false, query = '', newestFirst = true } = {}) {
  const q = String(query || '').trim().toLowerCase();
  const filtered = (Array.isArray(entries) ? entries : []).filter((entry) => {
    if (!entry) return false;
    const lvl = String(entry.level || 'I').toUpperCase();
    if (warningsOnly && lvl !== 'W' && lvl !== 'E') {
      return false;
    }
    if (q) {
      const hay = `${entry.tag || ''} ${entry.message || ''} ${lvl}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  if (newestFirst) {
    return [...filtered].reverse();
  }
  return filtered;
}

export function formatLogTime(timestampMs) {
  const n = Number(timestampMs) || 0;
  if (n <= 0) return '--:--:--';
  const d = new Date(n);
  const hh = String(d.getHours()).padStart(2, '0');
  const mm = String(d.getMinutes()).padStart(2, '0');
  const ss = String(d.getSeconds()).padStart(2, '0');
  const ms = String(d.getMilliseconds()).padStart(3, '0');
  return `${hh}:${mm}:${ss}.${ms}`;
}

export function formatFeedbackTime(timestampMs) {
  const n = Number(timestampMs) || 0;
  if (n <= 0) return '';
  const d = new Date(n);
  const mo = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  const hh = String(d.getHours()).padStart(2, '0');
  const mm = String(d.getMinutes()).padStart(2, '0');
  return `${mo}-${day} ${hh}:${mm}`;
}

export function isFeedbackSubmitAllowed({
  submitting = false,
  quotaExhausted = false,
  sentryConfigured = false,
  lastUploadSucceeded = false,
  currentDescription = '',
  lastSubmittedDescription = null,
  currentKind = 'bug',
  lastSubmittedKind = null,
} = {}) {
  if (submitting || quotaExhausted || !sentryConfigured) return false;
  if (
    lastUploadSucceeded &&
    lastSubmittedDescription !== null &&
    String(currentDescription).trim() === String(lastSubmittedDescription).trim() &&
    (lastSubmittedKind === null || normalizeFeedbackKind(currentKind) === normalizeFeedbackKind(lastSubmittedKind))
  ) {
    return false;
  }
  return true;
}

export function buildWebDiagnosticReport(entries, meta = {}) {
  const lines = [
    '========== ZDesk Cast Web Client Diagnostic Report ==========',
    `GeneratedAt: ${new Date().toISOString()}`,
    `UserAgent: ${meta.userAgent || (typeof navigator !== 'undefined' ? navigator.userAgent : 'unknown')}`,
    `LogsCaptured: ${Array.isArray(entries) ? entries.length : 0}`,
    '===========================================================',
    '',
  ];
  for (const e of entries || []) {
    lines.push(`[${formatLogTime(e.timestampMs)}] [${e.level || 'I'}] [${e.tag || 'Web'}] ${e.message || ''}`);
  }
  return lines.join('\n');
}
