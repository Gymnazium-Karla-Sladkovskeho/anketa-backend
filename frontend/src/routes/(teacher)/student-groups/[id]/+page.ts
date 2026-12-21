import { statusOf } from '$lib/core/api';
import { parseId } from '$lib/core/utils';
import { groupsApi } from '$lib/features/student-groups';
import { usersApi } from '$lib/features/users';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent, params }) => {
  await parent();
  const id = parseId(params.id);
  if (id === null) return { group: null, directory: null, failure: 404 };
  try {
    const [group, directory] = await Promise.all([groupsApi.get(id), usersApi.directory()]);
    return { group, directory, failure: null };
  } catch (error) {
    return { group: null, directory: null, failure: statusOf(error) };
  }
};
