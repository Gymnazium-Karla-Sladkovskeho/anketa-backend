<script lang="ts">
  import { DocumentEditor } from '$lib/features/survey-editor';
  import { templatesApi } from '$lib/features/templates';
  import { t } from '$lib/core/i18n/index.svelte';
  let { data } = $props();
</script>

{#if data.template}
  {#key data.template.id}<DocumentEditor
      mode="template"
      returnHref="/admin/templates"
      initial={data.template}
      onsave={(document) => templatesApi.update(data.template!.id, document, true)}
    />{/key}
{:else}<main class="admin-page">
    <p role="alert">{t('editor.templateLoadFailed')}</p>
    <a href="/admin/templates">← {t('editor.backTemplates')}</a>
  </main>{/if}
