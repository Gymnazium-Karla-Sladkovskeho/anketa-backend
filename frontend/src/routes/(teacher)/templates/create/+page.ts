import { redirect } from '@sveltejs/kit';
import { session } from '$lib/features/auth';
import type { PageLoad } from './$types';

/** `?global=true` creates a global template; only administrators may do that. */
export const load: PageLoad = async ({ parent, url }) => {
  await parent();
  const global = url.searchParams.get('global') === 'true';
  if (global && session.user?.role !== 'admin') redirect(307, '/templates');
  return { global };
};
