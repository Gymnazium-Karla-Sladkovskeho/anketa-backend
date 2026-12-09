<script lang="ts">
  import { onMount, untrack } from 'svelte';
  import { goto, invalidateAll } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import { i18n, t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import type { Poll } from '$lib/core/api/contracts';
  import { surveysApi } from '../api/surveys.api';
  import { localDateTime, closingDate } from '../model/dates';
  import { pollPhase } from '../model/phase';
  let { poll }: { poll: Poll | null } = $props();
  let current = $state(untrack(() => (poll ? structuredClone($state.snapshot(poll)) : null)));
  let closing = $state(untrack(() => (poll ? localDateTime(poll.to) : '')));
  let now = $state(Date.now()),
    busy = $state(false),
    saved = $state(false),
    deleted = $state(false);
  let confirming = $state<'delete' | 'reopen' | 'close' | null>(null);
  let pendingDate = $state<string | null>(null),
    error = $state<MessageKey | null>(null);
  const phase = $derived(current ? pollPhase(current, now) : null);
  const dirty = $derived(!!current && closing !== localDateTime(current.to));
  const date = (value: string) =>
    new Date(value).toLocaleString(i18n.locale === 'cs' ? 'cs-CZ' : 'en-GB');
  onMount(() => {
    const timer = setInterval(() => (now = Date.now()), 30_000);
    return () => clearInterval(timer);
  });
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
    if (pollPhase(current, instant) === 'closed' && Date.parse(to) > instant) {
      pendingDate = to;
      confirming = 'reopen';
      return;
    }
    if (pollPhase(current, instant) !== 'closed' && Date.parse(to) <= instant) {
      pendingDate = to;
      confirming = 'close';
      return;
    }
    await update(to);
  }
  async function update(to: string) {
    if (!current || busy) return;
    busy = true;
    error = null;
    const id = current.id;
    try {
      await surveysApi.changeClosingDate(id, to);
      current.to = to;
      closing = localDateTime(to);
      saved = true;
      confirming = null;
      pendingDate = null;
      now = Date.now();
    } catch (e) {
      error = e instanceof ApiError && e.status === 401 ? 'editor.expired' : 'detail.saveFailed';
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
      error = e instanceof ApiError && e.status === 401 ? 'editor.expired' : 'detail.deleteFailed';
    } finally {
      busy = false;
    }
    if (deleted) {
      try {
        await goto('/surveys', { invalidateAll: true });
      } catch {
        /* Keep the successful deletion visible. */
      }
    }
  }
</script>

