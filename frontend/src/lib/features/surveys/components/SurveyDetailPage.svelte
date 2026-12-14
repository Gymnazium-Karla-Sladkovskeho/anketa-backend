<script lang="ts">
  import { onMount, untrack } from 'svelte';
  import { goto, invalidateAll } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import type { Poll } from '$lib/core/api/contracts';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { Button, ConfirmBox, Notice } from '$lib/core/ui';
  import { formatDateTime } from '$lib/core/utils';
  import { surveysApi } from '../api/surveys.api';
  import { closingDate, localDateTime } from '../model/dates';
  import { pollPhase } from '../model/phase';
  import QuestionList from './QuestionList.svelte';

  let { poll }: { poll: Poll | null } = $props();

  // The page keeps its own copy so that a saved closing date shows without reloading.
  let current = $state(untrack(() => (poll ? structuredClone($state.snapshot(poll)) : null)));
  let closing = $state(untrack(() => (poll ? localDateTime(poll.to) : '')));
  let now = $state(Date.now());
  let busy = $state(false);
  let saved = $state(false);
  let deleted = $state(false);
  let error = $state<MessageKey | null>(null);

  type Confirmation = { action: 'delete' } | { action: 'reopen' | 'close'; closingDate: string };
  let confirming = $state<Confirmation | null>(null);

  const phase = $derived(current ? pollPhase(current, now) : null);
  const dirty = $derived(!!current && closing !== localDateTime(current.to));
  const phaseLabel: Record<string, MessageKey> = {
    inactive: 'teacher.inactive',
    active: 'surveys.active',
    closed: 'surveys.completed'
  };
  const confirmMessage: Record<Confirmation['action'], MessageKey> = {
    delete: 'detail.deleteConfirm',
    reopen: 'detail.reopenConfirm',
    close: 'detail.closeConfirm'
  };

  onMount(() => {
    const timer = setInterval(() => (now = Date.now()), 30_000);
    return () => clearInterval(timer);
  });

  function failure(e: unknown, fallback: MessageKey): MessageKey {
    return e instanceof ApiError && e.status === 401 ? 'editor.expired' : fallback;
  }

  /** Changing the closing date across "now" reopens or closes the survey, so ask first. */
  async function save(event: SubmitEvent) {
    event.preventDefault();
    if (!current || busy || !dirty) return;
    error = null;
    saved = false;
    const to = closingDate(closing, current.from);
    if (!to) {
      error = 'detail.invalidDate';
      return;
    }
    const instant = Date.now();
    const wasClosed = pollPhase(current, instant) === 'closed';
    const willBeClosed = Date.parse(to) <= instant;
    if (wasClosed && !willBeClosed) confirming = { action: 'reopen', closingDate: to };
    else if (!wasClosed && willBeClosed) confirming = { action: 'close', closingDate: to };
    else await updateClosingDate(to);
  }

  async function updateClosingDate(to: string) {
    if (!current || busy) return;
    busy = true;
    error = null;
    try {
      await surveysApi.changeClosingDate(current.id, to);
      current.to = to;
      closing = localDateTime(to);
      saved = true;
      confirming = null;
      now = Date.now();
    } catch (e) {
      error = failure(e, 'detail.saveFailed');
    } finally {
      busy = false;
    }
  }

  async function remove() {
    if (!current || busy) return;
    busy = true;
    error = null;
    try {
      await surveysApi.remove(current.id);
      deleted = true;
      confirming = null;
    } catch (e) {
      error = failure(e, 'detail.deleteFailed');
    } finally {
      busy = false;
    }
    // The deletion notice stays visible if navigation fails.
    if (deleted) await goto('/surveys', { invalidateAll: true }).catch(() => {});
  }

  function confirm() {
    if (!confirming) return;
    if (confirming.action === 'delete') void remove();
    else void updateClosingDate(confirming.closingDate);
  }

  const card = 'mb-5 rounded-2xl bg-surface px-4 py-5 sm:p-6';
