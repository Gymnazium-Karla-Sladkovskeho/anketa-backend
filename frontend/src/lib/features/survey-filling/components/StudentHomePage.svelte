<script lang="ts">
  import ArrowRightIcon from '@lucide/svelte/icons/arrow-right';
  import type { PollSummary } from '$lib/core/api/contracts';
  import { EmptyState, LoadError, ListRow, PageHeader } from '$lib/core/ui';
  import { Badge } from '$lib/core/ui/badge';
  import { Button } from '$lib/core/ui/button';
  import { createClock, daysUntil, formatDay, formatTime } from '$lib/core/utils';
  import { pollPhase } from '$lib/features/surveys';
  import { m } from '$lib/paraglide/messages';

  let { polls, failure = null }: { polls: PollSummary[]; failure?: number | null } = $props();

  /** Surveys closing within this many days are marked as urgent. */
  const URGENT_DAYS = 3;

  const clock = createClock();
  const open = $derived(
    polls
      .filter((poll) => pollPhase(poll, clock.now) === 'active')
      .sort((a, b) => Date.parse(a.to) - Date.parse(b.to))
  );
</script>

<PageHeader
  title={m.surveys_student_heading()}
  hint={failure === null ? m.surveys_waiting({ count: open.length }) : undefined}
/>

{#if failure !== null}
  <LoadError status={failure} />
{:else if open.length === 0}
  <EmptyState text={m.surveys_none_to_fill()} />
{:else}
  <ul class="grid gap-3">
    {#each open as poll (poll.id)}
      {@const days = daysUntil(poll.to, clock.now)}
      {@const urgent = days <= URGENT_DAYS}
      <ListRow
        title={poll.name}
        description={m.surveys_until({ date: formatDay(poll.to, clock.now) })}
      >
        {#snippet badge()}
          {#if urgent}
            <Badge variant="warning">
              {days === 0
                ? m.surveys_ends_today({ time: formatTime(poll.to) })
                : m.surveys_days_left({ count: days })}
            </Badge>
          {/if}
        {/snippet}
        {#snippet actions()}
          <Button
            href={`/fill/${poll.id}`}
            variant={urgent ? 'default' : 'secondary'}
            class="max-sm:w-11 max-sm:p-0"
            aria-label={`${m.surveys_fill()}: ${poll.name}`}
          >
            <span class="max-sm:hidden">{m.surveys_fill()}</span>
            <ArrowRightIcon />
          </Button>
        {/snippet}
      </ListRow>
    {/each}
  </ul>
{/if}
