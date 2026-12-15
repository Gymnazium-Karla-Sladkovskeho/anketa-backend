<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import { Button, FieldError } from '$lib/core/ui';
  import { newKey } from '../model/questions';
  import type { DraftQuestion } from '../model/questions';

  let {
    question = $bindable(),
    index,
    showValidation = false,
    registerField,
    onremove
  }: {
    question: DraftQuestion;
    index: number;
    showValidation?: boolean;
    registerField: (node: HTMLElement, key: string) => void | { destroy(): void };
    onremove: () => void;
  } = $props();

  const titleMissing = $derived(showValidation && !question.name.trim());

  function removeChoice(key: string) {
    question.choices = question.choices.filter((choice) => choice.key !== key);
  }
</script>

<section
  class="rounded-2xl bg-panel p-4 text-panel-fg sm:p-5"
  aria-label={`${t('editor.question')} ${index + 1}`}
>
  <div class="mb-4 flex items-center justify-between gap-3 text-sm font-semibold">
    <span>{t('editor.question')} {index + 1}</span>
    {#if question.locked}
      <span class="font-normal">{t('editor.fromGlobal')}</span>
    {:else}
      <Button
        variant="danger"
        aria-label={`${t('editor.removeQuestion')} ${index + 1}`}
        onclick={onremove}
      >
        {t('editor.remove')}
      </Button>
    {/if}
  </div>

  <label class="mt-3.5 mb-1.5 block text-sm" for={`title-${question.key}`}>
    {t('editor.questionText')}
  </label>
  <input
    id={`title-${question.key}`}
    class="field"
    required
    readonly={question.locked}
    use:registerField={`title-${question.key}`}
    bind:value={question.name}
    aria-invalid={titleMissing || undefined}
    aria-describedby={titleMissing ? `error-title-${question.key}` : undefined}
  />
  {#if titleMissing}
    <FieldError id={`error-title-${question.key}`}>{t('ui.requiredField')}</FieldError>
  {/if}

  <label class="mt-3.5 mb-1.5 block text-sm" for={`type-${question.key}`}>
    {t('editor.questionType')}
  </label>
  <select
    id={`type-${question.key}`}
    class="field"
    disabled={question.locked}
    bind:value={question.type}
  >
    <option value="OPEN">{t('editor.open')}</option>
    <option value="CLOSE">{t('editor.choice')}</option>
    <option value="NUMERIC">{t('editor.numeric')}</option>
  </select>

  {#if question.type === 'CLOSE'}
    <div class="mt-4">
      {#each question.choices as choice, choiceIndex (choice.key)}
        {@const choiceMissing = showValidation && !choice.name.trim()}
        <div class="mb-2.5 flex items-center gap-2.5">
          <label class="sr-only" for={`choice-${choice.key}`}>
            {t('editor.option')}
            {choiceIndex + 1}
          </label>
          <input
            id={`choice-${choice.key}`}
            class="field"
            required
            readonly={question.locked}
            use:registerField={`choice-${choice.key}`}
            placeholder={`${t('editor.option')} ${choiceIndex + 1}`}
            bind:value={choice.name}
            aria-invalid={choiceMissing || undefined}
            aria-describedby={choiceMissing ? `error-choice-${choice.key}` : undefined}
          />
          {#if !question.locked}
            <Button
              variant="danger"
              disabled={question.choices.length <= 1}
              aria-label={`${t('editor.removeOption')} ${choiceIndex + 1}`}
              onclick={() => removeChoice(choice.key)}
            >
              ×
            </Button>
          {/if}
        </div>
        {#if choiceMissing}
          <FieldError id={`error-choice-${choice.key}`}>{t('ui.requiredField')}</FieldError>
        {/if}
      {/each}
      {#if !question.locked}
        <span use:registerField={`add-choice-${question.key}`} class="inline-flex">
          <Button
            id={`add-choice-${question.key}`}
            variant="text"
            onclick={() => question.choices.push({ key: newKey(), name: '' })}
          >
            ＋ {t('editor.addOption')}
          </Button>
        </span>
      {/if}
    </div>
  {:else if question.type === 'NUMERIC'}
    <p class="mt-3 text-sm leading-relaxed">{t('editor.numericHint')}</p>
  {/if}
</section>
