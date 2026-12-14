/** In-memory only. Never persists authentication credentials to browser storage. */
let token: { value: string; expiresAt: number } | null = null;
// Set when a token runs out, so a later 401 is reported as an expired session.
let expired = false;

export function setAccessToken(value: string, expiresIn: number) {
  token = { value, expiresAt: Date.now() + expiresIn * 1000 };
  expired = false;
}

export function clearAccessToken() {
  token = null;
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
