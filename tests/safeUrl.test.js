import test from 'node:test';
import assert from 'node:assert/strict';
import { normalizeExternalUrl, resolveImageUrl } from '../lib/safeUrl.js';

test('external links are normalized to safe HTTPS URLs', () => {
  assert.equal(normalizeExternalUrl('github.com/luxjson'), 'https://github.com/luxjson');
  assert.equal(normalizeExternalUrl('https://api.luxjson.is-a.dev/docs'), 'https://api.luxjson.is-a.dev/docs');
  assert.equal(normalizeExternalUrl('http://example.com'), null);
  assert.equal(normalizeExternalUrl('javascript:alert(1)'), null);
  assert.equal(normalizeExternalUrl('file:///etc/passwd'), null);
  assert.equal(normalizeExternalUrl('//example.com'), null);
  assert.equal(normalizeExternalUrl('https://user:pass@example.com'), null);
  assert.equal(normalizeExternalUrl('https://example.com\n.evil'), null);
  assert.equal(normalizeExternalUrl(null), null);
});

test('blog image paths resolve against the public site origin', () => {
  assert.equal(resolveImageUrl('/images/cover.png'), 'https://luxjson.is-a.dev/images/cover.png');
  assert.equal(resolveImageUrl('images/cover.png'), 'https://luxjson.is-a.dev/images/cover.png');
  assert.equal(resolveImageUrl('https://cdn.example.com/cover.png'), 'https://cdn.example.com/cover.png');
  assert.equal(resolveImageUrl('//cdn.example.com/cover.png'), null);
  assert.equal(resolveImageUrl('http://cdn.example.com/cover.png'), null);
  assert.equal(resolveImageUrl('javascript:alert(1)'), null);
  assert.equal(resolveImageUrl('https://user:pass@example.com/cover.png'), null);
  assert.equal(resolveImageUrl(''), null);
  assert.equal(resolveImageUrl(undefined), null);
});
