import { getOwnedSurvey } from '$lib/features/surveys';
import type { PageLoad } from './$types';
export const load: PageLoad = async ({ parent, params }) => {
    await parent();
    const id = Number(params.id);
    if (!Number.isSafeInteger(id) || id < 1) return { poll: null };
    try {
        return { poll: await getOwnedSurvey(id) };
    } catch { return { poll: null }; }
};
