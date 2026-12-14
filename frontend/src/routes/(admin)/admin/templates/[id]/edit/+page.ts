import { parseId } from '$lib/core/utils';
import { templatesApi } from '$lib/features/templates';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent, params }) => {
  await parent();
  const id = parseId(params.id);
  if (id === null) return { template: null };
  try {
    return { template: await templatesApi.get(id, true) };
  } catch {
    return { template: null };
  }
};
