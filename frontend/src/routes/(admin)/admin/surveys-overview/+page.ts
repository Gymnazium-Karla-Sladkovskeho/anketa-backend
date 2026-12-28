import { redirect } from '@sveltejs/kit';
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

  // The page may be gone, e.g. after surveys were deleted; show the last one that exists.
  if (overview.status === 'fulfilled') {
    const lastPage = Math.max(1, overview.value.total_pages);
    if (page > lastPage) {
      const target = new URL(url);
      target.searchParams.set('page', String(lastPage));
      redirect(307, `${target.pathname}${target.search}`);
    }
  }

  return {
    page,
    author,
    result: overview.status === 'fulfilled' ? overview.value : null,
    failure: overview.status === 'rejected' ? statusOf(overview.reason) : null,
    teachers: authors.status === 'fulfilled' ? authors.value : [],
    authorsFailure: authors.status === 'rejected' ? statusOf(authors.reason) : null
  };
};
