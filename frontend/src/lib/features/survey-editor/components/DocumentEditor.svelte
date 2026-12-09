<script lang="ts">
  import { untrack, tick } from 'svelte';
  import { invalidateAll } from '$app/navigation';
  import { Button } from '$lib/core/ui';
  import { ApiError } from '$lib/core/api';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import type { Template, TemplateInput, TemplateSummary } from '$lib/core/api/contracts';
  import {
    draftQuestion,
    questionPayload,
    questionsValid,
    invalidQuestionFields
  } from '../model/questions';
  import type { DraftQuestion } from '../model/questions';
  import QuestionEditor from './QuestionEditor.svelte';

  type Source = TemplateSummary & { global: boolean };
  type Period = { from: string; to: string };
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

  let name = $state(untrack(() => initial?.name ?? ''));
  let questions = $state<DraftQuestion[]>(
    untrack(
      () =>
        initial?.questions.map((question) =>
          draftQuestion(question, mode === 'survey' && initialGlobal)
        ) ?? [draftQuestion()]
    )
  );
  let selectedSource = $state(
    untrack(() => (initial ? `${initialGlobal ? 'global' : 'local'}-${initial.id}` : ''))
  );
  let loading = $state(false);
  let saving = $state(false);
  let saved = $state(false);
  let savingTemplate = $state(false);
  let savedTemplateSignature = $state('');
  const documentSignature = $derived(
    JSON.stringify({ name: name.trim(), questions: questionPayload(questions) })
  );
  const templateSaved = $derived(savedTemplateSignature === documentSignature);
  const busy = $derived(saving || loading || savingTemplate);
  let showValidation = $state(false);
  let showPeriodValidation = $state(false);
  async function focusField(id: string) {
    await tick();
    const field = document.getElementById(id);
    field?.focus({ preventScroll: true });
    field?.scrollIntoView({ block: 'center' });
  }
  function validateDocument(): boolean {
    showValidation = true;
    if (!name.trim() || !questionsValid(questions)) {
      errorKey = 'editor.invalidQuestions';
      void focusField(
        !name.trim() ? 'document-name' : (invalidQuestionFields(questions)[0] ?? 'add-question')
      );
      return false;
    }
    return true;
  }
  let errorKey = $state<MessageKey | null>(null);
  const heading = $derived(
    mode === 'survey' ? 'editor.newSurvey' : initial ? 'editor.editTemplate' : 'editor.newTemplate'
  );
  const backHref = $derived(returnHref ?? (mode === 'survey' ? '/surveys' : '/templates'));

  function localDateTime(date: Date): string {
    return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
  }
  let from = $state(localDateTime(new Date(Date.now() + 5 * 60_000)));
  let to = $state(localDateTime(new Date(Date.now() + 7 * 86400_000)));

  async function selectSource() {
    const value = selectedSource;
    if (busy || !loadTemplate) return;
    if (!window.confirm(t('editor.replaceConfirm'))) return;
    loading = true;
    errorKey = null;
    try {
      if (!value) {
        name = '';
        questions = [draftQuestion()];
      } else {
        const source = sources.find(
          (item) => `${item.global ? 'global' : 'local'}-${item.id}` === value
        );
        if (!source) throw new Error('Unknown template');
        const template = await loadTemplate(source.id, source.global);
        name = template.name;
        questions = template.questions.map((question) => draftQuestion(question, source.global));
      }
      selectedSource = value;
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
    const document = { name: name.trim(), questions: questionPayload(questions) };
    try {
      await onsaveAsTemplate(document);
      savedTemplateSignature = JSON.stringify(document);
      try {
        await invalidateAll();
      } catch {
        // The template was saved. A refresh failure must not invite duplicate saves.
      }
    } catch (error) {
      errorKey =
        error instanceof ApiError && error.status === 401
          ? 'editor.expired'
          : 'editor.templateSaveFailed';
    } finally {
      savingTemplate = false;
    }
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (busy || saved) return;
    errorKey = null;
    if (!validateDocument()) return;
    let period: Period | null = null;
    if (mode === 'survey') {
      showPeriodValidation = true;
      const start = Date.parse(from),
        end = Date.parse(to);
      if (!Number.isFinite(start) || !Number.isFinite(end) || end <= start) {
        errorKey = 'editor.invalidDates';
        void focusField(!Number.isFinite(start) ? 'opens-at' : 'closes-at');
        return;
      }
      period = { from: new Date(start).toISOString(), to: new Date(end).toISOString() };
    }
    saving = true;
    try {
      await onsave({ name: name.trim(), questions: questionPayload(questions) }, period);
      saved = true;
      try {
        await invalidateAll();
      } catch {
        // Saving succeeded. Keep its confirmation even if refreshing route data fails.
      }
    } catch (error) {
      errorKey =
        error instanceof ApiError && error.status === 401 ? 'editor.expired' : 'editor.saveFailed';
    } finally {
      saving = false;
    }
  }
</script>

<svelte:head><title>{t(heading)} · Anketa GYKAS</title></svelte:head>

<main class="editor-page">
  <a class="back-link" href={backHref}>
    ← {t(mode === 'survey' ? 'filling.back' : 'editor.backTemplates')}
  </a>
  {#if saved}
    <section class="success" role="status">
      <h1>{t(mode === 'survey' ? 'editor.surveySaved' : 'editor.templateSaved')}</h1>
      {#if mode === 'survey'}<p>{t('editor.savedUnassigned')}</p>{/if}
      <a class="primary-link ui-action ui-action--primary" href={backHref}>
        {t(mode === 'survey' ? 'filling.back' : 'editor.backTemplates')} →
      </a>
    </section>
  {:else}
    <form onsubmit={submit} novalidate aria-busy={busy}>
      <fieldset disabled={busy}>
        <div class="form-panel">
          <h1>{t(heading)}</h1>
          {#if mode === 'survey'}
            <label for="source-template">{t('editor.source')}</label>
            <div class="template-picker">
              <select id="source-template" bind:value={selectedSource}>
                <option value="">{t('editor.fromScratch')}</option>
                {#each sources as source (`${source.global}-${source.id}`)}
                  <option value={`${source.global ? 'global' : 'local'}-${source.id}`}>
                    {source.name} · {t(source.global ? 'templates.global' : 'templates.personal')}
                  </option>
                {/each}
              </select>
              <Button
                variant="primary"
                type="button"
                color="#355e76"
                onclick={selectSource}
                disabled={busy || !loadTemplate}
              >
                {t(loading ? 'editor.loadingTemplate' : 'editor.useTemplate')}
              </Button>
            </div>
            {#if sourceFailed}<p class="hint" role="status">
                {t('editor.sourcesFailed')}
              </p>{/if}
            {#if loading}<p role="status">{t('editor.loadingTemplate')}</p>{/if}
          {/if}
          <label for="document-name">
            {t(mode === 'survey' ? 'editor.surveyName' : 'editor.templateName')}
          </label>
          <input
            id="document-name"
            bind:value={name}
            aria-invalid={(showValidation && !name.trim()) || undefined}
            aria-describedby={showValidation && !name.trim() ? 'document-name-error' : undefined}
            required
          />
          {#if showValidation && !name.trim()}<p class="field-error" id="document-name-error">
              {t('ui.requiredField')}
            </p>{/if}
          {#if mode === 'survey'}
            <div class="dates">
              <div>
                <label for="opens-at">{t('editor.from')}</label><input
                  id="opens-at"
                  type="datetime-local"
                  bind:value={from}
                  aria-invalid={(showPeriodValidation && !Number.isFinite(Date.parse(from))) ||
                    undefined}
                  aria-describedby={showPeriodValidation && !Number.isFinite(Date.parse(from))
                    ? 'opens-error'
                    : undefined}
                  required
                />{#if showPeriodValidation && !Number.isFinite(Date.parse(from))}<p
                    class="field-error"
                    id="opens-error"
                  >
                    {t('editor.invalidDates')}
                  </p>{/if}
              </div>
              <div>
                <label for="closes-at">{t('editor.to')}</label><input
                  id="closes-at"
                  type="datetime-local"
                  bind:value={to}
                  aria-invalid={(showPeriodValidation &&
                    (!Number.isFinite(Date.parse(to)) || Date.parse(to) <= Date.parse(from))) ||
                    undefined}
                  aria-describedby={showPeriodValidation &&
                  (!Number.isFinite(Date.parse(to)) || Date.parse(to) <= Date.parse(from))
                    ? 'closes-error'
                    : undefined}
                  required
                />{#if showPeriodValidation && (!Number.isFinite(Date.parse(to)) || Date.parse(to) <= Date.parse(from))}<p
                    class="field-error"
                    id="closes-error"
                  >
                    {t('editor.invalidDates')}
                  </p>{/if}
              </div>
            </div>
          {/if}
          {#if mode === 'survey'}
            <section class="participants" aria-labelledby="participants-title">
              <h2 id="participants-title" tabindex="-1">
                {t('editor.participants')}
              </h2>
              <p class="hint" role="status">{t('editor.unassigned')}</p>
            </section>
          {/if}
          <div class="questions">
            {#each questions as question, index (question.key)}
              <QuestionEditor
                {showValidation}
                bind:question={questions[index]}
                {index}
                onremove={() => (questions = questions.filter((item) => item.key !== question.key))}
              />
            {/each}
          </div>
          <button
            id="add-question"
            class="add-question ui-action ui-action--secondary"
            type="button"
            onclick={() => questions.push(draftQuestion())}
          >
            ＋ {t('editor.addQuestion')}
          </button>
        </div>
        {#if errorKey}<p class="error" role="alert">{t(errorKey)}</p>{/if}
        {#if mode === 'survey' && onsaveAsTemplate}
          {#if templateSaved}<p class="template-feedback" role="status">
              {t('editor.templateSavedInline')}
            </p>{/if}
          <div class="save-actions">
            <Button
              variant="secondary"
              type="button"
              color="var(--row)"
              textColor="var(--panel-text)"
              class="template-button"
              onclick={saveAsTemplate}
              disabled={busy || templateSaved}
            >
              {t(savingTemplate ? 'editor.saving' : 'editor.saveAsTemplate')}
            </Button>
            <Button
              variant="primary"
              type="submit"
              color="#355e76"
              class="save-button"
              disabled={busy}
            >
              {t(saving ? 'editor.saving' : 'editor.createUnassigned')}
            </Button>
          </div>
        {:else}
          <Button
            variant="primary"
            type="submit"
            color="#355e76"
            class="save-button"
            disabled={busy}
          >
            {t(
              saving
                ? 'editor.saving'
                : mode === 'survey'
                  ? 'editor.createUnassigned'
                  : 'editor.saveTemplate'
            )}
          </Button>
        {/if}
      </fieldset>
    </form>
  {/if}
</main>

<style>
  .editor-page {
    max-width: 800px;
    margin: 1.5rem auto;
    padding-bottom: 1.5rem;
  }
  .back-link {
    display: inline-block;
    margin-bottom: 1rem;
    font-size: 0.875rem;
    text-underline-offset: 3px;
  }
  .back-link:hover {
    text-decoration: underline;
  }
  fieldset {
    padding: 0;
    border: 0;
    min-width: 0;
  }
  .form-panel,
  .success {
    background: var(--surface);
    padding: 1.75rem;
    border-radius: 0.85rem;
  }
  h1 {
    font:
      1.9rem/1.3 Arial,
      Helvetica,
      sans-serif;
    font-weight: 600;
    margin-bottom: 1.5rem;
  }
  label {
    display: block;
    margin: 1.1rem 0 0.5rem;
    font-size: 0.875rem;
    font-weight: 600;
  }
  input,
  select {
    width: 100%;
    min-height: 2.8rem;
    padding: 0.65rem 0.8rem;
    border: 1px solid #97aab4;
    border-radius: 0.5rem;
    background: #fff;
    color: #294350;
  }
  .template-picker {
    display: flex;
    align-items: stretch;
    gap: 0.75rem;
  }
  .template-picker select {
    min-width: 0;
    flex: 1;
  }
  .template-picker :global(button) {
    flex-shrink: 0;
  }
  .save-actions {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 1rem;
  }
  .save-actions :global(.template-button) {
    border: 1px solid var(--row-border);
  }
  .template-feedback {
    margin-bottom: 1rem;
    font-size: 0.875rem;
    line-height: 1.6;
  }
  .dates {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 1rem;
  }
  .questions {
    display: flex;
    flex-direction: column;
    gap: 1.25rem;
    margin-top: 1.75rem;
  }
  .add-question {
    width: 100%;
    padding: 1rem;
    margin-top: 1.25rem;
    border: 1px dashed var(--row-border);
    border-radius: 0.65rem;
    font-size: 0.875rem;
  }
  .add-question:hover {
    background: var(--row);
  }
  .hint {
    font-size: 0.875rem;
    line-height: 1.7;
    margin-top: 0.65rem;
  }
  .participants {
    margin-top: 1.5rem;
    padding: 1.25rem;
    background: var(--panel);
    color: var(--panel-text);
    border-radius: 0.65rem;
  }
  .participants h2 {
    font-size: 0.9rem;
    font-weight: 600;
  }
  .error {
    min-height: 1.5rem;
    font-size: 0.875rem;
    line-height: 1.6;
    margin: 1rem 0;
  }
  form :global(.save-button) {
    width: 100%;
  }
  .primary-link {
    display: inline-block;
    margin-top: 1.5rem;
    padding: 0.8rem 1.2rem;
    background: #355e76;
    color: white;
    border-radius: 0.65rem;
    font-size: 0.875rem;
    font-weight: 600;
  }
  .success p {
    line-height: 1.7;
  }
  @media (max-width: 700px) {
    .editor-page {
      padding: 0 0.75rem 1.5rem;
      margin-top: 1.25rem;
    }
    .form-panel,
    .success {
      padding: 1.25rem 1rem;
    }
    .dates {
      grid-template-columns: 1fr;
      gap: 0;
    }
    .template-picker {
      flex-direction: column;
    }
    .save-actions {
      grid-template-columns: 1fr;
    }
    h1 {
      font-size: 1.6rem;
    }
  }
</style>
