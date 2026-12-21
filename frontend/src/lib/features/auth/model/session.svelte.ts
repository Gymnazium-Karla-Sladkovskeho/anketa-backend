import { clearAccessToken, getAccessToken, onUnauthorized } from '$lib/core/api';
import type { User } from './types';

const STORAGE_KEY = 'user';

/** The user stored next to the access token, as long as the token is still valid. */
function restoreUser(): User | null {
  const saved = getAccessToken() && sessionStorage.getItem(STORAGE_KEY);
  return saved ? JSON.parse(saved) : null;
}

/**
 * The signed-in user. A reload restores the session, closing the tab ends it.
 * `expired` is set when the backend rejects the token; the user stays on the
 * page and SessionExpiredDialog asks for the password again.
 */
class Session {
  user = $state<User | null>(restoreUser());
  expired = $state(false);

  signIn(user: User) {
    this.user = user;
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(user));
    this.expired = false;
  }

  signOut() {
    clearAccessToken();
    sessionStorage.removeItem(STORAGE_KEY);
    this.user = null;
    this.expired = false;
  }

  /** Keeps the page and its unsaved input; the sign-in dialog takes over. */
  expire() {
    if (this.user) this.expired = true;
  }
}

export const session = new Session();

// Registered here, not in a component: after a reload the first page data is requested
// before any component exists.
onUnauthorized(() => session.expire());
