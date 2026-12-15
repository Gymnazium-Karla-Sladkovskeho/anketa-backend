<script lang="ts">
  import { untrack } from 'svelte';
  import { beforeNavigate, invalidateAll } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import type { Template, TemplateInput, TemplateSummary } from '$lib/core/api/contracts';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { Button, FieldError, Notice } from '$lib/core/ui';
  import { focusOnMount } from '$lib/core/utils';
  import { createFieldFocus } from '../model/field-focus';
  import {
    draftQuestion,
    invalidQuestionFields,
    questionPayload,
    questionsValid
  } from '../model/questions';
  import type { DraftQuestion } from '../model/questions';
  import QuestionEditor from './QuestionEditor.svelte';

  type Source = TemplateSummary & { global: boolean };
  type Period = { from: string; to: string };

  /** Edits a survey (with dates) or a template (questions only). */
  let {
    mode,
    returnHref,
    initial = null,
    initialGlobal = false,
    sources = [],
    sourceFailed = false,
    loadTemplate,
    onsaveAsTemplate,
    onsave
  }: {
    mode: 'survey' | 'template';
    returnHref?: string;
    initial?: Template | null;
    initialGlobal?: boolean;
    sources?: Source[];
    sourceFailed?: boolean;
    loadTemplate?: (id: number, global: boolean) => Promise<Template>;
    onsaveAsTemplate?: (document: TemplateInput) => Promise<void>;
    onsave: (document: TemplateInput, period: Period | null) => Promise<void>;
  } = $props();

  const sourceKey = (id: number, global: boolean) => `${global ? 'global' : 'local'}-${id}`;
  const fieldFocus = createFieldFocus();
  const registerField = fieldFocus.register;
  // Questions of a global template are fixed when a survey is created from it.
  const lockQuestions = untrack(() => mode === 'survey' && initialGlobal);

  let name = $state(untrack(() => initial?.name ?? ''));
  let questions = $state<DraftQuestion[]>(
    untrack(
      () =>
        initial?.questions.map((question) => draftQuestion(question, lockQuestions)) ?? [
          draftQuestion()
        ]
    )
  );
  let selectedSource = $state(untrack(() => (initial ? sourceKey(initial.id, initialGlobal) : '')));

  // Leaving with unsaved changes (menu link, back button, closing the tab) asks first.
  beforeNavigate((navigation) => {
    if (!dirty) return;
    if (navigation.type === 'leave') navigation.cancel();
    else if (!window.confirm(t('ui.discardConfirm'))) navigation.cancel();
  });

  /** Value for a datetime-local input, in local time. */
  function inputDateTime(date: Date): string {
    return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
  }
  let from = $state(inputDateTime(new Date(Date.now() + 5 * 60_000)));
  let to = $state(inputDateTime(new Date(Date.now() + 7 * 86_400_000)));

  let loading = $state(false);
  let saving = $state(false);
  let saved = $state(false);
  let savingTemplate = $state(false);
  let savedTemplateSignature = $state('');
  let showValidation = $state(false);
  let showPeriodValidation = $state(false);
  let errorKey = $state<MessageKey | null>(null);

  const busy = $derived(saving || loading || savingTemplate);
  const draft = $derived<TemplateInput>({
    name: name.trim(),
    questions: questionPayload(questions)
  });
  const templateSaved = $derived(savedTemplateSignature === JSON.stringify(draft));
  // Everything the user can change; for a survey that includes its dates.
  const snapshot = $derived(JSON.stringify(mode === 'survey' ? { draft, from, to } : draft));
  // What the form held when it opened or was last filled from a template.
  let baseline = $state(untrack(() => snapshot));
  const dirty = $derived(!saved && snapshot !== baseline);
  const hasContent = $derived(
    draft.name !== '' || draft.questions.some((question) => question.name !== '')
  );
  const submitLabel = $derived<MessageKey>(
    saving ? 'editor.saving' : mode === 'survey' ? 'editor.createUnassigned' : 'editor.saveTemplate'
  );
  const heading = $derived<MessageKey>(
    mode === 'survey' ? 'editor.newSurvey' : initial ? 'editor.editTemplate' : 'editor.newTemplate'
  );
  const backHref = $derived(returnHref ?? (mode === 'survey' ? '/surveys' : '/templates'));
  const backLabel = $derived<MessageKey>(
    mode === 'survey' ? 'filling.back' : 'editor.backTemplates'
  );

  // Set on submit: the default start (now + 5 min) passes while the survey is being written.
  let startInPast = $state(false);
  const fromInvalid = $derived(
    showPeriodValidation && (!Number.isFinite(Date.parse(from)) || startInPast)
  );
  const toInvalid = $derived(
    showPeriodValidation && (!Number.isFinite(Date.parse(to)) || Date.parse(to) <= Date.parse(from))
  );

  async function focusField(id: string) {
    await fieldFocus.focus(id);
  }

  function failure(error: unknown, fallback: MessageKey): MessageKey {
    return error instanceof ApiError && error.status === 401 ? 'editor.expired' : fallback;
  }

  /** Shows field errors and focuses the first invalid field. */
  function validateDocument(): boolean {
    showValidation = true;
    if (name.trim() && questionsValid(questions)) return true;
    errorKey = 'editor.invalidQuestions';
    const firstInvalid = !name.trim()
      ? 'document-name'
      : (invalidQuestionFields(questions)[0] ?? 'add-question');
    void focusField(firstInvalid);
    return false;
  }

  function validatePeriod(): Period | null {
    showPeriodValidation = true;
    const start = Date.parse(from);
    const end = Date.parse(to);
    // A minute of slack, as datetime-local has no seconds.
    startInPast = Number.isFinite(start) && start < Date.now() - 60_000;
    if (startInPast) {
      errorKey = 'editor.startInPast';
      void focusField('opens-at');
      return null;
    }
    if (Number.isFinite(start) && Number.isFinite(end) && end > start) {
      return { from: new Date(start).toISOString(), to: new Date(end).toISOString() };
    }
    errorKey = 'editor.invalidDates';
    void focusField(Number.isFinite(start) ? 'closes-at' : 'opens-at');
    return null;
  }

  async function applySource() {
    if (busy || !loadTemplate) return;
    if (hasContent && !window.confirm(t('editor.replaceConfirm'))) return;
    loading = true;
    errorKey = null;
    try {
      const source = sources.find((item) => sourceKey(item.id, item.global) === selectedSource);
      if (!source) {
        name = '';
        questions = [draftQuestion()];
      } else {
        const template = await loadTemplate(source.id, source.global);
        name = template.name;
        questions = template.questions.map((question) => draftQuestion(question, source.global));
      }
      baseline = snapshot;
    } catch {
      errorKey = 'editor.templateLoadFailed';
    } finally {
      loading = false;
    }
  }

  async function saveAsTemplate() {
    if (busy || saved || templateSaved || !onsaveAsTemplate) return;
    errorKey = null;
    if (!validateDocument()) return;
    savingTemplate = true;
    const snapshot = draft;
    try {
      await onsaveAsTemplate(snapshot);
      savedTemplateSignature = JSON.stringify(snapshot);
      // The template is saved; a failed refresh must not invite a duplicate save.
      await invalidateAll().catch(() => {});
    } catch (error) {
      errorKey = failure(error, 'editor.templateSaveFailed');
    } finally {
      savingTemplate = false;
    }
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (busy || saved) return;
    errorKey = null;
    if (!validateDocument()) return;
    const period = mode === 'survey' ? validatePeriod() : null;
    if (mode === 'survey' && !period) return;
    saving = true;
    try {
      await onsave(draft, period);
      saved = true;
      await invalidateAll().catch(() => {});
    } catch (error) {
      errorKey = failure(error, 'editor.saveFailed');
    } finally {
      saving = false;
    }
  }

  const label = 'mt-4 mb-2 block text-sm font-semibold';
  const card = 'rounded-2xl bg-surface px-4 py-5 sm:p-7';
