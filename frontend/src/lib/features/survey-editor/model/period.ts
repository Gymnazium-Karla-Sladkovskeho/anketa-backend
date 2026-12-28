/** Opening and closing time as `datetime-local` values, in local time. */
export type PeriodInput = { from: string; to: string };

function inputDateTime(time: number): string {
  const date = new Date(time);
  return new Date(time - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}

/** Opens in five minutes and closes in a week. */
export function defaultPeriod(now = Date.now()): PeriodInput {
  return { from: inputDateTime(now + 5 * 60_000), to: inputDateTime(now + 7 * 86_400_000) };
}

export function periodErrors({ from, to }: PeriodInput, now = Date.now()) {
  const start = Date.parse(from);
  const end = Date.parse(to);
  // A minute of slack, as datetime-local has no seconds.
  const startInPast = start < now - 60_000;
  return {
    startInPast,
    from: Number.isNaN(start) || startInPast,
    to: Number.isNaN(end) || end <= start
  };
}

export function toPeriod({ from, to }: PeriodInput) {
  return { from: new Date(from).toISOString(), to: new Date(to).toISOString() };
}
