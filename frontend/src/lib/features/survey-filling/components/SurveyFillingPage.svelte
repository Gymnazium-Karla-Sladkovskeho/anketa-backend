<script lang="ts">
  import { FormError, PageHeader } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import { m } from '$lib/paraglide/messages';
  import type { FillingSurvey } from '../model/types';
  import SurveyQuestion from './SurveyQuestion.svelte';

  let { survey, failed = false }: { survey: FillingSurvey | null; failed?: boolean } = $props();
</script>

<PageHeader
  title={survey?.name ?? m.surveys_student_heading()}
  back={{ href: '/fill', label: m.filling_back() }}
/>

{#if failed || !survey}
  <FormError text={m.filling_load_failed()} />
{:else}
  <div class="grid gap-3">
    {#each survey.questions as question, index (index)}
      <SurveyQuestion {question} {index} />
    {/each}
  </div>

  <!-- Submitting answers waits for a backend endpoint; until then the form is a preview. -->
  <p class="mt-6 mb-3 text-sm text-muted-foreground">{m.filling_preview()}</p>
  <Button class="max-sm:w-full" disabled>{m.filling_submit()}</Button>
{/if}
