<script lang="ts">
  import { goto, invalidateAll } from '$app/navigation';
  import { navigating } from '$app/state';
  import { tick } from 'svelte';
  import type { Poll, PollPage, Teacher } from '$lib/core/api/contracts';
  import { t } from '$lib/core/i18n/index.svelte';
  import { Button, LoadError, Notice, PageHeader } from '$lib/core/ui';
  import { formatDateTime, parseId } from '$lib/core/utils';
  import { QuestionList, surveysApi } from '$lib/features/surveys';

  let {
    result,
    failure,
    pageNumber,
    author,
    teachers,
    authorsFailure
  }: {
    result: PollPage | null;
    failure: number | null;
    pageNumber: number;
    author: number | null;
    teachers: Teacher[];
    authorsFailure: number | null;
  } = $props();

  // Navigation state is owned by the URL; the loader provides page and author.
  const loading = $derived(navigating.to?.url.pathname === '/admin/surveys-overview');

  // Question preview of one survey, loaded on demand and kept while it is open.
  let detail = $state<Poll | null>(null);
  let detailLoading = $state(false);
  let detailFailed = $state(false);
  let detailRequest = 0;
  let previewPanel: HTMLElement;

  const previewOpen = $derived(detail !== null || detailLoading || detailFailed);
  const totalPages = $derived(Math.max(1, result?.total_pages ?? 1));

  function overviewHref(targetPage: number, targetAuthor: number | null): string {
    const params = new URLSearchParams();
    if (targetPage > 1) params.set('page', String(targetPage));
    if (targetAuthor !== null) params.set('author', String(targetAuthor));
    const query = params.toString();
    return `/admin/surveys-overview${query ? `?${query}` : ''}`;
  }

  function closePreview() {
    detailRequest++; // ignore any preview response still in flight
    detail = null;
    detailLoading = false;
    detailFailed = false;
  }

  async function loadPage(targetPage: number, targetAuthor = author) {
    if (loading) return;
    closePreview();
    try {
      await goto(overviewHref(targetPage, targetAuthor), {
        keepFocus: true,
        noScroll: true
      });
    } catch {
      // Loader errors are rendered by the route error page.
    }
  }

  async function openPreview(id: number) {
    const request = ++detailRequest;
    detail = null;
    detailFailed = false;
    detailLoading = true;
    try {
      const poll = await surveysApi.get(id);
      if (request === detailRequest) detail = poll;
    } catch {
      if (request === detailRequest) detailFailed = true;
    }
    if (request !== detailRequest) return;
    detailLoading = false;
    await tick();
    previewPanel.focus();
    previewPanel.scrollIntoView({ block: 'start' });
  }

  const card = 'min-w-0 rounded-2xl bg-surface p-4 sm:p-5';
</script>

<svelte:head><title>{t('admin.overview')} · Anketa GYKAS</title></svelte:head>

<main class="my-6">
  <PageHeader title={t('admin.overview')} hint={t('admin.overviewHint')} />

  <section class={[card, 'mb-4']}>
    <label class="block text-sm">
      {t('admin.author')}
      <select
        class="mt-2 field"
        disabled={loading}
        value={author === null ? '' : String(author)}
        onchange={(event) => loadPage(1, parseId(event.currentTarget.value))}
      >
        <option value="">{t('admin.allAuthors')}</option>
        {#each teachers as teacher (teacher.id)}
          <option value={String(teacher.id)}>{teacher.name} {teacher.lastname}</option>
        {/each}
      </select>
    </label>
  </section>

  {#if authorsFailure !== null}
    <Notice>
      {t('admin.authorsFailed')}
      <Button class="ml-2" onclick={() => invalidateAll()}>{t('load.retry')}</Button>
    </Notice>
  {/if}

  <div class="grid items-start gap-5 md:grid-cols-[minmax(0,1.4fr)_minmax(270px,1fr)]">
    <section class={card} aria-busy={loading}>
      {#if loading}
        <p role="status">{t('admin.busy')}</p>
      {:else if failure !== null}
        <LoadError status={failure} />
      {:else if result}
        <div class="flex flex-col gap-3">
          {#each result.payload as poll (poll.id)}
            <article class="rounded-xl border border-line bg-panel p-4 text-sm text-panel-fg">
              <h3 class="font-semibold wrap-anywhere">{poll.name}</h3>
              <p class="mt-1">{poll.teacher.name} {poll.teacher.lastname}</p>
              <p>{formatDateTime(poll.from)} → {formatDateTime(poll.to)}</p>
              <Button class="mt-3" onclick={() => openPreview(poll.id)}>{t('admin.detail')}</Button>
            </article>
          {:else}
            <p class="py-8 text-center text-sm">{t('admin.empty')}</p>
          {/each}
        </div>

        <nav class="mt-4 flex flex-wrap items-center gap-3 text-sm" aria-label={t('ui.pagination')}>
          <Button disabled={pageNumber <= 1} onclick={() => loadPage(pageNumber - 1)}>
            {t('admin.previous')}
          </Button>
          <span>{t('admin.page')} {pageNumber} / {totalPages}</span>
          <Button disabled={pageNumber >= totalPages} onclick={() => loadPage(pageNumber + 1)}>
            {t('admin.next')}
          </Button>
        </nav>
      {/if}
    </section>

    <!-- On narrow screens the preview appears above the list, and only while it is open. -->
    <section
      bind:this={previewPanel}
      class={[card, 'scroll-mt-4 max-md:-order-1', !previewOpen && 'max-md:hidden']}
      aria-busy={detailLoading}
      tabindex="-1"
    >
      <h2 class="mb-4 font-semibold">{t('admin.questions')}</h2>
      {#if detailLoading}
        <p role="status">{t('admin.busy')}</p>
      {:else if detailFailed}
        <Notice tone="error">{t('load.failed')}</Notice>
      {:else if detail}
        <h3 class="mb-3 font-semibold wrap-anywhere">{detail.name}</h3>
        <QuestionList questions={detail.questions ?? []} />
        <Button class="mt-4" onclick={closePreview}>{t('admin.close')}</Button>
      {/if}
    </section>
  </div>
</main>
