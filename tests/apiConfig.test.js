import test from 'node:test';
import assert from 'node:assert/strict';
import { resolveApiBaseUrl } from '../lib/apiConfig.js';

test('production API URL is pinned to the official HTTPS origin', () => {
  assert.equal(
    resolveApiBaseUrl('https://api.luxjson.is-a.dev/api', false),
    'https://api.luxjson.is-a.dev/api',
  );
  assert.equal(
    resolveApiBaseUrl('https://attacker.example/api', false),
    'https://api.luxjson.is-a.dev/api',
  );
  assert.equal(
    resolveApiBaseUrl('http://api.luxjson.is-a.dev/api', false),
    'https://api.luxjson.is-a.dev/api',
  );
});

test('development accepts only local HTTP API hosts', () => {
  assert.equal(resolveApiBaseUrl('http://localhost:5000/api', true), 'http://localhost:5000/api');
  assert.equal(resolveApiBaseUrl('http://10.0.2.2:5000/api', true), 'http://10.0.2.2:5000/api');
  assert.equal(resolveApiBaseUrl('http://192.168.1.2:5000/api', true), 'https://api.luxjson.is-a.dev/api');
  assert.equal(resolveApiBaseUrl('https://attacker.example/api', true), 'https://api.luxjson.is-a.dev/api');
});

test('rejects malformed or credential-bearing API URLs', () => {
  assert.equal(resolveApiBaseUrl('not a URL', true), 'https://api.luxjson.is-a.dev/api');
  assert.equal(resolveApiBaseUrl('https://user:pass@api.luxjson.is-a.dev/api', false), 'https://api.luxjson.is-a.dev/api');
  assert.equal(resolveApiBaseUrl('https://api.luxjson.is-a.dev/api?token=secret', false), 'https://api.luxjson.is-a.dev/api');
  assert.equal(resolveApiBaseUrl('https://api.luxjson.is-a.dev/', false), 'https://api.luxjson.is-a.dev/api');
});
