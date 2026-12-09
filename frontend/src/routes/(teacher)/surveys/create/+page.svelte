<script lang="ts">
  import { DocumentEditor } from '$lib/features/survey-editor';
  import { surveysApi } from '$lib/features/surveys';
  import { templatesApi } from '$lib/features/templates';
  import type { TemplateInput } from '$lib/core/api/contracts';
  let { data } = $props();

  async function save(document: TemplateInput, period: { from: string; to: string } | null) {
    if (!period) throw new Error('Survey dates are required');
    await surveysApi.create({ ...document, ...period });
  }
</script>

{#key `${data.initialGlobal}-${data.initial?.id ?? 'new'}`}
  <DocumentEditor
    mode="survey"
    initial={data.initial}
    initialGlobal={data.initialGlobal}
    sources={data.sources}
    sourceFailed={data.sourceFailed}
    loadTemplate={templatesApi.get}
    onsaveAsTemplate={(document) => templatesApi.create(document)}
    onsave={save}
  />
{/key}
