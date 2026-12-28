<script lang="ts">
  import type { Question } from '$lib/core/api/contracts';
  import * as Card from '$lib/core/ui/card';
  import { Label } from '$lib/core/ui/label';
  import * as RadioGroup from '$lib/core/ui/radio-group';
  import { Textarea } from '$lib/core/ui/textarea';
  import { m } from '$lib/paraglide/messages';

  let { question, index }: { question: Question; index: number } = $props();

  const id = $props.id();
  const ratings = ['1', '2', '3', '4'];

  /** Read by screen readers; the ends of the scale also say what they mean. */
  function ratingLabel(value: string) {
    if (value === '1') return `1 – ${m.filling_disagree()}`;
    if (value === '4') return `4 – ${m.filling_agree()}`;
    return value;
  }
</script>

<Card.Root size="sm">
  <Card.Header>
    <Card.Title id={`${id}-title`} class="text-base! wrap-anywhere">
      {index + 1}. {question.name}
    </Card.Title>
  </Card.Header>
  <Card.Content>
    {#if question.type === 'OPEN'}
      <Textarea
        class="min-h-28"
        aria-labelledby={`${id}-title`}
        placeholder={m.filling_text_placeholder()}
      />
    {:else if question.type === 'CLOSE'}
      <RadioGroup.Root aria-labelledby={`${id}-title`} class="gap-0">
        {#each question.choices as choice, choiceIndex (choiceIndex)}
          <Label class="min-h-9 cursor-pointer font-normal max-sm:min-h-11">
            <RadioGroup.Item value={String(choiceIndex)} />
            <span class="wrap-anywhere">{choice.name}</span>
          </Label>
        {/each}
      </RadioGroup.Root>
    {:else}
      <!-- NUMERIC: a four-point agreement scale. -->
      <RadioGroup.Root aria-labelledby={`${id}-title`} class="grid-cols-4 gap-2">
        {#each ratings as value (value)}
          <Label
            class="relative h-11 cursor-pointer justify-center rounded-md border border-input bg-field has-focus-visible:ring-3 has-focus-visible:ring-ring/50 has-data-checked:border-primary has-data-checked:bg-primary has-data-checked:text-primary-foreground"
          >
            <RadioGroup.Item {value} class="absolute opacity-0" aria-label={ratingLabel(value)} />
            {value}
          </Label>
        {/each}
      </RadioGroup.Root>
      <div class="flex justify-between text-sm text-muted-foreground" aria-hidden="true">
        <span>{m.filling_disagree()}</span>
        <span>{m.filling_agree()}</span>
      </div>
    {/if}
  </Card.Content>
</Card.Root>
