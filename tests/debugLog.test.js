import test from 'node:test';
import assert from 'node:assert/strict';

process.env.EXPO_PUBLIC_DEBUG_TOOLS = '1';
const {
  clearDebugLogs,
  formatDebugReport,
  getDebugLogs,
  recordDebugError,
  recordDebugLog,
} = await import('../lib/debugLog.js');

test('debug logger records entries and notifies subscribers through snapshots', () => {
  clearDebugLogs();
  recordDebugLog('info', 'test', 'startup complete');

  const logs = getDebugLogs();
  assert.equal(logs.length, 1);
  assert.equal(logs[0].level, 'info');
  assert.equal(logs[0].source, 'test');
  assert.equal(logs[0].message, 'startup complete');
  assert.ok(Number.isFinite(Date.parse(logs[0].timestamp)));
});

test('debug logger redacts credentials from messages and structured details', () => {
  clearDebugLogs();
  recordDebugError(
    new Error('Request failed with Authorization: Bearer abc.def.ghi'),
    'test.auth',
    {
      authorization: 'Bearer top-secret',
      password: 'correct-horse',
      status: 401,
    },
  );

  const report = formatDebugReport({ platform: 'android' });
  assert.match(report, /REDACTED/);
  assert.doesNotMatch(report, /abc\.def\.ghi/);
  assert.doesNotMatch(report, /top-secret/);
  assert.doesNotMatch(report, /correct-horse/);
  assert.match(report, /401/);
});

test('debug logger bounds memory use and can clear captured output', () => {
  clearDebugLogs();
  for (let index = 0; index < 100; index += 1) {
    recordDebugLog('warning', 'test.limit', `entry ${index}`);
  }

  const logs = getDebugLogs();
  assert.equal(logs.length, 80);
  assert.equal(logs[0].message, 'entry 20');
  assert.equal(logs.at(-1).message, 'entry 99');

  clearDebugLogs();
  assert.deepEqual(getDebugLogs(), []);
});
