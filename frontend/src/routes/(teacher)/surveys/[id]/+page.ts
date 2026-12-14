import { parseId } from '$lib/core/utils';
import { getOwnedSurvey } from '$lib/features/surveys';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent, params }) => {
  await parent();
  const id = parseId(params.id);
  if (id === null) return { poll: null };
  try {
    return { poll: await getOwnedSurvey(id) };
  } catch {
    return { poll: null };
  }
};
