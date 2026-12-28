<script lang="ts">
  import PlusIcon from '@lucide/svelte/icons/plus';
  import { page } from '$app/state';
  import type { PollSummary } from '$lib/core/api/contracts';
  import { EmptyState, LoadError, ListRow, PageHeader, SearchField } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as Tabs from '$lib/core/ui/tabs';
  import { createClock, formatDay, matchesSearch, setSearchParam } from '$lib/core/utils';
  import { m } from '$lib/paraglide/messages';
  import { pollPhase, type PollPhase } from '../model/phase';

  let { polls, failure = null }: { polls: PollSummary[]; failure?: number | null } = $props();

  let search = $state('');
  const clock = createClock();

  const phases: { value: PollPhase; label: () => string; empty: () => string }[] = [
    { value: 'active', label: m.surveys_tab_active, empty: m.surveys_active_empty },
    { value: 'scheduled', label: m.surveys_tab_scheduled, empty: m.surveys_scheduled_empty },
    { value: 'closed', label: m.surveys_tab_closed, empty: m.surveys_completed_empty }
  ];
  const selected = $derived(
    phases.find((phase) => phase.value === page.url.searchParams.get('tab'))?.value ?? 'active'
  );
  const found = $derived(polls.filter((poll) => matchesSearch(poll.name, search)));

  const inPhase = (phase: PollPhase) =>
    found.filter((poll) => pollPhase(poll, clock.now) === phase);

  function period(poll: PollSummary, phase: PollPhase): string {
    if (phase === 'scheduled') return m.surveys_from({ date: formatDay(poll.from, clock.now) });
    const date = formatDay(poll.to, clock.now);
    return phase === 'closed' ? m.surveys_ended({ date }) : m.surveys_until({ date });
  }
</script>

<PageHeader title={m.surveys_heading()}>
  {#snippet actions()}
    {#if failure === null}
      <Button href="/surveys/create"><PlusIcon />{m.teacher_add()}</Button>
    {/if}
  {/snippet}
</PageHeader>

{#if failure !== null}
  <LoadError status={failure} />
{:else}
  <Tabs.Root value={selected} onValueChange={(value) => setSearchParam('tab', value)} class="gap-4">
    <div class="flex flex-wrap gap-3">
      <Tabs.List class="max-sm:w-full">
        {#each phases as phase (phase.value)}
          <Tabs.Trigger value={phase.value}>
            {phase.label()}
            <span class="tabular-nums opacity-80">{inPhase(phase.value).length}</span>
          </Tabs.Trigger>
        {/each}
      </Tabs.List>
      <SearchField class="min-w-48 flex-1" label={m.ui_search_surveys()} bind:value={search} />
    </div>

    {#each phases as phase (phase.value)}
      {@const items = inPhase(phase.value)}
      <Tabs.Content value={phase.value}>
        {#if items.length === 0}
          <EmptyState text={search ? m.admin_empty() : phase.empty()} />
        {:else}
          <ul class="grid gap-3">
            {#each items as poll (poll.id)}
              <ListRow
                title={poll.name}
                href={`/surveys/${poll.id}`}
                description={period(poll, phase.value)}
              >
                {#snippet actions()}
                  {#if phase.value === 'closed'}
                    <Button
                      href={`/surveys/${poll.id}/results`}
                      aria-label={`${m.teacher_results()}: ${poll.name}`}
                    >
                      {m.teacher_results()}
                    </Button>
                  {:else}
                    <Button
                      variant="secondary"
                      href={`/surveys/${poll.id}`}
                      aria-label={`${m.teacher_detail()}: ${poll.name}`}
                    >
                      {m.teacher_detail()}
                    </Button>
                  {/if}
                {/snippet}
              </ListRow>
            {/each}
          </ul>
        {/if}
      </Tabs.Content>
    {/each}
  </Tabs.Root>
{/if}
