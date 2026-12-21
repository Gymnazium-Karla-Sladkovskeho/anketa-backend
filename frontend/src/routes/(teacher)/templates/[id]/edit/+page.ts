import { redirect } from '@sveltejs/kit';
import { statusOf } from '$lib/core/api';
import { parseId } from '$lib/core/utils';
import { session } from '$lib/features/auth';
import { templatesApi } from '$lib/features/templates';
import type { PageLoad } from './$types';

/** `?global=true` edits a global template; only administrators may do that. */
export const load: PageLoad = async ({ parent, params, url }) => {
  await parent();
  const global = url.searchParams.get('global') === 'true';
  if (global && session.user?.role !== 'admin') redirect(307, '/templates');
  const id = parseId(params.id);
  if (id === null) return { template: null, global, failure: 404 };
  try {
    return { template: await templatesApi.get(id, global), global, failure: null };
  } catch (error) {
    return { template: null, global, failure: statusOf(error) };
  }
};
