<script lang="ts">
  import SurveyLoadError from '$lib/core/ui/SurveyLoadError.svelte';
  import { onMount } from 'svelte';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { PollSummary } from '$lib/core/api/contracts';
  import { pollPhase } from '../model/phase';

  let { polls, failure = null }: { polls: PollSummary[]; failure?: number | null } = $props();
  let search = $state('');
  const normalize = (s: string) => s.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
  const filteredPolls = $derived(
    polls.filter((poll) => normalize(poll.name).includes(normalize(search)))
  );
  let now = $state(Date.now());
  const columns = $derived([
    { phase: 'inactive', title: t('teacher.inactive'), empty: t('teacher.inactiveEmpty') },
    { phase: 'active', title: t('surveys.active'), empty: t('surveys.activeEmpty') },
    { phase: 'closed', title: t('surveys.completed'), empty: t('surveys.completedEmpty') }
  ] as const);
  onMount(() => {
    const timer = setInterval(() => (now = Date.now()), 30_000);
    return () => clearInterval(timer);
  });
</script>

<svelte:head><title>{t('surveys.heading')} · Anketa GYKAS</title></svelte:head>

{#snippet addSurveyLink()}
  <a class="add-survey ui-action ui-action--primary" href="/surveys/create">
    <span aria-hidden="true">＋</span>{t('teacher.add')}
  </a>
{/snippet}

<main>
  <h1 class="sr-only">{t('surveys.heading')}</h1>
  {#if failure !== null}
    <SurveyLoadError status={failure} />
  {:else}
    <div class="page-actions mobile-actions">
      {@render addSurveyLink()}
    </div>
    <label class="search-field">
      {t('ui.searchSurveys')}<input type="search" bind:value={search} />
    </label>
    <p class="result-count" role="status">{filteredPolls.length} / {polls.length}</p>
    <div class="columns">
      {#each columns as column (column.phase)}
        {@const items = filteredPolls.filter((poll) => pollPhase(poll, now) === column.phase)}
        <section aria-labelledby={`title-${column.phase}`}>
          <div class="column-heading">
            <h2 id={`title-${column.phase}`}>{column.title}</h2>
            <span class="count">{items.length}</span>
          </div>
          <div class="panel">
            <div class="survey-list">
              {#each items as poll (poll.id)}
                <article class="survey-row">
                  <a class="survey-name" href={`/surveys/${poll.id}`}>
                    {poll.name}
                  </a>
                  <a
                    class="action ui-action ui-action--secondary"
                    href={column.phase === 'closed'
                      ? `/surveys/${poll.id}/results`
                      : `/surveys/${poll.id}`}
                    aria-label={`${t(column.phase === 'closed' ? 'teacher.results' : 'teacher.detail')}: ${poll.name}`}
                  >
                    {t(column.phase === 'closed' ? 'teacher.results' : 'teacher.detail')}
                  </a>
                </article>
              {:else}
                <p class="empty">{search ? t('admin.empty') : column.empty}</p>
              {/each}
            </div>
          </div>
        </section>
      {/each}
    </div>
    <div class="page-actions desktop-actions">
      {@render addSurveyLink()}
    </div>
  {/if}
</main>

<style>
  main {
    margin-top: 1.25rem;
  }
  .search-field {
    display: block;
    max-width: 440px;
    margin-bottom: 0.5rem;
    font-size: 0.875rem;
  }
  .search-field input {
    display: block;
    width: 100%;
    min-height: 44px;
    margin-top: 0.5rem;
    padding: 0.65rem 0.85rem;
    background: white;
    color: #294350;
    border: 1px solid #97aab4;
    border-radius: 0.5rem;
  }
  .result-count {
    font-size: 0.875rem;
    opacity: 0.8;
    margin-bottom: 1rem;
  }
  .columns {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 1.25rem;
    background: var(--surface);
    padding: 1.25rem;
    border-radius: 0.85rem;
  }
  section {
    min-width: 0;
    display: flex;
    flex-direction: column;
  }
  .column-heading {
    display: flex;
    align-items: center;
    gap: 0.6rem;
    margin: 0 0.25rem 0.8rem;
  }
  h2 {
    font-size: clamp(0.85rem, 1.45vw, 1.2rem);
    font-weight: 600;
    text-transform: uppercase;
    line-height: 1.4;
  }
  .count {
    display: inline-grid;
    place-items: center;
    min-width: 1.4rem;
    height: 1.4rem;
    padding: 0 0.3rem;
    border: 1px solid currentColor;
    border-radius: 50%;
    font-size: 0.875rem;
    opacity: 0.7;
  }
  .panel {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-height: clamp(240px, 35svh, 390px);
    gap: 2rem;
    background: var(--panel);
    color: var(--panel-text);
    padding: 1rem 0.85rem;
    border-radius: 0.85rem;
  }
  .survey-list {
    display: flex;
    flex: 1;
    flex-direction: column;
    gap: 0.75rem;
  }
  .survey-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 0.75rem;
    background: var(--row);
    border: 1px solid var(--row-border);
    border-radius: 0.65rem;
    padding: 0.75rem;
    font-size: 0.875rem;
    line-height: 1.5;
  }
  .survey-name {
    min-width: 0;
    overflow-wrap: anywhere;
    text-decoration: none;
  }
  .survey-name:hover {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
  .action {
    flex-shrink: 0;
    font-size: 0.875rem;
    font-weight: 600;
    padding: 0.35rem 0.6rem;
    border-radius: 0.5rem;
    background: var(--panel);
    text-decoration: none;
  }
  .action:hover {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
  .empty {
    margin: auto;
    padding: 1.5rem 0.5rem;
    text-align: center;
    font-size: 0.875rem;
    line-height: 1.6;
  }
  .page-actions {
    display: flex;
    justify-content: center;
    margin-top: 1.5rem;
  }
  .mobile-actions {
    display: none;
  }
  .add-survey {
    width: 100%;
    max-width: 280px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 0.5rem;
    min-height: 3.25rem;
    padding: 0.75rem;
    border-radius: 0.9rem;
    background: #355e76;
    color: #fff;
    font-size: 0.875rem;
    font-weight: 600;
    text-decoration: none;
  }
  .add-survey:hover {
    background: #2c5066;
  }
  @media (max-width: 900px) {
    .columns {
      gap: 0.8rem;
      padding: 1rem;
    }
    .survey-row {
      align-items: flex-start;
      flex-direction: column;
      gap: 0.25rem;
    }
    h2 {
      font-size: 0.875rem;
    }
  }
  @media (max-width: 700px) {
    main {
      margin-top: 1.25rem;
      padding: 0 0.75rem 1.5rem;
    }
    .mobile-actions {
      display: flex;
      margin: 0 0 1.25rem;
    }
    .desktop-actions {
      display: none;
    }
    .add-survey {
      max-width: none;
    }
    .columns {
      grid-template-columns: 1fr;
      gap: 1.5rem;
      padding: 1rem 0.75rem;
    }
    .panel {
      min-height: 180px;
    }
    .survey-row {
      flex-direction: row;
      align-items: center;
      gap: 0.75rem;
    }
    .column-heading {
      margin-bottom: 0.6rem;
    }
    h2 {
      font-size: 0.9rem;
    }
  }
</style>
