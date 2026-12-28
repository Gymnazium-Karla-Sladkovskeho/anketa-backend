<script lang="ts">
  import type { Snippet } from 'svelte';
  import PlusIcon from '@lucide/svelte/icons/plus';
  import { Button } from '$lib/core/ui/button';
  import * as Card from '$lib/core/ui/card';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import { m } from '$lib/paraglide/messages';
  import type { DocumentDraft } from '../model/draft.svelte';
  import { draftQuestion, MAX_QUESTIONS } from '../model/questions';
  import QuestionEditor from './QuestionEditor.svelte';

  /** Name and questions. `before` and `after` add fields around the name. */
  let {
    draft,
    nameLabel,
    before,
    after
  }: { draft: DocumentDraft; nameLabel: string; before?: Snippet; after?: Snippet } = $props();
</script>

<Card.Root>
  <Card.Content>
    <Field.Group class="gap-5">
      {@render before?.()}
      <Field.Field data-invalid={draft.nameMissing}>
        <Field.Label for="document-name">{nameLabel}</Field.Label>
        <Input
          id="document-name"
          required
          maxlength={200}
          bind:value={draft.name}
          aria-invalid={draft.nameMissing}
          aria-describedby={draft.nameMissing ? 'document-name-error' : undefined}
        />
        {#if draft.nameMissing}<Field.Error id="document-name-error">
            {m.ui_required_field()}
          </Field.Error>{/if}
      </Field.Field>
      {@render after?.()}
    </Field.Group>
  </Card.Content>
</Card.Root>

{#each draft.questions as question, index (question.key)}
  <QuestionEditor
    bind:question={draft.questions[index]}
    {index}
    showErrors={draft.showErrors}
    onremove={() => draft.questions.splice(index, 1)}
  />
{/each}

<Button
  variant="outline"
  class="h-12! border-dashed bg-card"
  disabled={draft.questions.length >= MAX_QUESTIONS}
  onclick={() => draft.questions.push(draftQuestion())}
>
  <PlusIcon />
  {m.editor_add_question()}
</Button>
{#if draft.questions.length >= MAX_QUESTIONS}
  <p class="text-sm text-muted-foreground" role="status">
    {m.editor_questions_limit({ count: MAX_QUESTIONS })}
  </p>
{/if}