</script>

<svelte:head><title>{t(heading)} · Anketa GYKAS</title></svelte:head>

<main class="mx-auto my-5 max-w-200 sm:my-6">
  <a class="mb-2 inline-flex min-h-11 items-center text-sm hover:underline" href={backHref}>
    ← {t(backLabel)}
  </a>

  {#if saved}
    <section class={[card, 'outline-none']} role="status" use:focusOnMount>
      <h1 class="mb-4 text-[1.6rem] font-semibold sm:text-[1.9rem]">
        {t(mode === 'survey' ? 'editor.surveySaved' : 'editor.templateSaved')}
      </h1>
      {#if mode === 'survey'}<p class="leading-relaxed">{t('editor.savedUnassigned')}</p>{/if}
      <Button variant="primary" href={backHref} class="mt-6">{t(backLabel)} →</Button>
    </section>
  {:else}
    <form onsubmit={submit} novalidate aria-busy={busy}>
      <fieldset class="min-w-0" disabled={busy}>
        <div class={card}>
          <h1 class="mb-6 text-[1.6rem] font-semibold sm:text-[1.9rem]">{t(heading)}</h1>

          {#if mode === 'survey'}
            <label class={label} for="source-template">{t('editor.source')}</label>
            <div class="flex flex-col gap-3 sm:flex-row">
              <select id="source-template" class="field min-w-0 flex-1" bind:value={selectedSource}>
                <option value="">{t('editor.fromScratch')}</option>
                {#each sources as source (sourceKey(source.id, source.global))}
                  <option value={sourceKey(source.id, source.global)}>
                    {source.name} · {t(source.global ? 'templates.global' : 'templates.personal')}
                  </option>
                {/each}
              </select>
              <Button variant="primary" disabled={busy || !loadTemplate} onclick={applySource}>
                {t(loading ? 'editor.loadingTemplate' : 'editor.useTemplate')}
              </Button>
            </div>
            {#if sourceFailed}<Notice>{t('editor.sourcesFailed')}</Notice>{/if}
          {/if}

          <label class={label} for="document-name">
            {t(mode === 'survey' ? 'editor.surveyName' : 'editor.templateName')}
          </label>
          <input
            id="document-name"
            class="field"
            required
            use:registerField={'document-name'}
            bind:value={name}
            aria-invalid={(showValidation && !name.trim()) || undefined}
            aria-describedby={showValidation && !name.trim() ? 'document-name-error' : undefined}
          />
          {#if showValidation && !name.trim()}
            <FieldError id="document-name-error">{t('ui.requiredField')}</FieldError>
          {/if}

          {#if mode === 'survey'}
            <div class="grid sm:grid-cols-2 sm:gap-4">
              <div>
                <label class={label} for="opens-at">{t('editor.from')}</label>
                <input
                  id="opens-at"
                  class="field"
                  type="datetime-local"
                  required
                  use:registerField={'opens-at'}
                  bind:value={from}
                  aria-invalid={fromInvalid || undefined}
                  aria-describedby={fromInvalid ? 'opens-error' : undefined}
                />
                {#if fromInvalid}<FieldError id="opens-error">
                    {t(startInPast ? 'editor.startInPast' : 'editor.invalidDates')}
                  </FieldError>{/if}
              </div>
              <div>
                <label class={label} for="closes-at">{t('editor.to')}</label>
                <input
                  id="closes-at"
                  class="field"
                  type="datetime-local"
                  required
                  use:registerField={'closes-at'}
                  bind:value={to}
                  aria-invalid={toInvalid || undefined}
                  aria-describedby={toInvalid ? 'closes-error' : undefined}
                />
                {#if toInvalid}<FieldError id="closes-error">
                    {t('editor.invalidDates')}
                  </FieldError>{/if}
              </div>
            </div>

            <section
              class="mt-6 rounded-xl bg-panel p-5 text-panel-fg"
              aria-labelledby="participants-title"
            >
              <h2 id="participants-title" class="text-sm font-semibold">
                {t('editor.participants')}
              </h2>
              <p class="mt-2 text-sm leading-relaxed">{t('editor.unassigned')}</p>
            </section>
          {/if}

          <div class="mt-7 flex flex-col gap-5">
            {#each questions as question, index (question.key)}
              <QuestionEditor
                {index}
                {showValidation}
                {registerField}
                bind:question={questions[index]}
                onremove={() => (questions = questions.filter((item) => item.key !== question.key))}
              />
            {/each}
          </div>
          <button
            id="add-question"
            type="button"
            class="mt-5 w-full rounded-xl border border-dashed border-line p-4 text-sm hover:bg-row"
            onclick={() => questions.push(draftQuestion())}
          >
            ＋ {t('editor.addQuestion')}
          </button>
        </div>

        {#if errorKey}<Notice tone="error" focus>{t(errorKey)}</Notice>{/if}

        {#if mode === 'survey' && onsaveAsTemplate}
          {#if templateSaved}<Notice tone="success">{t('editor.templateSavedInline')}</Notice>{/if}
          <div class="mt-4 grid gap-4 sm:grid-cols-2">
            <Button disabled={busy || templateSaved} onclick={saveAsTemplate}>
              {t(savingTemplate ? 'editor.saving' : 'editor.saveAsTemplate')}
            </Button>
            <Button variant="primary" type="submit">
              {t(saving ? 'editor.saving' : 'editor.createUnassigned')}
            </Button>
          </div>
        {:else}
          <Button variant="primary" type="submit" class="mt-4 w-full">
            {t(submitLabel)}
          </Button>
        {/if}
      </fieldset>
    </form>
  {/if}
</main>
