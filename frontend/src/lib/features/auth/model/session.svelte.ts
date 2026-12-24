import { clearAccessToken, getAccessToken, onUnauthorized } from '$lib/core/api';
import { readStored, removeStored, writeStored } from '$lib/core/utils/session-storage';
import type { Role, User } from './types';

// TODO(session-storage): goes away together with the stored token, see core/api/token.ts.
const STORAGE_KEY = 'user';
const ROLES: Role[] = ['student', 'teacher', 'admin'];

/** The user stored next to the access token, as long as the token is still valid. */
function restoreUser(): User | null {
  const user = getAccessToken() ? readStored(STORAGE_KEY, isUser) : null;
  if (!user) {
    // One is useless without the other, so neither stays behind.
    clearAccessToken();
    removeStored(STORAGE_KEY);
  }
  return user;
}

function isUser(value: unknown): value is User {
  const user = value as Partial<User> | null;
  return (
    typeof user?.username === 'string' &&
    typeof user.name === 'string' &&
    ROLES.some((role) => role === user.role)
  );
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
    writeStored(STORAGE_KEY, user);
    this.expired = false;
  }

  signOut() {
    clearAccessToken();
    removeStored(STORAGE_KEY);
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
