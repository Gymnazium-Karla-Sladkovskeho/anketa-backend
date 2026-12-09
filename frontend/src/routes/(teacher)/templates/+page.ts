import { getTemplateSources } from '$lib/features/templates';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
  await parent();
  try {
    return { sources: await getTemplateSources(), failed: false };
  } catch {
    return { sources: [], failed: true };
  }
};
