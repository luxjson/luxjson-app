import test from 'node:test';
import assert from 'node:assert/strict';
import { shouldClearSessionAfterUnauthorized } from '../lib/authPolicy.js';

test('failed admin and community login attempts do not clear saved sessions', () => {
  assert.equal(shouldClearSessionAfterUnauthorized(401, '/auth/login'), false);
  assert.equal(shouldClearSessionAfterUnauthorized(401, '/community/auth/login'), false);
  assert.equal(shouldClearSessionAfterUnauthorized(401, '/community/auth/login?source=settings'), false);
});

test('unauthorized protected requests still clear invalid sessions', () => {
  assert.equal(shouldClearSessionAfterUnauthorized(401, '/community/auth/me'), true);
  assert.equal(shouldClearSessionAfterUnauthorized(401, '/blog/posts'), true);
  assert.equal(shouldClearSessionAfterUnauthorized(403, '/community/auth/me', 'ADMIN_REQUIRED'), false);
  assert.equal(shouldClearSessionAfterUnauthorized(403, '/community/admin/posts', 'ADMIN_REQUIRED'), false);
  assert.equal(shouldClearSessionAfterUnauthorized(403, '/admin/posts', 'ADMIN_REQUIRED'), true);
  assert.equal(shouldClearSessionAfterUnauthorized(403, '/admin/posts', 'FORBIDDEN'), false);
  assert.equal(shouldClearSessionAfterUnauthorized(500, '/community/auth/me'), false);
});
