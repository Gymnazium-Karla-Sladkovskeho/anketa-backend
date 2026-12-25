# ADR-0005: Keep the frontend session in sessionStorage for now

- **Status:** Accepted
- **Date:** 2026-12-24
- **Confirmed:** accepted by the team in chat 2026-12-25
- **Related:** !25 (frontend redesign), ADR-0003 (one origin for the API and the frontend)

## Context

The backend answers a login with a JWT in the response body. It is currently valid for 1 hour
(`JwtProviderImpl.durationSeconds = 3600`), there is no refresh token and the backend cannot revoke
it. The frontend sends it in the `Authorization` header.

The token used to live in memory only, so every page reload signed the user out and lost the page
they were on. Where the browser keeps the token decides who can read it:

- **Memory:** gone after a reload; the safest place without backend changes.
- **`sessionStorage`:** survives a reload, one tab only, gone when the tab is closed. Any script
  running on the page can read it.
- **`localStorage`:** like `sessionStorage`, but shared by all tabs and kept after the browser is
  closed. That is worse on shared school computers.
- **HttpOnly cookie:** scripts cannot read it. It needs a backend change, including CSRF
  protection.

## Decision

Agreed in the team chat on 2026-12-21: `sessionStorage` for now, because it needs no backend change;
a refresh token on the backend is to be discussed later.

Until the backend supports a cookie or a refresh token, the frontend keeps the token, its expiry
and the signed-in user (username, name, role) in `sessionStorage`.

- Stored values are validated when they are read. Malformed or expired ones are deleted and the
  user signs in again. Blocked storage means a session that ends with a reload, not a broken page.
- Signing out deletes them.
- The stored role only selects which screens are shown. The backend checks permissions on every
  request.

The code is marked `TODO(session-storage)`. **Exit condition:** the backend offers an HttpOnly
cookie or a refresh token; the stored token and user are then removed.

## Consequences

- A reload keeps the user signed in; a new tab asks for the password.
- A successful XSS attack can steal a token that works for up to 1 hour, also after signing out.
  With the token in memory such a script could still act as the user, but copying the token would be
  harder. We rely on Svelte escaping all output: `{@html}` must not be used with user content.
- Some browsers restore `sessionStorage` when a closed tab or window is reopened, so on shared
  computers users should sign out rather than only close the tab.
