import test from 'node:test';
import assert from 'node:assert/strict';
import {
  getModalAnimationType,
  shouldAnimateMotion,
} from '../lib/motion.js';

test('motion is enabled only when app and operating-system preferences allow it', () => {
  assert.equal(shouldAnimateMotion(true, false), true);
  assert.equal(shouldAnimateMotion(false, false), false);
  assert.equal(shouldAnimateMotion(true, true), false);
  assert.equal(shouldAnimateMotion(true, null), false);
  assert.equal(shouldAnimateMotion(true, false, false), false);
  assert.equal(shouldAnimateMotion(true, false, true), true);
});

test('modal transitions are disabled until system preference is known', () => {
  assert.equal(getModalAnimationType(true, null, 'slide'), 'none');
  assert.equal(getModalAnimationType(true, true, 'slide'), 'none');
  assert.equal(getModalAnimationType(false, false, 'slide'), 'none');
  assert.equal(getModalAnimationType(true, false, 'slide'), 'slide');
  assert.equal(getModalAnimationType(true, false, 'fade'), 'fade');
  assert.equal(getModalAnimationType(true, false, 'slide', false), 'none');
  assert.equal(getModalAnimationType(true, false, 'slide', true), 'slide');
});
