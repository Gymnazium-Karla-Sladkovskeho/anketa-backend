<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import { Notice } from '$lib/core/ui';
  import { DocumentEditor } from '$lib/features/survey-editor';
  import { templatesApi } from '$lib/features/templates';

  let { data } = $props();
</script>

{#if data.template}
  {@const id = data.template.id}
  {#key id}
    <DocumentEditor
      mode="template"
      returnHref="/admin/templates"
      initial={data.template}
      onsave={(document) => templatesApi.update(id, document, true)}
    />
  {/key}
{:else}
  <main class="my-6">
    <Notice tone="error">{t('editor.templateLoadFailed')}</Notice>
    <a class="underline" href="/admin/templates">← {t('editor.backTemplates')}</a>
  </main>
{/if}
