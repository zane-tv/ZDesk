import test from 'node:test';
import assert from 'node:assert/strict';

import {
  extractOtpCode,
  filterDisplayActions,
  createNotificationStore,
  formatCallDuration,
  sanitizeDialNumber,
  callSessionKey,
  shouldShowCallHud,
  resolveHandoffInfo,
  OTP_FRESHNESS_WINDOW_MS,
} from '../js/companion_core.js';

test('extractOtpCode extracts 6-digit verification codes in Vietnamese & English and ignores years', () => {
  assert.equal(extractOtpCode('Ngân hàng', 'Mã xác thực OTP của bạn là 593821, có hiệu lực 5 phút'), '593821');
  assert.equal(extractOtpCode('Login Code', '2026 verification code: 7419'), '7419');
  assert.equal(extractOtpCode('Lịch họp', 'Cuộc họp đánh giá dự án năm 2026'), '');
});

test('notification store handles snapshot/posted/removed, action filtering & OTP freshness', () => {
  const store = createNotificationStore();
  const baseNow = 1_700_000_000_000;

  store.applyEvent({
    action: 'snapshot',
    items: [
      { key: 'k1', pkg: 'com.a', appLabel: 'A', title: 'Old', text: 'Hi', postTimeMs: baseNow - 5000, actions: [{ index: 0, label: '  ' }, { index: 1, label: 'Đã đọc' }] },
    ],
  }, baseNow);
  assert.equal(store.getItems().length, 1);
  assert.deepEqual(store.getItems()[0].actions, [{ index: 1, label: 'Đã đọc' }]);

  const res = store.applyEvent({
    action: 'posted',
    items: [
      { key: 'k2', pkg: 'com.sms', appLabel: 'Messages', title: 'Security', text: 'Mã xác nhận 882716', postTimeMs: baseNow },
    ],
  }, baseNow);
  assert.equal(res.added.length, 1);
  assert.equal(store.getLatestOtp(baseNow + 1000)?.code, '882716');
  assert.equal(store.getLatestOtp(baseNow + OTP_FRESHNESS_WINDOW_MS + 1), null);

  store.applyEvent({ action: 'removed', key: 'k1' }, baseNow + 2000);
  assert.deepEqual(store.getItems().map((x) => x.key), ['k2']);
  assert.deepEqual(filterDisplayActions([{ index: 2, label: ' Mark as read ' }]), [{ index: 2, label: 'Mark as read' }]);
});

test('call HUD session key & temporary dismiss semantics', () => {
  const callA = { state: 'ringing', number: '0901234567', startedAtMs: 0 };
  const keyA = callSessionKey(callA);
  assert.equal(shouldShowCallHud(callA, ''), true);
  assert.equal(shouldShowCallHud(callA, keyA), false);

  const callB = { state: 'ringing', number: '0912345678', startedAtMs: 0 };
  assert.equal(shouldShowCallHud(callB, keyA), true);
  assert.equal(shouldShowCallHud({ state: 'idle' }, ''), false);

  assert.equal(formatCallDuration(10_000, 75_000), '01:05');
  assert.equal(formatCallDuration(10_000, 3_675_000), '01:01:05');
  assert.equal(sanitizeDialNumber('+84 (90) 1234-567 ext!'), '+84901234-567');
  assert.deepEqual(
    resolveHandoffInfo({ foregroundApp: 'com.zing.zalo', foregroundAppLabel: 'Zalo' }),
    { pkg: 'com.zing.zalo', label: 'Zalo', canPopout: true }
  );
});
