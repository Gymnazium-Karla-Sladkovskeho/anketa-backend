import { ApiError } from '$lib/core/api';
import { getAssignedSurveys } from '$lib/features/survey-filling';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent }) => {
    await parent();
    try { return { polls: await getAssignedSurveys(), failure: null }; }
    catch (error) {
        return { polls: [], failure: error instanceof ApiError ? error.status : 0 };
    }
};
