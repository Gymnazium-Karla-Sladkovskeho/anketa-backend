import { clearAccessToken } from '$lib/core/api';
import type { User } from './types';

/**
 * In-memory session and access token, lost on reload.
 * `expired` is set when the backend rejects the token; the user stays on the
 * page and SessionExpiredDialog asks for the password again.
 */
class Session {
  user = $state<User | null>(null);
  expired = $state(false);

  signIn(user: User) {
    this.user = user;
    this.expired = false;
  }

  signOut() {
    clearAccessToken();
    this.user = null;
    this.expired = false;
  }

  /** Keeps the page and its unsaved input; the sign-in dialog takes over. */
  expire() {
    if (this.user) this.expired = true;
  }

  markPasswordChanged() {
    if (this.user) this.user.mustChangePassword = false;
  }
}

export const session = new Session();
