'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const { requestConfig, parseSeries } = require('./market');
test('accepts allowlisted symbols and rejects unknown or unconfigured GER40', () => {
  assert.equal(requestConfig({ instrument: 'BTCUSDT', interval: 'H1' }).exchange, 'Binance');
  assert.throws(() => requestConfig({ instrument: 'GER40', interval: 'H1' }));
  assert.throws(() => requestConfig({ instrument: 'GBPUSD', interval: 'H1', url: 'bad' }));
  assert.throws(() => requestConfig({ instrument: 'toString', interval: 'H1' }));
});
test('validates provider symbol, exchange and prices and sorts times', () => {
  const config = requestConfig({ instrument: 'BTCUSDT', interval: 'H1' });
  const body = { meta: { symbol: 'BTC/USDT', exchange: 'Binance', interval: '1h', timezone: 'UTC' }, values: [ { datetime: '2026-12-04 02:00:00', close: '3' }, { datetime: '2026-12-04 01:00:00', close: '2' } ] };
  assert.deepEqual(parseSeries(body, config).map(x => x.close), [2, 3]);
  assert.throws(() => parseSeries({ ...body, meta: { symbol: 'BTC/USD', exchange: 'Binance' } }, config));
  assert.throws(() => parseSeries({ ...body, meta: { symbol: 'BTC/USDT', exchange: 'other' } }, config));
  assert.throws(() => parseSeries({ ...body, values: [ { datetime: 'bad', close: '2' } ] }, config));
});
