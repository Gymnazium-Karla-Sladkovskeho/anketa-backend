<script lang="ts">
  import { onMount } from 'svelte';
  import type { PollSummary } from '$lib/core/api/contracts';
  import { t } from '$lib/core/i18n/index.svelte';
  import { Button, LoadError, SearchField } from '$lib/core/ui';
  import { matchesSearch } from '$lib/core/utils/search';
  import { pollPhase } from '../model/phase';

  let { polls, failure = null }: { polls: PollSummary[]; failure?: number | null } = $props();

  let search = $state('');
  let now = $state(Date.now());
  const filteredPolls = $derived(polls.filter((poll) => matchesSearch(poll.name, search)));

  const columns = $derived([
    { phase: 'inactive', title: t('teacher.inactive'), empty: t('teacher.inactiveEmpty') },
    { phase: 'active', title: t('surveys.active'), empty: t('surveys.activeEmpty') },
    { phase: 'closed', title: t('surveys.completed'), empty: t('surveys.completedEmpty') }
  ] as const);

  // Re-evaluate the phase columns while the page stays open.
  onMount(() => {
    const timer = setInterval(() => (now = Date.now()), 30_000);
    return () => clearInterval(timer);
  });
</script>

<svelte:head><title>{t('surveys.heading')} · Anketa GYKAS</title></svelte:head>

{#snippet addSurveyButton(className: string)}
  <Button variant="primary" href="/surveys/create" class={['min-h-13! w-full', className]}>
    <span aria-hidden="true">＋</span>
    {t('teacher.add')}
  </Button>
{/snippet}

<main class="mt-5">
  <h1 class="sr-only">{t('surveys.heading')}</h1>

  <!-- Creating a survey does not depend on the overview, so it stays when loading fails. -->
  <div class="mb-5 sm:hidden">{@render addSurveyButton('')}</div>

  {#if failure !== null}
    <LoadError status={failure} />
  {:else}
    <SearchField label={t('ui.searchSurveys')} bind:value={search} />
    <p class="mt-2 mb-4 text-sm opacity-80" role="status">
      {filteredPolls.length} / {polls.length}
    </p>

    <div
      class="grid gap-6 rounded-2xl bg-surface px-3 py-4 sm:grid-cols-3 sm:gap-3 sm:p-4 lg:gap-5 lg:p-5"
    >
      {#each columns as column (column.phase)}
        {@const items = filteredPolls.filter((poll) => pollPhase(poll, now) === column.phase)}
        <section class="flex min-w-0 flex-col" aria-labelledby={`title-${column.phase}`}>
          <div class="mx-1 mb-3 flex items-center gap-2.5">
            <h2 id={`title-${column.phase}`} class="text-sm font-semibold uppercase lg:text-lg">
              {column.title}
            </h2>
            <span
              class="inline-grid h-6 min-w-6 place-items-center rounded-full border border-current px-1 text-sm opacity-70"
            >
              {items.length}
            </span>
          </div>

          <div
            class="flex min-h-45 flex-1 flex-col gap-3 rounded-2xl bg-panel px-3.5 py-4 text-panel-fg sm:min-h-[clamp(240px,35svh,390px)]"
          >
            {#each items as poll (poll.id)}
              {@const closed = column.phase === 'closed'}
              <article
                class="flex items-center justify-between gap-3 rounded-xl border border-line bg-row p-3 text-sm leading-normal sm:max-lg:flex-col sm:max-lg:items-start sm:max-lg:gap-1"
              >
                <a
                  class="min-w-0 wrap-anywhere hover:underline hover:underline-offset-3"
                  href={`/surveys/${poll.id}`}
                >
                  {poll.name}
                </a>
                <a
                  class="shrink-0 rounded-lg bg-panel px-2.5 py-1.5 font-semibold hover:underline hover:underline-offset-3"
                  href={closed ? `/surveys/${poll.id}/results` : `/surveys/${poll.id}`}
                  aria-label={`${t(closed ? 'teacher.results' : 'teacher.detail')}: ${poll.name}`}
                >
                  {t(closed ? 'teacher.results' : 'teacher.detail')}
                </a>
              </article>
            {:else}
              <p class="m-auto px-2 py-6 text-center text-sm leading-relaxed">
                {search ? t('admin.empty') : column.empty}
              </p>
            {/each}
          </div>
        </section>
      {/each}
    </div>

    <div class="mt-6 hidden justify-center sm:flex">{@render addSurveyButton('max-w-70')}</div>
  {/if}
</main>
