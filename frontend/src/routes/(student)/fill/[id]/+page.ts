import { ApiError } from '$lib/core/api';
import { parseId } from '$lib/core/utils';
import { getFillingSurvey } from '$lib/features/survey-filling';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ params, parent }) => {
  await parent();
  const id = parseId(params.id);
  if (id === null) return { survey: null, failed: true };
  try {
    return { survey: await getFillingSurvey(id), failed: false };
  } catch (error) {
    // Network failures surface as TypeError from fetch.
    if (error instanceof ApiError || error instanceof TypeError)
      return { survey: null, failed: true };
    throw error;
  }
};
