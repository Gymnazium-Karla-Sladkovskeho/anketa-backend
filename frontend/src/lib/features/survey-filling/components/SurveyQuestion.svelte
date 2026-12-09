<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import type { FillingQuestion } from '../model/types';
  let { question, index }: { question: FillingQuestion; index: number } = $props();
  const ratings = [1, 2, 3, 4] as const;
</script>

<fieldset class="question-card">
  <legend>{question.name}</legend>
  <div class="question-content" class:text-content={question.type === 'OPEN'}>
    {#if question.type === 'OPEN'}
      <label class="sr-only" for={`answer-${index}`}>{question.name}</label>
      <textarea
        id={`answer-${index}`}
        name={`answer-${index}`}
        placeholder={t('filling.textPlaceholder')}
        rows="5"></textarea>
    {:else if question.type === 'CLOSE'}
      {#each question.choices as choice, choiceIndex}
        <label class="choice">
          <input type="radio" name={`answer-${index}`} value={choiceIndex} />
          <span>{choice.name}</span>
        </label>
      {/each}
    {:else}
      <div class="rating">
        {#each ratings as value}
          <label class="rating-option">
            <input
              class="sr-only"
              type="radio"
              name={`answer-${index}`}
              {value}
              aria-label={value === 1
                ? `1 — ${t('filling.disagree')}`
                : value === 4
                  ? `4 — ${t('filling.agree')}`
                  : String(value)}
            />
            <span>{value}</span>
          </label>
        {/each}
      </div>
      <div class="rating-endpoints" aria-hidden="true">
        <span>{t('filling.disagree')}</span><span>{t('filling.agree')}</span>
      </div>
    {/if}
  </div>
</fieldset>

<style>
  .question-card {
    min-width: 0;
    margin: 0;
    padding: 0;
    border: 1px solid #8297a2;
    border-radius: 0.45rem;
    background: white;
    color: #294350;
    overflow: hidden;
  }
  legend {
    float: left;
    width: 100%;
    padding: 0.45rem 0.7rem;
    border-bottom: 2px solid #8297a2;
    border-radius: 0.4rem;
    font-size: 0.85rem;
    font-weight: 600;
    line-height: 1.4;
  }
  .question-content {
    clear: both;
    min-height: 140px;
    padding: 0.8rem 1rem;
  }
  .text-content {
    padding: 0;
  }
  textarea {
    display: block;
    width: 100%;
    min-height: 145px;
    padding: 0.8rem;
    resize: vertical;
    font-size: 0.85rem;
    border-radius: 0 0 0.4rem 0.4rem;
  }
  textarea::placeholder {
    color: #7a858b;
  }
  .choice {
    display: flex;
    align-items: flex-start;
    gap: 0.55rem;
    font-size: 0.85rem;
    line-height: 1.5;
    padding: 0.3rem 0;
    cursor: pointer;
  }
  .choice input {
    flex-shrink: 0;
    width: 1rem;
    height: 1rem;
    margin-top: 0.15rem;
    accent-color: #294350;
  }
  .rating {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 0.45rem;
    margin-top: 1.25rem;
  }
  .rating-option {
    cursor: pointer;
  }
  .rating-option span {
    display: grid;
    place-items: center;
    min-height: 44px;
    border: 1px solid #8297a2;
    border-radius: 0.4rem;
    font-weight: 600;
  }
  .rating-option input:checked + span {
    background: #294350;
    color: white;
  }
  .rating-option input:focus-visible + span {
    outline: 2px solid #294350;
    outline-offset: 2px;
  }
  .rating-endpoints {
    display: flex;
    justify-content: space-between;
    gap: 0.5rem;
    margin-top: 0.5rem;
    font-size: 0.8rem;
  }
  @media (max-width: 700px) {
    legend {
      font-size: 0.75rem;
      padding: 0.4rem 0.5rem;
    }
    .question-content {
      min-height: 135px;
      padding: 0.6rem;
    }
    .text-content {
      padding: 0;
    }
    .choice,
    textarea {
      font-size: 0.8rem;
    }
    textarea {
      min-height: 145px;
      padding: 0.6rem;
    }
  }
</style>
