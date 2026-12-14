import { clearAccessToken } from '$lib/core/api';
import type { User } from './types';

/**
 * Session and access token are held in memory and lost on reload.
 * `expired` is set when the backend rejects the token; the user stays on the
 * page and SessionExpiredDialog asks for the password again.
 */
export const session = $state<{ user: User | null; expired: boolean }>({
  user: null,
  expired: false
});

export function logout() {
  clearAccessToken();
  session.user = null;
  session.expired = false;
}

/** Keeps the page and its unsaved input; the sign-in dialog takes over. */
export function expireSession() {
  if (session.user) session.expired = true;
}
