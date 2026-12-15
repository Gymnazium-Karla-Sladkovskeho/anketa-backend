import { statusOf } from '$lib/core/api';
import { templatesApi } from '$lib/features/templates';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
  await parent();
  try {
    return { templates: await templatesApi.listGlobal(), failure: null };
  } catch (error) {
    return { templates: [], failure: statusOf(error) };
  }
};
