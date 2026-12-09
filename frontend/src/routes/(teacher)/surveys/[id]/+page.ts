import { getOwnedSurvey } from '$lib/features/surveys';
import type { PageLoad } from './$types';
export const load: PageLoad = async ({ parent, params }) => {
  await parent();
  if (!/^\d+$/.test(params.id)) return { poll: null };
  try {
    return { poll: await getOwnedSurvey(Number(params.id)) };
  } catch {
    return { poll: null };
  }
};
