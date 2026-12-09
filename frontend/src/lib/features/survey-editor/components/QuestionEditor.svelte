<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import type { DraftQuestion } from '../model/questions';

  let {
    question = $bindable(),
    index,
    showValidation = false,
    onremove
  }: {
    question: DraftQuestion;
    index: number;
    showValidation?: boolean;
    onremove: () => void;
  } = $props();
</script>

<section class="question-editor" aria-label={`${t('editor.question')} ${index + 1}`}>
  <div class="question-toolbar">
    <span>{t('editor.question')} {index + 1}</span>
    {#if question.locked}
      <span class="locked">{t('editor.fromGlobal')}</span>
    {:else}
      <button
        class="ui-action ui-action--danger"
        type="button"
        onclick={onremove}
        aria-label={`${t('editor.removeQuestion')} ${index + 1}`}
      >
        {t('editor.remove')}
      </button>
    {/if}
  </div>
  <label for={`title-${question.key}`}>{t('editor.questionText')}</label>
  <input
    id={`title-${question.key}`}
    bind:value={question.name}
    readonly={question.locked}
    aria-invalid={(showValidation && !question.name.trim()) || undefined}
    aria-describedby={showValidation && !question.name.trim()
      ? `error-title-${question.key}`
      : undefined}
    required
  />
  {#if showValidation && !question.name.trim()}<p
      class="field-error"
      id={`error-title-${question.key}`}
    >
      {t('ui.requiredField')}
    </p>{/if}
  <label for={`type-${question.key}`}>{t('editor.questionType')}</label>
  <select id={`type-${question.key}`} bind:value={question.type} disabled={question.locked}>
    <option value="OPEN">{t('editor.open')}</option>
    <option value="CLOSE">{t('editor.choice')}</option>
    <option value="NUMERIC">{t('editor.numeric')}</option>
  </select>
  {#if question.type === 'CLOSE'}
    <div class="choices">
      {#each question.choices as choice, choiceIndex (choice.key)}
        <div class="choice-row">
          <label class="sr-only" for={`choice-${choice.key}`}>
            {t('editor.option')}
            {choiceIndex + 1}
          </label>
          <input
            id={`choice-${choice.key}`}
            bind:value={choice.name}
            readonly={question.locked}
            placeholder={`${t('editor.option')} ${choiceIndex + 1}`}
            aria-invalid={(showValidation && !choice.name.trim()) || undefined}
            aria-describedby={showValidation && !choice.name.trim()
              ? `error-choice-${choice.key}`
              : undefined}
            required
          />
          {#if !question.locked}
            <button
              class="ui-action ui-action--danger"
              type="button"
              disabled={question.choices.length <= 1}
              aria-label={`${t('editor.removeOption')} ${choiceIndex + 1}`}
              onclick={() =>
                (question.choices = question.choices.filter((item) => item.key !== choice.key))}
            >
              ×
            </button>
          {/if}
        </div>
        {#if showValidation && !choice.name.trim()}<p
            class="field-error"
            id={`error-choice-${choice.key}`}
          >
            {t('ui.requiredField')}
          </p>{/if}
      {/each}
      {#if !question.locked}
        <button
          id={`add-choice-${question.key}`}
          class="add-choice ui-action ui-action--text"
          type="button"
          onclick={() => question.choices.push({ key: crypto.randomUUID(), name: '' })}
        >
          ＋ {t('editor.addOption')}
        </button>
      {/if}
    </div>
  {:else if question.type === 'NUMERIC'}
    <p class="hint">{t('editor.numericHint')}</p>
  {/if}
</section>

<style>
  .question-editor {
    padding: 1.25rem;
    background: var(--panel);
    color: var(--panel-text);
    border-radius: 0.8rem;
  }
  .question-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 0.75rem;
    margin-bottom: 1rem;
    font-size: 0.875rem;
    font-weight: 600;
  }
  .question-toolbar button {
    font-size: 0.875rem;
    text-decoration: underline;
    text-underline-offset: 3px;
  }
  .locked {
    font-size: 0.875rem;
    font-weight: 400;
  }
  label {
    display: block;
    font-size: 0.875rem;
    margin: 0.9rem 0 0.4rem;
  }
  input,
  select {
    width: 100%;
    min-height: 2.7rem;
    padding: 0.6rem 0.75rem;
    border: 1px solid #97aab4;
    border-radius: 0.5rem;
    color: #294350;
    background: #fff;
  }
  input:read-only {
    background: #eaf0ed;
  }
  select:disabled {
    color: #294350;
    opacity: 1;
    background: #eaf0ed;
  }
  .choices {
    margin-top: 1rem;
  }
  .choice-row {
    display: flex;
    gap: 0.6rem;
    align-items: center;
    margin-bottom: 0.6rem;
  }
  .choice-row button {
    width: 2.4rem;
    min-height: 2.4rem;
    flex-shrink: 0;
    border: 1px solid var(--row-border);
    border-radius: 0.5rem;
    font-size: 1.3rem;
  }
  button:disabled {
    opacity: 0.4;
    cursor: not-allowed;
  }
  .add-choice {
    font-size: 0.875rem;
    padding: 0.5rem 0;
    text-underline-offset: 3px;
  }
  .add-choice:hover {
    text-decoration: underline;
  }
  .hint {
    margin-top: 0.75rem;
    font-size: 0.875rem;
    line-height: 1.6;
  }
  @media (max-width: 700px) {
    .question-editor {
      padding: 1rem;
    }
  }
</style>
