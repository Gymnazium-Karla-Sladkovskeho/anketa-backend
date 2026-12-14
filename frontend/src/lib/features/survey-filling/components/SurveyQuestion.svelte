<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import type { Question } from '$lib/core/api/contracts';

  let { question, index }: { question: Question; index: number } = $props();

  const ratings = [1, 2, 3, 4] as const;
  const ratingLabel = (value: number) =>
    value === 1
      ? `1 — ${t('filling.disagree')}`
      : value === 4
        ? `4 — ${t('filling.agree')}`
        : String(value);
</script>

<fieldset class="min-w-0 overflow-hidden rounded-md border border-control bg-white text-ink">
  <legend
    class="float-left w-full rounded-md border-b-2 border-control px-2 py-1.5 text-xs leading-snug font-semibold sm:px-3 sm:text-[0.85rem]"
  >
    {question.name}
  </legend>

  <div class={['clear-both min-h-34', question.type !== 'OPEN' && 'p-2.5 sm:px-4 sm:py-3']}>
    {#if question.type === 'OPEN'}
      <label class="sr-only" for={`answer-${index}`}>{question.name}</label>
      <textarea
        id={`answer-${index}`}
        class="block min-h-36 w-full resize-y rounded-b-md p-2.5 text-[0.8rem] placeholder:text-ink-soft sm:p-3 sm:text-[0.85rem]"
        name={`answer-${index}`}
        rows="5"
        placeholder={t('filling.textPlaceholder')}></textarea>
    {:else if question.type === 'CLOSE'}
      {#each question.choices as choice, choiceIndex (choiceIndex)}
        <label
          class="flex cursor-pointer items-start gap-2 py-1 text-[0.8rem] leading-normal sm:text-[0.85rem]"
        >
          <input
            class="mt-0.5 size-4 shrink-0 accent-ink"
            type="radio"
            name={`answer-${index}`}
            value={choiceIndex}
          />
          <span>{choice.name}</span>
        </label>
      {/each}
    {:else}
      <!-- NUMERIC: a four-point agreement scale. -->
      <div class="mt-5 grid grid-cols-4 gap-2">
        {#each ratings as value (value)}
          <label class="cursor-pointer">
            <input
              class="peer sr-only"
              type="radio"
              name={`answer-${index}`}
              {value}
              aria-label={ratingLabel(value)}
            />
            <span
              class="grid min-h-11 place-items-center rounded-md border border-control font-semibold peer-checked:bg-ink peer-checked:text-white peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-ink"
            >
              {value}
            </span>
          </label>
        {/each}
      </div>
      <div class="mt-2 flex justify-between gap-2 text-[0.8rem]" aria-hidden="true">
        <span>{t('filling.disagree')}</span>
        <span>{t('filling.agree')}</span>
      </div>
    {/if}
  </div>
</fieldset>
