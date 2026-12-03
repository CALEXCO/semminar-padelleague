import assert from 'node:assert/strict';
import { afterEach, test } from 'node:test';
import {
  formatDate, formatEnum, hasRepeatedPlayers, isoToLocalInput, localInputToIso, matchPayload, scoreAllowed, teamNames,
  userPayload,
} from '../public/format.js';

const originalZone = process.env.TZ;
afterEach(() => {
  if (originalZone === undefined) delete process.env.TZ;
  else process.env.TZ = originalZone;
});

const fields = {
  scheduledAt: '2026-06-01T20:00', location: 'Court 1', team1Player1: '1', team1Player2: '2', team2Player1: '3',
  team2Player2: '4', status: 'COMPLETED', score: '6-4 6-3',
};

for (const [zone, local] of [['UTC', '2026-06-01T18:00'], ['Europe/Madrid', '2026-06-01T20:00'],
  ['America/New_York', '2026-06-01T14:00'], ['Asia/Kolkata', '2026-06-01T23:30']]) {
  test(`dates in ${zone}`, () => {
    process.env.TZ = zone;
    assert.equal(isoToLocalInput('2026-06-01T18:00:00Z'), local);
    assert.equal(localInputToIso(local), '2026-06-01T18:00:00.000Z');
    const exact = '2026-06-01T18:00:12.123456Z';
    assert.equal(localInputToIso(isoToLocalInput(exact), exact), exact);
    assert.equal(localInputToIso('2026-07-01T00:00', exact), new Date('2026-07-01T00:00').toISOString());
  });
}

test('an unchanged ambiguous time keeps its instant', () => {
  process.env.TZ = 'Europe/Madrid';
  for (const iso of ['2026-10-25T00:30:00Z', '2026-10-25T01:30:00Z']) {
    assert.equal(localInputToIso(isoToLocalInput(iso), iso), iso);
  }
});

test('invalid dates become null', () => {
  assert.equal(localInputToIso(''), null);
  assert.equal(localInputToIso('nonsense'), null);
});

test('shows dates in the local zone', () => {
  process.env.TZ = 'Europe/Madrid';
  assert.match(formatDate('2026-06-01T18:00:00Z'), /Jun 1, 2026.*8:00/);
});

test('names', () => {
  const users = [{ id: 1, name: 'Ana' }, { id: 2, name: 'Eva' }];
  assert.equal(teamNames([2, 1], users), 'Eva & Ana');
  assert.equal(teamNames([1, 9], users), 'Ana & User #9');
  assert.equal(formatEnum('BEGINNER'), 'Beginner');
});

test('score only for completed matches', () => {
  assert.equal(scoreAllowed('COMPLETED'), true);
  assert.equal(matchPayload(fields).score, '6-4 6-3');
  for (const status of ['SCHEDULED', 'CANCELLED']) {
    assert.equal(scoreAllowed(status), false);
    assert.equal(matchPayload({ ...fields, status }).score, null);
  }
  assert.equal(matchPayload({ ...fields, score: '  ' }).score, null);
  assert.equal(matchPayload({ ...fields, score: undefined }).score, null);
});

test('payloads', () => {
  assert.deepEqual(userPayload({ name: 'Ana', level: 'ADVANCED', other: 1 }), { name: 'Ana', level: 'ADVANCED' });
  process.env.TZ = 'Europe/Madrid';
  assert.deepEqual(matchPayload(fields), {
    scheduledAt: '2026-06-01T18:00:00.000Z', location: 'Court 1', team1: [1, 2], team2: [3, 4], status: 'COMPLETED',
    score: '6-4 6-3',
  });
  assert.equal(matchPayload(fields, { scheduledAt: '2026-06-01T18:00:07Z' }).scheduledAt, '2026-06-01T18:00:07Z');
});

test('repeated players', () => {
  assert.equal(hasRepeatedPlayers({ team1: [1, 2], team2: [3, 4] }), false);
  assert.equal(hasRepeatedPlayers({ team1: [1, 1], team2: [3, 4] }), true);
  assert.equal(hasRepeatedPlayers({ team1: [1, 2], team2: [3, 1] }), true);
});

import { test as t2 } from 'node:test';
t2('temporary failure', () => { throw new Error('expected'); });
