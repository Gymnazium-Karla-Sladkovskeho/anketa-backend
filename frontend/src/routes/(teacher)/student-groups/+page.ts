import { statusOf } from '$lib/core/api';
import { groupsApi } from '$lib/features/student-groups';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
  await parent();
  try {
    return { groups: await groupsApi.list(), failure: null };
  } catch (error) {
    return { groups: [], failure: statusOf(error) };
  }
};
