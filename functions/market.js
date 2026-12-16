'use strict';
const instruments = Object.freeze({
  GBPUSD: { symbol: 'GBP/USD', label: 'Twelve Data · forex' },
  BTCUSDT: { symbol: 'BTC/USDT', exchange: 'Binance', label: 'Twelve Data · Binance spot' },
  USDCAD: { symbol: 'USD/CAD', label: 'Twelve Data · forex' },
});
const intervals = Object.freeze({ M5: '5min', M15: '15min', H1: '1h', D1: '1day' });

function requestConfig(data) {
  if (!data || typeof data !== 'object' || Array.isArray(data) || Object.keys(data).sort().join(',') !== 'instrument,interval') throw Error('Invalid chart request');
  if (data.instrument === 'GER40') throw Error('GER40 is not configured for this data provider.');
  if (!Object.hasOwn(instruments, data.instrument) || !Object.hasOwn(intervals, data.interval)) throw Error('Unsupported instrument or interval');
  return { ...instruments[data.instrument], interval: intervals[data.interval] };
}
function parseSeries(body, config) {
  if (!body || body.status === 'error' || !body.meta || !Array.isArray(body.values)) throw Error('Market data unavailable for this instrument or plan.');
  if (String(body.meta.symbol).toUpperCase() !== config.symbol.toUpperCase()) throw Error('Market data symbol mismatch.');
  if (config.exchange && String(body.meta.exchange || '').toLowerCase() !== config.exchange.toLowerCase()) throw Error('Market data exchange mismatch.');
  if (String(body.meta.interval || '').toLowerCase() !== config.interval.toLowerCase() || String(body.meta.timezone || '').toUpperCase() !== 'UTC') throw Error('Market data interval or timezone mismatch.');
  const points = body.values.map(row => {
    const raw = String(row.datetime || '');
    if (!/^\d{4}-\d\d-\d\d(?: \d\d:\d\d:\d\d)?$/.test(raw)) throw Error('Invalid market timestamp.');
    const iso = raw.length === 10 ? raw + 'T00:00:00Z' : raw.replace(' ', 'T') + 'Z';
    const time = Date.parse(iso);
    const close = Number(row.close);
    if (!Number.isFinite(time) || new Date(time).toISOString().slice(0, 19) !== iso.slice(0, 19) || typeof row.close !== 'string' || !row.close.trim() || !Number.isFinite(close) || close <= 0 || close > 1e12) throw Error('Invalid market price.');
    return { time, close };
  }).sort((a, b) => a.time - b.time);
  if (!points.length || points.length > 80 || points.some((p, i) => i > 0 && p.time === points[i - 1].time)) throw Error('Invalid market series.');
  return points;
}
module.exports = { requestConfig, parseSeries };
