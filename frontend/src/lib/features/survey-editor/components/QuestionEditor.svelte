<script lang="ts">
  import PlusIcon from '@lucide/svelte/icons/plus';
  import Trash2Icon from '@lucide/svelte/icons/trash-2';
  import XIcon from '@lucide/svelte/icons/x';
  import { Button } from '$lib/core/ui/button';
  import * as Card from '$lib/core/ui/card';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import * as NativeSelect from '$lib/core/ui/native-select';
  import { m } from '$lib/paraglide/messages';
  import { MAX_CHOICES, newKey, type DraftQuestion } from '../model/questions';

  // `question` is a reactive object owned by DocumentDraft; fields write straight into it.
  let {
    question = $bindable(),
    index,
    showErrors,
    onremove
  }: {
    question: DraftQuestion;
    index: number;
    showErrors: boolean;
    onremove: () => void;
  } = $props();

  const number = $derived(index + 1);
  const titleMissing = $derived(showErrors && !question.name.trim());
</script>

<Card.Root role="group" aria-label={`${m.editor_question()} ${number}`}>
  <Card.Header>
    <Card.Title class="flex min-h-9 items-center justify-between gap-3">
      {m.editor_question()}
      {number}
      {#if question.locked}
        <span class="text-sm font-normal text-muted-foreground">{m.editor_from_global()}</span>
      {:else}
        <Button
          variant="ghost"
          size="icon"
          aria-label={`${m.editor_remove_question()} ${number}`}
          title={m.editor_remove_question()}
          onclick={onremove}
        >
          <Trash2Icon />
        </Button>
      {/if}
    </Card.Title>
  </Card.Header>
  <Card.Content class="gap-4">
    <div class="grid items-start gap-4 sm:grid-cols-[2fr_1fr]">
      <Field.Field data-invalid={titleMissing}>
        <Field.Label for={`title-${question.key}`}>{m.editor_question_text()}</Field.Label>
        <Input
          id={`title-${question.key}`}
          required
          maxlength={1000}
          readonly={question.locked}
          bind:value={question.name}
          aria-invalid={titleMissing}
          aria-describedby={titleMissing ? `title-${question.key}-error` : undefined}
        />
        {#if titleMissing}<Field.Error id={`title-${question.key}-error`}>
            {m.ui_required_field()}
          </Field.Error>{/if}
      </Field.Field>
      <Field.Field>
        <Field.Label for={`type-${question.key}`}>{m.editor_question_type()}</Field.Label>
        <NativeSelect.Root
          id={`type-${question.key}`}
          disabled={question.locked}
          bind:value={question.type}
        >
          <NativeSelect.Option value="OPEN">{m.editor_open()}</NativeSelect.Option>
          <NativeSelect.Option value="CLOSE">{m.editor_choice()}</NativeSelect.Option>
          <NativeSelect.Option value="NUMERIC">{m.editor_numeric()}</NativeSelect.Option>
        </NativeSelect.Root>
      </Field.Field>
    </div>

    {#if question.type === 'CLOSE'}
      <div class="grid gap-2">
        {#each question.choices as choice, choiceIndex (choice.key)}
          {@const missing = showErrors && !choice.name.trim()}
          {@const label = `${m.editor_option()} ${choiceIndex + 1}`}
          <Field.Field data-invalid={missing} class="gap-1.5">
            <div class="flex gap-2">
              <Input
                required
                maxlength={200}
                readonly={question.locked}
                placeholder={label}
                aria-label={label}
                bind:value={choice.name}
                aria-invalid={missing}
                aria-describedby={missing ? `choice-${choice.key}-error` : undefined}
              />
              {#if !question.locked}
                <Button
                  variant="ghost"
                  size="icon"
                  disabled={question.choices.length <= 1}
                  aria-label={`${m.editor_remove_option()} ${choiceIndex + 1}`}
                  onclick={() => question.choices.splice(choiceIndex, 1)}
                >
                  <XIcon />
                </Button>
              {/if}
            </div>
            {#if missing}<Field.Error id={`choice-${choice.key}-error`}>
                {m.ui_required_field()}
              </Field.Error>{/if}
          </Field.Field>
        {/each}
        {#if !question.locked}
          <Button
            variant="ghost"
            class="justify-self-start"
            disabled={question.choices.length >= MAX_CHOICES}
            onclick={() => question.choices.push({ key: newKey(), name: '' })}
          >
            <PlusIcon />
            {m.editor_add_option()}
          </Button>
          {#if question.choices.length >= MAX_CHOICES}
            <p class="text-sm text-muted-foreground" role="status">
              {m.editor_options_limit({ count: MAX_CHOICES })}
            </p>
          {/if}
        {/if}
      </div>
    {:else if question.type === 'NUMERIC'}
      <p class="text-sm text-muted-foreground">{m.editor_numeric_hint()}</p>
    {/if}
  </Card.Content>
</Card.Root>
