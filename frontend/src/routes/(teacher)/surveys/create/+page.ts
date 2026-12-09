import { getTemplateSources, templatesApi } from '$lib/features/templates';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent, url }) => {
  await parent();
  const initialGlobal = url.searchParams.get('global') === 'true';
  const id = url.searchParams.get('template');
  let options = {
    sources: [] as Awaited<ReturnType<typeof getTemplateSources>>,
    sourceFailed: false
  };
  try {
    options.sources = await getTemplateSources();
  } catch {
    options.sourceFailed = true;
  }
  if (!id) return { ...options, initial: null, initialGlobal };
  if (!/^\d+$/.test(id) || !Number.isSafeInteger(Number(id)) || Number(id) < 1) {
    return { ...options, sourceFailed: true, initial: null, initialGlobal };
  }
  try {
    return {
      ...options,
      initial: await templatesApi.get(Number(id), initialGlobal),
      initialGlobal
    };
  } catch {
    return { ...options, sourceFailed: true, initial: null, initialGlobal };
  }
};
