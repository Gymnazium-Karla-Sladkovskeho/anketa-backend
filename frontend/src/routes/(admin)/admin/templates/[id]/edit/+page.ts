import { templatesApi } from '$lib/features/templates';
import type { PageLoad } from './$types';
export const load: PageLoad = async ({ parent, params }) => {
    await parent();
    const id = Number(params.id);
    if (!Number.isSafeInteger(id) || id < 1) return { template: null };
    try { return { template: await templatesApi.get(id, true) }; }
    catch { return { template: null }; }
};
