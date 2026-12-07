import { ApiError } from '$lib/core/api';
import { surveysApi } from '$lib/features/surveys';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
    await parent();
    try { return { polls: await surveysApi.own(), failure: null }; }
    catch (error) {
        return { polls: [], failure: error instanceof ApiError ? error.status : 0 };
    }
};