</script>

<svelte:head><title>{current?.name ?? t('teacher.detail')} · Anketa GYKAS</title></svelte:head>

<main class="mx-auto my-6 max-w-212">
  <a class="mb-2 inline-flex min-h-11 items-center text-sm hover:underline" href="/surveys">
    ← {t('filling.back')}
  </a>

  {#if deleted}
    <section class={card}><Notice tone="success" focus>{t('pdf.deleted')}</Notice></section>
  {:else if current}
    <section class={card}>
      <div class="mb-6 flex flex-col items-start justify-between gap-4 sm:flex-row">
        <h1 class="min-w-0 text-[1.6rem] leading-snug font-semibold wrap-anywhere sm:text-[1.9rem]">
          {current.name}
        </h1>
        {#if phase}
          <span class="shrink-0 rounded-lg bg-panel px-2.5 py-2 text-sm">
            {t(phaseLabel[phase])}
          </span>
        {/if}
      </div>

      <dl class="mb-4 grid gap-4 text-sm sm:grid-cols-3">
        <div>
          <dt class="mb-1.5 opacity-75">{t('admin.author')}</dt>
          <dd class="wrap-anywhere">{current.teacher.name} {current.teacher.lastname}</dd>
        </div>
        <div>
          <dt class="mb-1.5 opacity-75">{t('editor.from')}</dt>
          <dd>{formatDateTime(current.from)}</dd>
        </div>
        <div>
          <dt class="mb-1.5 opacity-75">{t('editor.to')}</dt>
          <dd>{formatDateTime(current.to)}</dd>
        </div>
      </dl>
      <p class="my-3 text-sm opacity-80">{t('detail.immutable')}</p>

      <h2 class="mt-6 mb-4 font-semibold">{t('admin.questions')}</h2>
      <QuestionList questions={current.questions ?? []} />
    </section>

    <section class={card} aria-labelledby="dates-title">
      <h2 id="dates-title" class="mb-2 font-semibold">{t('detail.schedule')}</h2>
      <p class="mb-4 text-sm leading-relaxed opacity-80">{t('detail.dateHint')}</p>

      <form onsubmit={save} novalidate>
        <fieldset class="min-w-0" disabled={busy || confirming !== null}>
          <label class="mb-2 block text-sm" for="closing-date">{t('editor.to')}</label>
          <input
            id="closing-date"
            class="mb-4 field max-w-90"
            type="datetime-local"
            step="1"
            required
            bind:value={closing}
          />
          <Button variant="primary" type="submit" disabled={!dirty}>
            {t(busy ? 'editor.saving' : 'detail.saveDate')}
          </Button>
        </fieldset>
      </form>

      {#if saved}<Notice tone="success" focus>{t('detail.saved')}</Notice>{/if}
      {#if error}<Notice tone="error" focus>{t(error)}</Notice>{/if}
      {#if confirming}
        <ConfirmBox
          message={t(confirmMessage[confirming.action])}
          danger={confirming.action === 'delete'}
          {busy}
          onconfirm={confirm}
          oncancel={() => (confirming = null)}
        />
      {/if}

      <div class="mt-6 flex flex-wrap gap-3">
        {#if phase === 'closed'}
          <Button variant="primary" href={`/surveys/${current.id}/results`}>
            {t('detail.resultsPdf')} →
          </Button>
        {/if}
        <Button
          variant="danger"
          disabled={busy || confirming !== null}
          onclick={() => {
            confirming = { action: 'delete' };
            error = null;
          }}
        >
          {t('detail.delete')}
        </Button>
      </div>
    </section>
  {:else}
    <section class={card}>
      <Notice tone="error">{t('filling.loadFailed')}</Notice>
      <Button onclick={() => invalidateAll()}>{t('load.retry')}</Button>
    </section>
  {/if}
</main>
