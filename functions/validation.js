'use strict';

const keys = ['start', 'end', 'currency', 'closed', 'wins', 'losses', 'flat', 'net', 'planFollowed'];
function validate(input) {
  if (!input || typeof input !== 'object' || Array.isArray(input) || Object.keys(input).sort().join(',') !== [...keys].sort().join(',')) throw Error('Invalid fields');
  const date = value => {
    if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(value)) throw Error('Invalid date');
    const parsed = new Date(`${value}T00:00:00Z`);
    if (!Number.isFinite(parsed.getTime()) || parsed.toISOString().slice(0, 10) !== value) throw Error('Invalid date');
    return parsed.getTime();
  };
  if (date(input.end) - date(input.start) !== 6 * 86400000) throw Error('Expected a seven-day range');
  if (typeof input.currency !== 'string' || !/^[A-Z]{3,5}$/.test(input.currency)) throw Error('Invalid currency');
  for (const key of ['closed', 'wins', 'losses', 'flat', 'planFollowed']) {
    if (!Number.isInteger(input[key]) || input[key] < 0 || input[key] > 10000) throw Error('Invalid count');
  }
  if (!input.closed || input.wins + input.losses + input.flat !== input.closed || input.planFollowed > input.closed) throw Error('Inconsistent counts');
  if (typeof input.net !== 'number' || !Number.isFinite(input.net) || Math.abs(input.net) > 1e12) throw Error('Invalid net');
  return Object.fromEntries(keys.map(key => [key, input[key]]));
}
module.exports = { validate };
