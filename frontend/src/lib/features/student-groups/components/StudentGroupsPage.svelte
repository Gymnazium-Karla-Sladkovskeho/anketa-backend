<script lang="ts">
  import PlusIcon from '@lucide/svelte/icons/plus';
  import Trash2Icon from '@lucide/svelte/icons/trash-2';
  import { toast } from 'svelte-sonner';
  import { invalidateAll } from '$app/navigation';
  import { statusOf } from '$lib/core/api';
  import type { StudentListSummary } from '$lib/core/api/contracts';
  import {
    ConfirmDialog,
    EmptyState,
    LoadError,
    ListRow,
    PageHeader,
    SearchField
  } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import { matchesSearch } from '$lib/core/utils';
  import { m } from '$lib/paraglide/messages';
  import { groupsApi } from '../api/groups.api';

  let { groups, failure = null }: { groups: StudentListSummary[]; failure?: number | null } =
    $props();

  let search = $state('');
  let deleteOpen = $state(false);
  let deleting = $state<StudentListSummary>();

  const visible = $derived(groups.filter((group) => matchesSearch(group.name, search)));

  async function remove() {
    if (!deleting) return;
    try {
      await groupsApi.remove(deleting.id);
    } catch (error) {
      // The backend answers 400 when a survey still uses the list.
      toast.error(statusOf(error) === 400 ? m.groups_in_use() : m.groups_delete_failed());
      return;
    }
    toast.success(m.groups_deleted());
    await invalidateAll().catch(() => {});
  }
</script>

<PageHeader title={m.groups_title()}>
  {#snippet actions()}
    {#if failure === null}
      <Button href="/student-groups/create"><PlusIcon />{m.groups_new()}</Button>
    {/if}
  {/snippet}
</PageHeader>

{#if failure !== null}
  <LoadError status={failure} />
{:else}
  <SearchField class="mb-4" label={m.groups_search_groups()} bind:value={search} />
  {#if visible.length === 0}
    <EmptyState text={search ? m.groups_no_search_results() : m.groups_empty()} />
  {:else}
    <ul class="grid gap-3">
      {#each visible as group (group.id)}
        <ListRow title={group.name}>
          {#snippet actions()}
            <Button
              variant="secondary"
              href={`/student-groups/${group.id}`}
              aria-label={`${m.admin_edit()}: ${group.name}`}
            >
              {m.admin_edit()}
            </Button>
            <Button
              variant="ghost"
              size="icon"
              aria-label={`${m.admin_delete()}: ${group.name}`}
              onclick={() => {
                deleting = group;
                deleteOpen = true;
              }}
            >
              <Trash2Icon />
            </Button>
          {/snippet}
        </ListRow>
      {/each}
    </ul>
  {/if}
{/if}

<ConfirmDialog
  bind:open={deleteOpen}
  title={deleting?.name ?? ''}
  description={m.groups_delete_confirm()}
  confirmLabel={m.admin_delete()}
  onconfirm={remove}
/>
