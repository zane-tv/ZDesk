import test from 'node:test';
import assert from 'node:assert/strict';

import enDict from '../js/locales/en.js';
import viDict from '../js/locales/vi.js';
import {
  LANG_EN,
  LANG_SYSTEM,
  LANG_VI,
  normalizeLanguagePref,
  resolveLocale,
  formatMessage,
  t,
  getLanguagePref,
  setLanguagePref,
  getActiveLocale,
  onLocaleChange,
  getSmsRejectTemplates,
} from '../js/i18n.js';

test('normalizeLanguagePref sanitizes explicit and invalid inputs deterministically', () => {
  assert.equal(normalizeLanguagePref(''), LANG_SYSTEM);
  assert.equal(normalizeLanguagePref(null), LANG_SYSTEM);
  assert.equal(normalizeLanguagePref('system'), LANG_SYSTEM);
  assert.equal(normalizeLanguagePref('fr-FR'), LANG_SYSTEM);
  assert.equal(normalizeLanguagePref('zh-CN'), LANG_SYSTEM);

  assert.equal(normalizeLanguagePref('vi'), LANG_VI);
  assert.equal(normalizeLanguagePref('vi-VN'), LANG_VI);
  assert.equal(normalizeLanguagePref('vi_vn'), LANG_VI);
  assert.equal(normalizeLanguagePref('VI-vn'), LANG_VI);

  assert.equal(normalizeLanguagePref('en'), LANG_EN);
  assert.equal(normalizeLanguagePref('EN-US'), LANG_EN);
  assert.equal(normalizeLanguagePref('en_GB'), LANG_EN);
});

test('resolveLocale resolves system and manual overrides for English and Vietnamese', () => {
  // Explicit overrides ignore system languages
  assert.equal(resolveLocale('vi', ['en-US']), LANG_VI);
  assert.equal(resolveLocale('en', ['vi-VN']), LANG_EN);

  // System mode: any vi* tag resolves to vi
  assert.equal(resolveLocale('system', ['vi']), LANG_VI);
  assert.equal(resolveLocale('system', ['vi-VN']), LANG_VI);
  assert.equal(resolveLocale('system', ['vi_VN']), LANG_VI);
  assert.equal(resolveLocale('system', ['en-US', 'vi-VN']), LANG_VI);

  // System mode: non-Vietnamese or empty resolves to en
  assert.equal(resolveLocale('system', ['en-US']), LANG_EN);
  assert.equal(resolveLocale('system', ['ja-JP']), LANG_EN);
  assert.equal(resolveLocale('system', ['de-DE', 'fr-FR']), LANG_EN);
  assert.equal(resolveLocale('system', []), LANG_EN);
});

test('formatMessage interpolates named placeholders and preserves missing keys', () => {
  assert.equal(formatMessage('Connected to {name} ({count})', { name: 'Pixel', count: 3 }), 'Connected to Pixel (3)');
  assert.equal(formatMessage('Missing {unknown} stays intact', { name: 'A' }), 'Missing {unknown} stays intact');
  assert.equal(formatMessage('Plain text', null), 'Plain text');
});

test('t translates keys in English and Vietnamese, falls back to key if unknown, and notifies listeners', () => {
  const events = [];
  const unsub = onLocaleChange((locale, pref) => events.push({ locale, pref }));

  setLanguagePref('en', { persist: false });
  assert.equal(getLanguagePref(), LANG_EN);
  assert.equal(getActiveLocale(), LANG_EN);
  assert.equal(t('tabs.cast'), 'Wireless / USB Cast');
  assert.equal(t('nonexistent.key.xyz'), 'nonexistent.key.xyz');

  setLanguagePref('vi', { persist: false });
  assert.equal(getLanguagePref(), LANG_VI);
  assert.equal(getActiveLocale(), LANG_VI);
  assert.equal(t('tabs.cast'), 'Truyền không dây / USB');
  assert.equal(t('cast.connectedToast', { name: 'OPPO Find X5 Pro' }), 'Đã kết nối tới OPPO Find X5 Pro');

  assert.equal(events.length >= 1, true);
  assert.deepEqual(events[events.length - 1], { locale: LANG_VI, pref: LANG_VI });
  unsub();

  // Reset to English default for downstream tests
  setLanguagePref('system', { persist: false, systemLanguages: ['en-US'] });
  assert.equal(getActiveLocale(), LANG_EN);
});

test('getSmsRejectTemplates returns localized non-empty templates for en and vi', () => {
  const enTemplates = getSmsRejectTemplates('en');
  const viTemplates = getSmsRejectTemplates('vi');
  assert.equal(enTemplates.length, 3);
  assert.equal(viTemplates.length, 3);
  assert.notEqual(enTemplates[0], viTemplates[0]);
});

test('en.js and vi.js have 100% key parity, placeholder parity, non-empty values, and zero CJK', () => {
  const enKeys = Object.keys(enDict).sort();
  const viKeys = Object.keys(viDict).sort();

  const missingInVi = enKeys.filter((k) => !Object.prototype.hasOwnProperty.call(viDict, k));
  const missingInEn = viKeys.filter((k) => !Object.prototype.hasOwnProperty.call(enDict, k));

  assert.deepEqual(missingInVi, [], `Keys missing in vi.js: ${missingInVi.join(', ')}`);
  assert.deepEqual(missingInEn, [], `Keys missing in en.js: ${missingInEn.join(', ')}`);
  assert.equal(enKeys.length, viKeys.length);
  assert.ok(enKeys.length > 200, 'Expected comprehensive locale dictionary');

  const cjkRe = /[\u4e00-\u9fff]/;
  const placeholderSet = (str) => [...new Set((str.match(/\{[a-zA-Z0-9_]+\}/g) || []))].sort();

  for (const key of enKeys) {
    assert.equal(typeof enDict[key], 'string', `en.js[${key}] must be string`);
    assert.equal(typeof viDict[key], 'string', `vi.js[${key}] must be string`);
    assert.ok(enDict[key].trim().length > 0, `en.js[${key}] must be non-empty`);
    assert.ok(viDict[key].trim().length > 0, `vi.js[${key}] must be non-empty`);
    assert.equal(cjkRe.test(enDict[key]), false, `Unexpected CJK in en.js[${key}]`);
    assert.equal(cjkRe.test(viDict[key]), false, `Unexpected CJK in vi.js[${key}]`);
    assert.deepEqual(
      placeholderSet(viDict[key]),
      placeholderSet(enDict[key]),
      `Placeholder mismatch for key ${key}`
    );
  }
});
