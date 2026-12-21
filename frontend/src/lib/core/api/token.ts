import { browser } from '$app/environment';

/**
 * Kept in sessionStorage, so it survives a reload but not closing the tab. Scripts on the page
 * can read it; an HttpOnly cookie would be safer but needs support in the backend.
 */
const STORAGE_KEY = 'access-token';

type Token = { value: string; expiresAt: number };

let token: Token | null = restore();
// Set when a token runs out, so a later 401 is reported as an expired session.
let expired = false;

function restore(): Token | null {
  const saved = browser && sessionStorage.getItem(STORAGE_KEY);
  if (!saved) return null;
  const stored: Token = JSON.parse(saved);
  return stored.expiresAt > Date.now() ? stored : null;
}

export function setAccessToken(value: string, expiresIn: number) {
  token = { value, expiresAt: Date.now() + expiresIn * 1000 };
  sessionStorage.setItem(STORAGE_KEY, JSON.stringify(token));
  expired = false;
}

export function clearAccessToken() {
  token = null;
  sessionStorage.removeItem(STORAGE_KEY);
  expired = false;
}

export function getAccessToken(): string | null {
  if (token && token.expiresAt <= Date.now()) {
    token = null;
    expired = true;
  }
  return token?.value ?? null;
}

/** True when the session had a token that has since expired. */
export function accessTokenExpired(): boolean {
  getAccessToken();
  return expired;
}
