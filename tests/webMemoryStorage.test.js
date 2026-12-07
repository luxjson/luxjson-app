import test from 'node:test';
import assert from 'node:assert/strict';
import {
  getMemoryValue,
  removeMemoryValue,
  setMemoryValue,
} from '../lib/webMemoryStorage.js';

test('web memory storage keeps credentials only for the current runtime', () => {
  const key = 'itch-api-key';

  removeMemoryValue(key);
  assert.equal(getMemoryValue(key), null);

  setMemoryValue(key, 'itch-secret-token');
  assert.equal(getMemoryValue(key), 'itch-secret-token');

  removeMemoryValue(key);
  assert.equal(getMemoryValue(key), null);
});

test('web memory storage normalizes values and does not persist across module reloads', async () => {
  const key = 'itch-api-key';
  setMemoryValue(key, 12345);
  assert.equal(getMemoryValue(key), '12345');

  const fresh = await import('../lib/webMemoryStorage.js?fresh=1');
  assert.equal(fresh.getMemoryValue(key), null);

  removeMemoryValue(key);
});
