<script lang="ts">
  import { toast } from 'svelte-sonner';
  import { goto } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import type { Poll } from '$lib/core/api/contracts';
  import { ConfirmDialog, PageHeader } from '$lib/core/ui';
  import { Badge } from '$lib/core/ui/badge';
  import { Button } from '$lib/core/ui/button';
  import * as Card from '$lib/core/ui/card';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import { createClock, formatDateTime } from '$lib/core/utils';
  import { m } from '$lib/paraglide/messages';
  import { surveysApi } from '../api/surveys.api';
  import { closingDate, localDateTime } from '../model/dates';
  import { pollPhase, type PollPhase } from '../model/phase';
  import QuestionList from './QuestionList.svelte';

  let { poll }: { poll: Poll } = $props();

  const clock = createClock();
  // Overridden after a save, so the new date shows without reloading the page.
  let closesAt = $derived(poll.to);
  const phase = $derived(pollPhase({ from: poll.from, to: closesAt }, clock.now));
  const phaseLabel: Record<PollPhase, () => string> = {
    active: m.surveys_tab_active,
    scheduled: m.surveys_tab_scheduled,
    closed: m.surveys_tab_closed
  };

  let closing = $derived(localDateTime(closesAt));
  let invalidDate = $state(false);
  let saving = $state(false);
  // Compared as times: the browser drops zero seconds ("10:00"), localDateTime() keeps them.
  const dirty = $derived(Date.parse(closing) !== Date.parse(localDateTime(closesAt)));

  let deleteOpen = $state(false);
  // Set when the new date would reopen or close the survey right now.
  let phaseChange = $state<{ to: string; reopens: boolean } | null>(null);
  let phaseChangeOpen = $state(false);

  function reportFailure(error: unknown, message: () => string) {
    const expired = error instanceof ApiError && error.status === 401;
    toast.error(expired ? m.editor_expired() : message());
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (saving || !dirty) return;
    const to = closingDate(closing, poll.from);
    invalidDate = !to;
    if (!to) return;

    const wasClosed = pollPhase({ from: poll.from, to: closesAt }, Date.now()) === 'closed';
    const willBeClosed = Date.parse(to) <= Date.now();
    if (wasClosed === willBeClosed) return updateClosingDate(to);
    phaseChange = { to, reopens: wasClosed };
    phaseChangeOpen = true;
  }

  async function updateClosingDate(to: string) {
    saving = true;
    try {
      await surveysApi.changeClosingDate(poll.id, to);
      closesAt = to;
      toast.success(m.detail_saved());
    } catch (error) {
      reportFailure(error, m.detail_save_failed);
    } finally {
      saving = false;
    }
  }

  async function remove() {
    try {
      await surveysApi.remove(poll.id);
    } catch (error) {
      reportFailure(error, m.detail_delete_failed);
      return;
    }
    toast.success(m.pdf_deleted());
    await goto('/surveys').catch(() => {});
  }
</script>

<PageHeader title={poll.name} back={{ href: '/surveys', label: m.filling_back() }}>
  {#snippet actions()}
    {#if phase === 'closed'}
      <Button href={`/surveys/${poll.id}/results`}>{m.detail_results_pdf()}</Button>
    {/if}
    <Button variant="outline" class="text-destructive" onclick={() => (deleteOpen = true)}>
      {m.detail_delete()}
    </Button>
  {/snippet}
</PageHeader>

<div class="grid items-start gap-4 lg:grid-cols-[1.5fr_1fr]">
  <Card.Root>
    <Card.Header>
      <Card.Title>{m.admin_questions()}</Card.Title>
      <Card.Description>{m.detail_immutable()}</Card.Description>
    </Card.Header>
    <Card.Content><QuestionList questions={poll.questions ?? []} /></Card.Content>
  </Card.Root>

  <Card.Root class="max-lg:-order-1">
    <Card.Header>
      <Card.Title class="flex items-center justify-between gap-2">
        {m.detail_schedule()}
        <Badge variant="secondary">{phaseLabel[phase]()}</Badge>
      </Card.Title>
    </Card.Header>
    <Card.Content class="gap-5">
      <dl class="grid gap-3 text-sm">
        <div>
          <dt class="text-muted-foreground">{m.admin_author()}</dt>
          <dd class="wrap-anywhere">{poll.teacher.name} {poll.teacher.lastname}</dd>
        </div>
        <div>
          <dt class="text-muted-foreground">{m.editor_from()}</dt>
          <dd>{formatDateTime(poll.from)}</dd>
        </div>
        <div>
          <dt class="text-muted-foreground">{m.editor_to()}</dt>
          <dd>{formatDateTime(closesAt)}</dd>
        </div>
      </dl>
      <form class="grid gap-3" onsubmit={submit} novalidate>
        <Field.Field data-invalid={invalidDate}>
          <Field.Label for="closing-date">{m.detail_new_date()}</Field.Label>
          <Input
            id="closing-date"
            type="datetime-local"
            step="1"
            required
            bind:value={closing}
            aria-invalid={invalidDate}
            aria-describedby={invalidDate ? 'closing-hint closing-error' : 'closing-hint'}
          />
          <Field.Description id="closing-hint">{m.detail_date_hint()}</Field.Description>
          {#if invalidDate}<Field.Error id="closing-error">
              {m.detail_invalid_date()}
            </Field.Error>{/if}
        </Field.Field>
        <Button type="submit" disabled={!dirty || saving}>
          {saving ? m.editor_saving() : m.detail_save_date()}
        </Button>
      </form>
    </Card.Content>
  </Card.Root>
</div>

<ConfirmDialog
  bind:open={deleteOpen}
  title={m.detail_delete()}
  description={m.detail_delete_confirm()}
  confirmLabel={m.admin_delete()}
  onconfirm={remove}
/>
<ConfirmDialog
  bind:open={phaseChangeOpen}
  title={m.detail_save_date()}
  description={phaseChange?.reopens ? m.detail_reopen_confirm() : m.detail_close_confirm()}
  confirmLabel={m.admin_confirm()}
  danger={false}
  onconfirm={async () => {
    if (phaseChange) await updateClosingDate(phaseChange.to);
  }}
/>
