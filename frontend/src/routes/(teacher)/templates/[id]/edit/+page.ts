import { templatesApi } from '$lib/features/templates';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent, params }) => {
  await parent();
  if (!/^\d+$/.test(params.id) || !Number.isSafeInteger(Number(params.id)) || Number(params.id) < 1)
    return { template: null };
  try {
    return { template: await templatesApi.get(Number(params.id)) };
  } catch {
    return { template: null };
  }
};
