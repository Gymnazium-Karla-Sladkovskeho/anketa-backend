import { requireAuthenticated } from '$lib/features/auth';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
    await parent();
    requireAuthenticated();
};
