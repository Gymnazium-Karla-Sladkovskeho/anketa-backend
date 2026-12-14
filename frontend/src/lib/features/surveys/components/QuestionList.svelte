<script lang="ts">
  import type { Question } from '$lib/core/api/contracts';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';

  /** Read-only list of survey questions. */
  let { questions }: { questions: Question[] } = $props();

  const typeLabel: Record<Question['type'], MessageKey> = {
    OPEN: 'editor.open',
    CLOSE: 'editor.choice',
    NUMERIC: 'editor.numeric'
  };
</script>

<ol class="flex flex-col gap-3">
  {#each questions as question, index (index)}
    <li class="rounded-xl border border-line bg-panel p-4 text-sm text-panel-fg">
      <h3 class="font-semibold wrap-anywhere">{index + 1}. {question.name}</h3>
      <p class="mt-1 opacity-80">{t(typeLabel[question.type])}</p>
      {#if question.type === 'CLOSE'}
        <ul class="mt-2 list-disc pl-5 leading-relaxed">
          {#each question.choices as choice, choiceIndex (choiceIndex)}
            <li>{choice.name}</li>
          {/each}
        </ul>
      {/if}
    </li>
  {:else}
    <li class="text-sm">{t('detail.noQuestions')}</li>
  {/each}
</ol>
