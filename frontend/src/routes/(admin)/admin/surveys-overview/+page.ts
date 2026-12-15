import { statusOf } from '$lib/core/api';
import { parseId } from '$lib/core/utils';
import { surveysApi } from '$lib/features/surveys';
import { usersApi } from '$lib/features/users';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent, url }) => {
  await parent();

  const page = parseId(url.searchParams.get('page')) ?? 1;
  const author = parseId(url.searchParams.get('author'));
  const [overview, authors] = await Promise.allSettled([
    surveysApi.overview(author ? [author] : undefined, page, 12),
    usersApi.allTeachers()
  ]);

  return {
    page,
    author,
    result: overview.status === 'fulfilled' ? overview.value : null,
    failure: overview.status === 'rejected' ? statusOf(overview.reason) : null,
    teachers: authors.status === 'fulfilled' ? authors.value : [],
    authorsFailure: authors.status === 'rejected' ? statusOf(authors.reason) : null
  };
};
