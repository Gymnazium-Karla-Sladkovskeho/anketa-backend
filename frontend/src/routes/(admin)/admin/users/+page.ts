import { statusOf } from '$lib/core/api';
import { usersApi } from '$lib/features/users';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
  await parent();
  try {
    const [directory, teachers] = await Promise.all([usersApi.directory(), usersApi.allTeachers()]);
    return { ...directory, teachers, failure: null };
  } catch (error) {
    return { classes: [], students: [], teachers: [], failure: statusOf(error) };
  }
};
