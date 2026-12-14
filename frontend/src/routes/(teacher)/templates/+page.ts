import { statusOf } from '$lib/core/api';
import { getTemplateSources } from '$lib/features/templates';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
  await parent();
  try {
    return { sources: await getTemplateSources(), failure: null };
  } catch (error) {
    return { sources: [], failure: statusOf(error) };
  }
};
