// Pure functions, tested with `node --test`.

const pad = (number, length = 2) => String(number).padStart(length, '0');

/** ISO instant -> value of a datetime-local input, in the local time zone. */
export function isoToLocalInput(iso) {
  const date = new Date(iso);
  return `${pad(date.getFullYear(), 4)}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
    + `T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/** Keeps the original instant when the field was not changed, so seconds survive. */
export function localInputToIso(value, originalIso) {
  if (originalIso && value === isoToLocalInput(originalIso)) {
    return originalIso;
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : date.toISOString();
}

export function formatDate(iso) {
  return new Date(iso).toLocaleString('en', { dateStyle: 'medium', timeStyle: 'short' });
}

export function formatEnum(value) {
  return value.charAt(0) + value.slice(1).toLowerCase();
}

export function teamNames(ids, users) {
  return ids.map((id) => users.find((user) => user.id === id)?.name ?? `User #${id}`).join(' & ');
}

export function scoreAllowed(status) {
  return status === 'COMPLETED';
}

export function hasRepeatedPlayers(match) {
  const players = [...match.team1, ...match.team2];
  return new Set(players).size !== players.length;
}

export function userPayload(fields) {
  return { name: fields.name, level: fields.level };
}

export function matchPayload(fields, original) {
  return {
    scheduledAt: localInputToIso(fields.scheduledAt, original?.scheduledAt),
    location: fields.location,
    team1: [Number(fields.team1Player1), Number(fields.team1Player2)],
    team2: [Number(fields.team2Player1), Number(fields.team2Player2)],
    status: fields.status,
    score: scoreAllowed(fields.status) && fields.score?.trim() ? fields.score : null,
  };
}
