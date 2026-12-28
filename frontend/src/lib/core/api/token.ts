import { readStored, removeStored, writeStored } from '$lib/core/utils/session-storage';

/**
 * Kept in sessionStorage, so it survives a reload but not closing the tab. Any script on the
 * page can read it, see documentation/dev/adr/0005-session-storage.md.
 *
 * TODO(session-storage): remove the stored token and user once the backend offers an HttpOnly
 * cookie or a refresh token.
 */
const STORAGE_KEY = 'access-token';

type Token = { value: string; expiresAt: number };

let token: Token | null = restore();
// Set when a token runs out, so a later 401 is reported as an expired session.
let expired = false;

function restore(): Token | null {
  return readStored(STORAGE_KEY, isUsableToken);
}

/** An expired token is dropped from the storage like a malformed one. */
function isUsableToken(value: unknown): value is Token {
  const token = value as Partial<Token> | null;
  return (
    typeof token?.value === 'string' &&
    typeof token.expiresAt === 'number' &&
    token.expiresAt > Date.now()
  );
}

export function setAccessToken(value: string, expiresIn: number) {
  token = { value, expiresAt: Date.now() + expiresIn * 1000 };
  writeStored(STORAGE_KEY, token);
  expired = false;
}

export function clearAccessToken() {
  token = null;
  removeStored(STORAGE_KEY);
  expired = false;
}

export function getAccessToken(): string | null {
  if (token && token.expiresAt <= Date.now()) {
    token = null;
    expired = true;
    removeStored(STORAGE_KEY);
  }
  return token?.value ?? null;
}

/** True when the session had a token that has since expired. */
export function accessTokenExpired(): boolean {
  getAccessToken();
  return expired;
}
