<script lang="ts">
  import type { Question } from '$lib/core/api/contracts';
  import { m } from '$lib/paraglide/messages';

  /** Read-only list of survey questions. */
  let { questions }: { questions: Question[] } = $props();

  const typeLabel: Record<Question['type'], () => string> = {
    OPEN: m.editor_open,
    CLOSE: m.editor_choice,
    NUMERIC: m.editor_numeric
  };
</script>

<ol class="divide-y">
  {#each questions as question, index (index)}
    <li class="py-3 text-sm first:pt-0 last:pb-0">
      <h3 class="font-medium wrap-anywhere">{index + 1}. {question.name}</h3>
      <p class="mt-0.5 text-muted-foreground">{typeLabel[question.type]()}</p>
      {#if question.type === 'CLOSE'}
        <ul class="mt-1.5 list-disc pl-5 leading-relaxed">
          {#each question.choices as choice, choiceIndex (choiceIndex)}
            <li class="wrap-anywhere">{choice.name}</li>
          {/each}
        </ul>
      {/if}
    </li>
  {:else}
    <li class="text-sm text-muted-foreground">{m.detail_no_questions()}</li>
  {/each}
</ol>
