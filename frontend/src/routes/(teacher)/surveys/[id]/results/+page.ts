import { statusOf } from '$lib/core/api';
import { parseId } from '$lib/core/utils';
import { getOwnedSurvey } from '$lib/features/surveys';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent, params }) => {
  await parent();
  const id = parseId(params.id);
  if (id === null) return { poll: null, failure: 404 };
  try {
    return { poll: await getOwnedSurvey(id), failure: null };
  } catch (error) {
    return { poll: null, failure: statusOf(error) };
  }
};
