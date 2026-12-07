<script lang="ts">
    import { DocumentEditor } from '$lib/features/survey-editor';
    import { templatesApi } from '$lib/features/templates';
    import { t } from '$lib/core/i18n/index.svelte';
    let { data } = $props();
</script>

{#if data.template}
    {#key data.template.id}
        <DocumentEditor mode="template" initial={data.template} onsave={document => templatesApi.update(data.template!.id, document)} />
    {/key}
{:else}
    <div class="m-6 rounded-xl bg-[var(--surface)] p-6">
        <p role="alert">{t('editor.templateLoadFailed')}</p>
        <a class="mt-4 inline-block underline" href="/templates">← {t('editor.backTemplates')}</a>
    </div>
{/if}
