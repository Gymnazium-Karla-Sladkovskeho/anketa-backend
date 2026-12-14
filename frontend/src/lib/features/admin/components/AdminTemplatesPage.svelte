<script lang="ts">
  import { statusOf } from '$lib/core/api';
  import { onMount } from 'svelte';
  import type { TemplateSummary } from '$lib/core/api/contracts';
  import { t } from '$lib/core/i18n/index.svelte';
  import { Button, ConfirmBox, LoadError, Notice, PageHeader, SearchField } from '$lib/core/ui';
  import { matchesSearch } from '$lib/core/utils';
  import { templatesApi } from '$lib/features/templates';

  let templates = $state<TemplateSummary[]>([]);
  let query = $state('');
  let loading = $state(true);
  let loadFailure = $state<number | null>(null);
  let deleting = $state(false);
  let deleteFailed = $state(false);
  let confirming = $state<number | null>(null);

  const visible = $derived(templates.filter((template) => matchesSearch(template.name, query)));

  async function load() {
    loading = true;
    loadFailure = null;
    try {
      templates = await templatesApi.listGlobal();
    } catch (error) {
      loadFailure = statusOf(error);
    } finally {
      loading = false;
    }
  }

  // Admin screens load in onMount, not +page.ts: paging, filters and retries reload in place.
  onMount(load);

  async function remove(id: number) {
    if (deleting) return;
    deleting = true;
    deleteFailed = false;
    try {
      await templatesApi.remove(id, true);
      templates = templates.filter((item) => item.id !== id);
      confirming = null;
    } catch {
      deleteFailed = true;
    } finally {
      deleting = false;
    }
  }
</script>

<svelte:head><title>{t('templates.global')} · Anketa GYKAS</title></svelte:head>

<main class="my-6">
  <PageHeader title={t('templates.global')} hint={t('admin.globalHint')}>
    {#snippet actions()}
      <Button variant="primary" href="/admin/templates/create">＋ {t('editor.newTemplate')}</Button>
    {/snippet}
  </PageHeader>

  {#if deleteFailed}<Notice tone="error" focus>{t('templates.deleteFailed')}</Notice>{/if}
  <SearchField class="mb-4" label={t('ui.searchTemplates')} bind:value={query} />

  <section class="rounded-2xl bg-surface p-4 sm:p-5" aria-busy={loading}>
    {#if loading}
      <p role="status">{t('admin.busy')}</p>
    {:else if loadFailure !== null}
      <LoadError status={loadFailure} onretry={load} />
    {:else}
      <div class="flex flex-col gap-3">
        {#each visible as template (template.id)}
          <article class="rounded-xl border border-line bg-panel p-4 text-panel-fg">
            <h3 class="font-semibold wrap-anywhere">{template.name}</h3>
            <div class="mt-3 flex flex-wrap gap-2.5">
              <Button href={`/admin/templates/${template.id}/edit`}>{t('admin.edit')}</Button>
              <Button
                variant="danger"
                disabled={deleting}
                onclick={() => (confirming = template.id)}
              >
                {t('admin.delete')}
              </Button>
            </div>
            {#if confirming === template.id}
              <ConfirmBox
                message={t('templates.deleteConfirm')}
                busy={deleting}
                onconfirm={() => remove(template.id)}
                oncancel={() => (confirming = null)}
              />
            {/if}
          </article>
        {:else}
          <p class="py-8 text-center text-sm">{t(query ? 'admin.empty' : 'templates.empty')}</p>
        {/each}
      </div>
    {/if}
  </section>
</main>
