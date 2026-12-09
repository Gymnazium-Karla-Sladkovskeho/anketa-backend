<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import { templatesApi } from '../api/templates.api';
  import type { TemplateSource } from '../api/templates.api';

  let { sources, failed = false }: { sources: TemplateSource[]; failed?: boolean } = $props();
  let query = $state('');
  const normalize = (s: string) => s.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
  const visibleSources = $derived(
    sources.filter((template) => normalize(template.name).includes(normalize(query)))
  );
  let removed = $state<number[]>([]);
  let confirming = $state<number | null>(null);
  let deleting = $state(false);
  let deleteFailed = $state(false);
  let deleted = $state(false);
  const personal = $derived(
    visibleSources.filter((template) => !template.global && !removed.includes(template.id))
  );
  const global = $derived(visibleSources.filter((template) => template.global));

  async function remove(id: number) {
    if (deleting) return;
    deleting = true;
    deleteFailed = false;
    deleted = false;
    try {
      await templatesApi.remove(id);
      removed.push(id);
      confirming = null;
      deleted = true;
    } catch {
      deleteFailed = true;
    } finally {
      deleting = false;
    }
  }
</script>

<svelte:head><title>{t('templates.title')} · Anketa GYKAS</title></svelte:head>

<main>
  <div class="page-heading">
    <h1>{t('templates.title')}</h1>
    <a class="primary-link ui-action ui-action--primary" href="/templates/create">
      ＋ {t('editor.newTemplate')}
    </a>
  </div>
  {#if failed}<p role="alert" class="feedback">{t('templates.loadFailed')}</p>{/if}
  {#if deleteFailed}<p role="alert" class="feedback">{t('templates.deleteFailed')}</p>{/if}
  {#if deleted}<p role="status" class="feedback">{t('templates.deleted')}</p>{/if}
  {#if !failed}
    <label class="template-search">
      {t('ui.searchTemplates')}<input type="search" bind:value={query} />
    </label>
    <div class="template-columns">
      {#each [false, true] as isGlobal}
        {@const templates = isGlobal ? global : personal}
        <section aria-labelledby={`templates-${isGlobal}`}>
          <h2 id={`templates-${isGlobal}`}>
            {t(isGlobal ? 'templates.global' : 'templates.personal')}
          </h2>
          <div class="template-list">
            {#each templates as template (template.id)}
              <article>
                <h3>{template.name}</h3>
                <div class="actions">
                  <a
                    class="ui-action ui-action--secondary"
                    href={`/surveys/create?template=${template.id}&global=${isGlobal}`}
                  >
                    {t('templates.use')}
                  </a>
                  {#if !isGlobal}
                    <a
                      class="ui-action ui-action--secondary"
                      href={`/templates/${template.id}/edit`}
                    >
                      {t('templates.edit')}
                    </a>
                    <button
                      class="ui-action ui-action--danger"
                      type="button"
                      disabled={deleting}
                      onclick={() => {
                        confirming = template.id;
                        deleted = false;
                        deleteFailed = false;
                      }}
                    >
                      {t('templates.delete')}
                    </button>
                  {/if}
                </div>
                {#if confirming === template.id && !isGlobal}
                  <div class="confirm">
                    <p>{t('templates.deleteConfirm')}</p>
                    <button
                      class="ui-action ui-action--secondary"
                      type="button"
                      disabled={deleting}
                      onclick={() => remove(template.id)}
                    >
                      {t(deleting ? 'templates.deleting' : 'templates.confirmDelete')}
                    </button>
                    <button
                      class="ui-action ui-action--secondary"
                      type="button"
                      disabled={deleting}
                      onclick={() => (confirming = null)}
                    >
                      {t('editor.cancel')}
                    </button>
                  </div>
                {/if}
              </article>
            {:else}<p class="empty">
                {t(query ? 'admin.empty' : 'templates.empty')}
              </p>{/each}
          </div>
        </section>
      {/each}
    </div>
  {/if}
</main>

<style>
  main {
    margin: 1.5rem 0;
  }
  .page-heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 1.5rem;
    margin-bottom: 1.5rem;
  }
  h1 {
    font:
      2rem/1.2 Arial,
      Helvetica,
      sans-serif;
    font-weight: 600;
  }
  .primary-link {
    padding: 0.85rem 1.2rem;
    border-radius: 0.75rem;
    background: #355e76;
    color: white;
    font-size: 0.875rem;
    font-weight: 600;
  }
  .template-search {
    display: block;
    max-width: 440px;
    margin-bottom: 1.25rem;
    font-size: 0.875rem;
  }
  .template-search input {
    display: block;
    width: 100%;
    min-height: 44px;
    padding: 0.65rem 0.8rem;
    margin-top: 0.5rem;
    border: 1px solid #97aab4;
    border-radius: 0.5rem;
    background: white;
    color: #294350;
  }
  .template-columns {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 1.5rem;
  }
  section {
    padding: 1.25rem;
    border-radius: 0.85rem;
    background: var(--surface);
    min-width: 0;
  }
  h2 {
    margin-bottom: 1rem;
    font-size: 0.9rem;
    font-weight: 600;
  }
  .template-list {
    display: flex;
    flex-direction: column;
    gap: 1rem;
  }
  article {
    padding: 1rem;
    border-radius: 0.65rem;
    border: 1px solid var(--row-border);
    background: var(--panel);
    color: var(--panel-text);
  }
  h3 {
    overflow-wrap: anywhere;
    font-size: 0.95rem;
    font-weight: 500;
    margin-bottom: 1rem;
  }
  .actions {
    display: flex;
    flex-wrap: wrap;
    gap: 0.6rem;
    align-items: center;
  }
  .actions a,
  .actions button,
  .confirm button {
    padding: 0.45rem 0.7rem;
    font-size: 0.875rem;
    background: var(--row);
    border: 1px solid var(--row-border);
    border-radius: 0.45rem;
  }
  .actions a:hover,
  .actions button:hover {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
  .confirm {
    margin-top: 1rem;
    border-top: 1px solid var(--row-border);
    padding-top: 1rem;
  }
  .confirm p {
    font-size: 0.875rem;
    line-height: 1.6;
    margin-bottom: 0.75rem;
  }
  .confirm button {
    margin: 0 0.5rem 0.4rem 0;
  }
  button:disabled {
    cursor: not-allowed;
    opacity: 0.5;
  }
  .feedback {
    margin-bottom: 1rem;
    padding: 1rem;
    border-radius: 0.65rem;
    background: var(--surface);
    font-size: 0.875rem;
  }
  .empty {
    padding: 2.5rem 1rem;
    text-align: center;
    font-size: 0.875rem;
  }
  @media (max-width: 700px) {
    main {
      padding: 0 0.75rem 1.5rem;
    }
    .page-heading {
      flex-direction: column;
      align-items: stretch;
      gap: 1rem;
    }
    h1 {
      font-size: 1.7rem;
    }
    .primary-link {
      text-align: center;
    }
    .template-columns {
      grid-template-columns: 1fr;
    }
  }
</style>
