<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import { Button, ConfirmBox, LoadError, Notice, PageHeader, SearchField } from '$lib/core/ui';
  import { matchesSearch } from '$lib/core/utils';
  import { templatesApi } from '../api/templates.api';
  import type { TemplateSource } from '../api/templates.api';

  let { sources, failure = null }: { sources: TemplateSource[]; failure?: number | null } =
    $props();

  let query = $state('');
  let removed = $state<number[]>([]);
  let confirming = $state<number | null>(null);
  let deleting = $state(false);
  let result = $state<'deleted' | 'failed' | null>(null);

  // Deleted personal templates disappear at once; the list reloads on the next visit.
  const visible = $derived(
    sources.filter(
      (template) =>
        matchesSearch(template.name, query) && (template.global || !removed.includes(template.id))
    )
  );
  const columns = $derived([
    {
      global: false,
      title: t('templates.personal'),
      items: visible.filter((item) => !item.global)
    },
    { global: true, title: t('templates.global'), items: visible.filter((item) => item.global) }
  ]);

  async function remove(id: number) {
    if (deleting) return;
    deleting = true;
    result = null;
    try {
      await templatesApi.remove(id);
      removed.push(id);
      confirming = null;
      result = 'deleted';
    } catch {
      result = 'failed';
    } finally {
      deleting = false;
    }
  }
</script>

<svelte:head><title>{t('templates.title')} · Anketa GYKAS</title></svelte:head>

<main class="my-6">
  <PageHeader title={t('templates.title')}>
    {#snippet actions()}
      <Button variant="primary" href="/templates/create">＋ {t('editor.newTemplate')}</Button>
    {/snippet}
  </PageHeader>

  {#if result === 'failed'}<Notice tone="error" focus>{t('templates.deleteFailed')}</Notice>{/if}
  {#if result === 'deleted'}<Notice tone="success" focus>{t('templates.deleted')}</Notice>{/if}

  {#if failure !== null}
    <LoadError status={failure} />
  {:else}
    <SearchField class="mb-5" label={t('ui.searchTemplates')} bind:value={query} />

    <div class="grid gap-6 sm:grid-cols-2">
      {#each columns as column (column.global)}
        <section
          class="min-w-0 rounded-2xl bg-surface p-5"
          aria-labelledby={`templates-${column.global}`}
        >
          <h2 id={`templates-${column.global}`} class="mb-4 text-sm font-semibold">
            {column.title}
          </h2>
          <div class="flex flex-col gap-4">
            {#each column.items as template (template.id)}
              <article class="rounded-xl border border-line bg-panel p-4 text-panel-fg">
                <h3 class="mb-4 font-medium wrap-anywhere">{template.name}</h3>
                <div class="flex flex-wrap items-center gap-2.5">
                  <Button href={`/surveys/create?template=${template.id}&global=${column.global}`}>
                    {t('templates.use')}
                  </Button>
                  {#if !column.global}
                    <Button href={`/templates/${template.id}/edit`}>{t('templates.edit')}</Button>
                    <Button
                      variant="danger"
                      disabled={deleting}
                      onclick={() => {
                        confirming = template.id;
                        result = null;
                      }}
                    >
                      {t('templates.delete')}
                    </Button>
                  {/if}
                </div>
                {#if confirming === template.id && !column.global}
                  <ConfirmBox
                    message={t('templates.deleteConfirm')}
                    confirmLabel={t(deleting ? 'templates.deleting' : 'templates.confirmDelete')}
                    busy={deleting}
                    onconfirm={() => remove(template.id)}
                    oncancel={() => (confirming = null)}
                  />
                {/if}
              </article>
            {:else}
              <p class="px-4 py-10 text-center text-sm">
                {t(query ? 'admin.empty' : 'templates.empty')}
              </p>
            {/each}
          </div>
        </section>
      {/each}
    </div>
  {/if}
</main>
