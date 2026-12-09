<script lang="ts">
  import { onMount, tick } from 'svelte';
  import { t, i18n } from '$lib/core/i18n/index.svelte';
  import { surveysApi } from '$lib/features/surveys';
  import { usersApi } from '$lib/features/users';
  import type { Poll, PollPage, Teacher } from '$lib/core/api/contracts';
  let result = $state<PollPage | null>(null),
    teachers = $state<Teacher[]>([]);
  let author = $state(''),
    page = $state(1),
    loading = $state(true),
    failed = $state(false);
  let detail = $state<Poll | null>(null),
    detailLoading = $state(false),
    detailFailed = $state(false);
  let detailRequest = 0;
  let previewPanel: HTMLElement;
  let authorsFailed = $state(false);
  async function loadAuthors() {
    authorsFailed = false;
    try {
      teachers = await usersApi.allTeachers();
    } catch {
      authorsFailed = true;
    }
  }
  async function load() {
    loading = true;
    failed = false;
    detail = null;
    detailFailed = false;
    detailRequest++;
    detailLoading = false;
    try {
      result = await surveysApi.overview(author ? [Number(author)] : undefined, page, 12);
    } catch {
      failed = true;
    } finally {
      loading = false;
    }
  }
  onMount(() => {
    void load();
    void loadAuthors();
  });
  async function open(id: number) {
    const request = ++detailRequest;
    detailLoading = true;
    detailFailed = false;
    detail = null;
    try {
      const value = await surveysApi.get(id);
      if (request === detailRequest) detail = value;
    } catch {
      if (request === detailRequest) detailFailed = true;
    } finally {
      if (request === detailRequest) {
        detailLoading = false;
        await tick();
        previewPanel?.focus();
        previewPanel?.scrollIntoView({ block: 'start' });
      }
    }
  }
  const date = (value: string) =>
    new Date(value).toLocaleString(i18n.locale === 'cs' ? 'cs-CZ' : 'en-GB');
</script>

<svelte:head><title>{t('admin.overview')} · Anketa GYKAS</title></svelte:head>
<main class="admin-page">
  <h1>{t('admin.overview')}</h1>
  <p class="hint">{t('admin.overviewHint')}</p>
  <section class="panel">
    <label>
      {t('admin.author')}<select
        disabled={loading}
        bind:value={author}
        onchange={() => {
          page = 1;
          void load();
        }}
      >
        <option value="">{t('admin.allAuthors')}</option>{#each teachers as teacher}<option
            value={String(teacher.id)}
          >
            {teacher.name}
            {teacher.lastname}
          </option>{/each}
      </select>
    </label>
  </section>
  {#if authorsFailed}<p class="feedback info" role="status">
      {t('admin.authorsFailed')}
      <button class="ui-action ui-action--secondary" onclick={loadAuthors}>
        {t('admin.retry')}
      </button>
    </p>{/if}
  <div class="grid">
    <section class="panel" aria-busy={loading}>
      {#if loading}<p role="status">{t('admin.busy')}</p>
      {:else if failed}<p role="alert">{t('admin.loadFailed')}</p>
        <button class="ui-action ui-action--secondary" onclick={load}>
          {t('admin.retry')}
        </button>
      {:else if result}
        {#each result.payload as poll (poll.id)}<article class="item">
            <h3>{poll.name}</h3>
            <p>{poll.teacher.name} {poll.teacher.lastname}</p>
            <p>{date(poll.from)} → {date(poll.to)}</p>
            <div class="actions">
              <button class="ui-action ui-action--secondary" onclick={() => open(poll.id)}>
                {t('admin.detail')}
              </button>
            </div>
          </article>{:else}<p class="empty">{t('admin.empty')}</p>{/each}
        <div class="toolbar">
          <button
            class="ui-action ui-action--secondary"
            disabled={page <= 1 || loading}
            onclick={() => {
              page--;
              void load();
            }}
          >
            {t('admin.previous')}
          </button><span>
            {t('admin.page')}
            {page} / {Math.max(1, result.totalPages)}
          </span><button
            class="ui-action ui-action--secondary"
            disabled={page >= result.totalPages || loading}
            onclick={() => {
              page++;
              void load();
            }}
          >
            {t('admin.next')}
          </button>
        </div>
      {/if}
    </section>
    <section
      class="panel preview-panel"
      class:has-preview={detail !== null || detailLoading || detailFailed}
      aria-busy={detailLoading}
      tabindex="-1"
      bind:this={previewPanel}
    >
      <h2>{t('admin.questions')}</h2>
      {#if detailLoading}<p role="status">{t('admin.busy')}</p>{:else if detailFailed}<p
          role="alert"
        >
          {t('admin.loadFailed')}
        </p>
      {:else if detail}<h3>{detail.name}</h3>
        {#each detail.questions ?? [] as question, index}<article class="item">
            <h3>{index + 1}. {question.name}</h3>
            <p>
              {t(
                question.type === 'OPEN'
                  ? 'editor.open'
                  : question.type === 'CLOSE'
                    ? 'editor.choice'
                    : 'editor.numeric'
              )}
            </p>
            {#if question.type === 'CLOSE'}<ul>
                {#each question.choices as choice}<li>• {choice.name}</li>{/each}
              </ul>{/if}
          </article>{:else}<p>{t('admin.empty')}</p>{/each}<button
          class="ui-action ui-action--secondary"
          onclick={() => (detail = null)}
        >
          {t('admin.close')}
        </button>{/if}
    </section>
  </div>
</main>
