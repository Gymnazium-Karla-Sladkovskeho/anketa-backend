<script lang="ts">
  import { LoadError } from '$lib/core/ui';
  import { TemplateEditor } from '$lib/features/survey-editor';
  import { templatesApi } from '$lib/features/templates';

  let { data } = $props();
</script>

{#if data.failure !== null}
  <LoadError record status={data.failure} />
{:else}
  {@const { id } = data.template}
  {#key id}
    <TemplateEditor
      initial={data.template}
      returnHref={data.global ? '/templates?tab=global' : '/templates'}
      onsave={(document) => templatesApi.update(id, document, data.global)}
    />
  {/key}
{/if}
