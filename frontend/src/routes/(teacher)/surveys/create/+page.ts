import { parseId } from '$lib/core/utils';
import { getTemplateSources, templatesApi } from '$lib/features/templates';
import type { PageLoad } from './$types';

export const load: PageLoad = async ({ parent, url }) => {
  await parent();
  const initialGlobal = url.searchParams.get('global') === 'true';
  const rawId = url.searchParams.get('template');
  const id = parseId(rawId);
  let options = {
    // From the URL, not from the loaded template: a refresh that fails must not reset the editor.
    editorKey: `${initialGlobal}-${rawId}`,
    sources: [] as Awaited<ReturnType<typeof getTemplateSources>>,
    sourceFailed: false
  };
  try {
    options.sources = await getTemplateSources();
  } catch {
    options.sourceFailed = true;
  }
  if (!rawId) return { ...options, initial: null, initialGlobal };
  if (id === null) {
    return { ...options, sourceFailed: true, initial: null, initialGlobal };
  }
  try {
    return {
      ...options,
      initial: await templatesApi.get(id, initialGlobal),
      initialGlobal
    };
  } catch {
    return { ...options, sourceFailed: true, initial: null, initialGlobal };
  }
};
