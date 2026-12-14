import { statusOf } from '$lib/core/api';
import { groupsApi } from '$lib/features/student-groups';
import { usersApi } from '$lib/features/users';

/** Route composition for the teacher and administrator group screens. */
export async function loadStudentGroups() {
  const [groupsResult, directoryResult] = await Promise.allSettled([
    groupsApi.list(),
    (async () => {
      const classes = await usersApi.classes();
      const students = classes.length
        ? await usersApi.students(classes.map((item) => item.name))
        : [];
      return { classes, students };
    })()
  ]);
  return {
    groups: groupsResult.status === 'fulfilled' ? groupsResult.value : [],
    groupLoadFailure: groupsResult.status === 'rejected' ? statusOf(groupsResult.reason) : null,
    classes: directoryResult.status === 'fulfilled' ? directoryResult.value.classes : [],
    students: directoryResult.status === 'fulfilled' ? directoryResult.value.students : [],
    directoryFailed: directoryResult.status === 'rejected'
  };
}