<svelte:head><title>{current?.name ?? t('teacher.detail')} · Anketa GYKAS</title></svelte:head>
<main>
  <a class="back" href="/surveys">← {t('filling.back')}</a>
  {#if deleted}<section><p class="feedback" role="status">{t('pdf.deleted')}</p></section>
  {:else if current}
    <section>
      <div class="heading">
        <h1>{current.name}</h1>
        <span class="badge">
          {t(
            phase === 'inactive'
              ? 'teacher.inactive'
              : phase === 'active'
                ? 'surveys.active'
                : 'surveys.completed'
          )}
        </span>
      </div>
      <dl>
        <div>
          <dt>{t('admin.author')}</dt>
          <dd>{current.teacher.name} {current.teacher.lastname}</dd>
        </div>
        <div>
          <dt>{t('editor.from')}</dt>
          <dd>{date(current.from)}</dd>
        </div>
        <div>
          <dt>{t('editor.to')}</dt>
          <dd>{date(current.to)}</dd>
        </div>
      </dl>
      <p class="hint">{t('detail.immutable')}</p>
      <div class="questions">
        <h2>{t('admin.questions')}</h2>
        {#each current.questions ?? [] as question, index}<article>
            <h3>{index + 1}. {question.name}</h3>
            <p class="hint">
              {t(
                question.type === 'OPEN'
                  ? 'editor.open'
                  : question.type === 'CLOSE'
                    ? 'editor.choice'
                    : 'editor.numeric'
              )}
            </p>
            {#if question.type === 'CLOSE'}<ul>
                {#each question.choices as choice}<li>{choice.name}</li>{/each}
              </ul>{/if}
          </article>{:else}<p>{t('detail.noQuestions')}</p>{/each}
      </div>
    </section>
    <section aria-labelledby="dates-title">
      <h2 id="dates-title">{t('detail.schedule')}</h2>
      <p class="hint">{t('detail.dateHint')}</p>
      <form onsubmit={save}>
        <fieldset disabled={busy || confirming !== null}>
          <label for="closing-date">{t('editor.to')}</label><input
            id="closing-date"
            type="datetime-local"
            step="1"
            bind:value={closing}
            required
          />
          <button class="primary ui-action ui-action--primary" type="submit" disabled={!dirty}>
            {t(busy ? 'editor.saving' : 'detail.saveDate')}
          </button>
        </fieldset>
      </form>
      {#if saved}<p class="feedback" role="status">{t('detail.saved')}</p>{/if}
      {#if error}<p role="alert">{t(error)}</p>{/if}
      {#if confirming}
        <div class="confirm" role="group" aria-label={t('admin.confirm')}>
          <p>
            {t(
              confirming === 'delete'
                ? 'detail.deleteConfirm'
                : confirming === 'reopen'
                  ? 'detail.reopenConfirm'
                  : 'detail.closeConfirm'
            )}
          </p>
          <button
            class="ui-action ui-action--secondary"
            disabled={busy}
            class:ui-action--danger={confirming === 'delete'}
            onclick={() =>
              confirming === 'delete' ? remove() : pendingDate ? update(pendingDate) : undefined}
          >
            {t('admin.confirm')}
          </button>
          <button
            class="ui-action ui-action--secondary"
            disabled={busy}
            onclick={() => {
              confirming = null;
              pendingDate = null;
            }}
          >
            {t('admin.cancel')}
          </button>
        </div>
      {/if}
      <div class="actions">
        {#if phase === 'closed'}<a
            class="button primary ui-action ui-action--primary"
            href={`/surveys/${current.id}/results`}
          >
            {t('teacher.results')} / PDF →
          </a>{/if}
        <button
          class="danger ui-action ui-action--danger"
          disabled={busy || confirming !== null}
          onclick={() => {
            confirming = 'delete';
            error = null;
          }}
        >
          {t('detail.delete')}
        </button>
      </div>
    </section>
  {:else}<section>
      <p role="alert">{t('filling.loadFailed')}</p>
      <button class="ui-action ui-action--secondary" onclick={() => invalidateAll()}>
        {t('admin.retry')}
      </button>
    </section>{/if}
</main>

<style>
  main {
    max-width: 850px;
    margin: 1.5rem auto;
    padding-bottom: 1.5rem;
  }
  .back {
    font-size: 0.875rem;
    display: inline-block;
    margin-bottom: 1rem;
  }
  section {
    background: var(--surface);
    border-radius: 0.85rem;
    padding: 1.5rem;
    margin-bottom: 1.25rem;
  }
  .heading {
    display: flex;
    gap: 1rem;
    justify-content: space-between;
    align-items: start;
    margin-bottom: 1.5rem;
  }
  h1 {
    font:
      1.9rem/1.3 Arial,
      Helvetica,
      sans-serif;
    font-weight: 600;
    overflow-wrap: anywhere;
    min-width: 0;
  }
  h2 {
    font-size: 1.05rem;
    font-weight: 600;
    margin-bottom: 1rem;
  }
  h3 {
    font-size: 0.9rem;
    font-weight: 600;
    overflow-wrap: anywhere;
  }
  .badge {
    font-size: 0.875rem;
    padding: 0.5rem 0.65rem;
    background: var(--panel);
    border-radius: 0.5rem;
    flex-shrink: 0;
  }
  dl {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 1rem;
    margin-bottom: 1rem;
  }
  dt {
    font-size: 0.875rem;
    opacity: 0.75;
    margin-bottom: 0.4rem;
  }
  dd {
    font-size: 0.875rem;
    overflow-wrap: anywhere;
  }
  p,
  li {
    font-size: 0.875rem;
    line-height: 1.7;
  }
  .hint {
    opacity: 0.8;
    margin: 0.75rem 0;
  }
  .questions {
    margin-top: 1.5rem;
  }
  article {
    padding: 1rem;
    background: var(--panel);
    color: var(--panel-text);
    border: 1px solid var(--row-border);
    border-radius: 0.65rem;
    margin-bottom: 0.8rem;
  }
  ul {
    list-style: disc;
    padding-left: 1.2rem;
  }
  label {
    display: block;
    margin-bottom: 0.5rem;
    font-size: 0.875rem;
  }
  input {
    display: block;
    width: 100%;
    max-width: 360px;
    margin-bottom: 1rem;
    background: #fff;
    color: #294350;
    padding: 0.7rem;
    border: 1px solid #97aab4;
    border-radius: 0.5rem;
  }
  button,
  .button {
    display: inline-block;
    font-size: 0.875rem;
    padding: 0.75rem 1rem;
    border-radius: 0.65rem;
    border: 1px solid var(--row-border);
    background: var(--row);
    color: var(--panel-text);
  }
  .primary {
    background: #355e76;
    color: white;
  }
  .danger {
    border-color: #b97979;
  }
  button:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }
  .actions {
    display: flex;
    flex-wrap: wrap;
    gap: 0.75rem;
    margin-top: 1.5rem;
  }
  .confirm {
    padding: 1rem;
    margin-top: 1rem;
    border: 1px solid var(--row-border);
    border-radius: 0.65rem;
  }
  .confirm button {
    margin: 0.75rem 0.5rem 0 0;
  }
  @media (max-width: 700px) {
    main {
      padding: 0 0.75rem 1.5rem;
    }
    section {
      padding: 1.25rem 1rem;
    }
    .heading {
      flex-direction: column;
    }
    h1 {
      font-size: 1.6rem;
    }
    dl {
      grid-template-columns: 1fr;
    }
  }
</style>
