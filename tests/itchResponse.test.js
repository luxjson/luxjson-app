import test from 'node:test';
import assert from 'node:assert/strict';
import {
  normalizeItchGames,
  normalizeItchOwnedKeys,
  normalizeItchProfile,
} from '../lib/itchResponse.js';

test('itch.io games endpoint returns its documented games array', () => {
  const games = [{ id: 10, title: 'Game' }];
  assert.deepEqual(normalizeItchGames({ games }), games);
  assert.deepEqual(normalizeItchGames({}), []);
});

test('itch.io owned-keys endpoint reads the documented owned_keys field', () => {
  const ownedKeys = [{ id: 11, game_id: 10 }];
  assert.deepEqual(normalizeItchOwnedKeys({ owned_keys: ownedKeys }), ownedKeys);
  assert.deepEqual(normalizeItchOwnedKeys({ owned: ownedKeys }), ownedKeys);
  assert.deepEqual(normalizeItchOwnedKeys({ owned_games: ownedKeys }), ownedKeys);
  assert.deepEqual(normalizeItchOwnedKeys({ games: ownedKeys }), ownedKeys);
  assert.deepEqual(normalizeItchOwnedKeys({}), []);
});

test('itch.io profile parser returns only a valid user object', () => {
  const user = { id: 1, username: 'luxjson' };
  assert.deepEqual(normalizeItchProfile({ user }), user);
  assert.equal(normalizeItchProfile({ user: null }), null);
  assert.equal(normalizeItchProfile({}), null);
});
