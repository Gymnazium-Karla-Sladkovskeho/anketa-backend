/**
 * Parses a positive integer ID from a route param or query value.
 * Rejects forms Number() would accept, such as '1e3', ' 5' or '0x10'.
 */
export function parseId(value: string | null | undefined): number | null {
  if (!value || !/^\d+$/.test(value)) return null;
  const id = Number(value);
  return Number.isSafeInteger(id) && id > 0 ? id : null;
}
