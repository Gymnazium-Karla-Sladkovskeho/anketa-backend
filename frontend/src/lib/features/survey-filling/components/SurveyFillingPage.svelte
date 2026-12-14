<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import { Notice } from '$lib/core/ui';
  import type { FillingSurvey } from '../model/types';
  import SurveyQuestion from './SurveyQuestion.svelte';

  let { survey, failed = false }: { survey: FillingSurvey | null; failed?: boolean } = $props();
</script>

<svelte:head><title>{survey?.name ?? t('surveys.heading')} · Anketa GYKAS</title></svelte:head>

<main class="mx-auto mt-4 w-full max-w-190 pb-4 sm:mt-7">
  <a class="mb-2 ml-1 inline-flex min-h-11 items-center text-sm hover:underline" href="/fill">
    ← {t('filling.back')}
  </a>

  {#if failed || !survey}
    <Notice tone="error">{t('filling.loadFailed')}</Notice>
  {:else}
    <div class="rounded-2xl bg-surface px-2 py-4 sm:p-8">
      <h1 class="mb-6 text-[1.3rem] leading-snug wrap-anywhere uppercase sm:mb-7 sm:text-[1.65rem]">
        {survey.name}
      </h1>
      <div class="flex flex-col gap-5 sm:gap-7">
        {#each survey.questions as question, index (index)}
          <SurveyQuestion {question} {index} />
        {/each}
      </div>
    </div>

    <!-- Submitting answers waits for a backend endpoint; until then the form is a preview. -->
    <p class="mx-1 my-4 text-xs leading-normal">{t('filling.preview')}</p>
    <button
      class="mx-4 min-h-11 w-[calc(100%-2rem)] rounded-[1.2rem] bg-submit text-sm font-semibold tracking-wide text-white disabled:cursor-not-allowed disabled:opacity-50 sm:mx-0 sm:min-h-13 sm:w-full"
      disabled
    >
      {t('filling.submit')}
    </button>
  {/if}
</main>
