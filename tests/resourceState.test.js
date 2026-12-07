import test from 'node:test';
import assert from 'node:assert/strict';
import { getBlogPostFailureState } from '../lib/resourceState.js';

test('blog detail treats only a real HTTP 404 as a missing post', () => {
  assert.equal(getBlogPostFailureState({ response: { status: 404 } }), 'not-found');
  assert.equal(getBlogPostFailureState({ response: { status: 500 } }), 'unavailable');
  assert.equal(getBlogPostFailureState({ response: { status: 503 } }), 'unavailable');
  assert.equal(getBlogPostFailureState({ code: 'ECONNABORTED' }), 'unavailable');
  assert.equal(getBlogPostFailureState(new Error('Network Error')), 'unavailable');
});
