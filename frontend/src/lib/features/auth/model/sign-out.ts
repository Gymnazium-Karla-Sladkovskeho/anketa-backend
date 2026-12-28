import { goto } from '$app/navigation';
import { page } from '$app/state';
import { session } from './session.svelte';

/**
 * Leaves for the login page first. A form with unsaved changes may ask and cancel that, and
 * then the user has to stay signed in: the page under the question is still theirs.
 */
export async function signOut() {
  await goto('/login').catch(() => {});
  if (page.url.pathname === '/login') session.signOut();
}
