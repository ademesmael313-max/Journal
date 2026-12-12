'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const { validate } = require('./validation');
const sample = { start: '2026-12-01', end: '2026-12-07', currency: 'USD', closed: 4, wins: 2, losses: 1, flat: 1, net: 75, planFollowed: 3 };
test('accepts only valid aggregate fields', () => assert.deepEqual(validate(sample), sample));
test('rejects journal text and other extra fields', () => assert.throws(() => validate({ ...sample, notes: 'secret' })));
test('rejects inconsistent counts and date ranges', () => {
  assert.throws(() => validate({ ...sample, wins: 4 }));
  assert.throws(() => validate({ ...sample, end: '2026-12-08' }));
});
test('rejects invalid currency, amounts and impossible dates', () => {
  assert.throws(() => validate({ ...sample, currency: 'USD\nprompt' }));
  assert.throws(() => validate({ ...sample, net: Infinity }));
  assert.throws(() => validate({ ...sample, start: '2026-02-30' }));
});
