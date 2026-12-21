<script lang="ts">
  import { SurveyEditor } from '$lib/features/survey-editor';
  import { surveysApi } from '$lib/features/surveys';
  import { templatesApi } from '$lib/features/templates';

  let { data } = $props();
</script>

{#key `${data.initialGlobal}-${data.initial?.id ?? 'new'}`}
  <SurveyEditor
    initial={data.initial}
    initialGlobal={data.initialGlobal}
    sources={data.sources}
    sourceFailed={data.sourceFailed}
    loadTemplate={templatesApi.get}
    onsaveAsTemplate={(document) => templatesApi.create(document)}
    onsave={surveysApi.create}
  />
{/key}
