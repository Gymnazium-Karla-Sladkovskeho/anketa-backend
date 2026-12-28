import { statusOf } from '$lib/core/api';
import { usersApi } from '$lib/features/users';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
  await parent();
  try {
    return { directory: await usersApi.directory(), failure: null };
  } catch (error) {
    return { directory: null, failure: statusOf(error) };
  }
};
