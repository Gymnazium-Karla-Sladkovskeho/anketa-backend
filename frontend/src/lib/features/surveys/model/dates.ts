/** datetime-local is a wall-clock value; the API uses an explicit UTC offset. */
export function localDateTime(value: string): string {
  const date = new Date(value);
  if (!Number.isFinite(date.getTime())) return '';
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 19);
}
export function closingDate(value: string, opensAt: string): string | null {
  const end = new Date(value);
  const start = Date.parse(opensAt);
  if (
    !value ||
    !Number.isFinite(end.getTime()) ||
    !Number.isFinite(start) ||
    end.getTime() <= start
  )
    return null;
  return end.toISOString();
}
