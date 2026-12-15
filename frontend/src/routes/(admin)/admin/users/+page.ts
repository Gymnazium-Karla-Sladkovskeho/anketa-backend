import { statusOf } from '$lib/core/api';
import { usersApi } from '$lib/features/users';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
  await parent();
  try {
    const [classes, teachers] = await Promise.all([usersApi.classes(), usersApi.allTeachers()]);
    const students = classes.length
      ? await usersApi.students(classes.map((item) => item.name))
      : [];
    return { classes, students, teachers, failure: null };
  } catch (error) {
    return { classes: [], students: [], teachers: [], failure: statusOf(error) };
  }
};
