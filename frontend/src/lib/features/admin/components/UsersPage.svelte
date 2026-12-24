<script lang="ts">
  import PlusIcon from '@lucide/svelte/icons/plus';
  import UploadIcon from '@lucide/svelte/icons/upload';
  import { toast } from 'svelte-sonner';
  import { invalidateAll } from '$app/navigation';
  import { page } from '$app/state';
  import type { GeneratedCredentials, Student, Teacher } from '$lib/core/api/contracts';
  import { ConfirmDialog, LoadError, PageHeader, Pager, SearchField } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as NativeSelect from '$lib/core/ui/native-select';
  import * as Tabs from '$lib/core/ui/tabs';
  import { matchesSearch, setSearchParam } from '$lib/core/utils';
  import { usersApi } from '$lib/features/users';
  import { m } from '$lib/paraglide/messages';
  import { fullName, type User, type UserKind } from '../model/user';
  import CredentialsDialog from './CredentialsDialog.svelte';
  import UserDialog from './UserDialog.svelte';
  import UserTable from './UserTable.svelte';

  const PAGE_SIZE = 15;

  let {
    classes,
    students,
    teachers,
    failure = null
  }: {
    classes: string[];
    students: Student[];
    teachers: Teacher[];
    failure?: number | null;
  } = $props();

  const kind = $derived<UserKind>(
    page.url.searchParams.get('tab') === 'teacher' ? 'teacher' : 'student'
  );
  let search = $state('');
  let className = $state('');
  let requestedPage = $state(1);

  const found = $derived.by((): User[] => {
    const matches = (user: User) =>
      matchesSearch(`${user.name} ${user.lastname} ${user.username}`, search);
    return kind === 'student'
      ? students.filter((user) => matches(user) && (!className || user.class === className))
      : teachers.filter(matches);
  });
  const pageCount = $derived(Math.max(1, Math.ceil(found.length / PAGE_SIZE)));
  const currentPage = $derived(Math.min(requestedPage, pageCount));
  const visible = $derived(found.slice((currentPage - 1) * PAGE_SIZE, currentPage * PAGE_SIZE));

  let formOpen = $state(false);
  let selected = $state<User>();
  let resetOpen = $state(false);
  let deleteOpen = $state(false);
  let credentials = $state<GeneratedCredentials | null>(null);

  const selectedName = $derived(selected ? fullName(selected) : '');

  // A narrower list starts from its first page again.
  function setSearch(value: string) {
    search = value;
    requestedPage = 1;
  }

  function setClassName(value: string) {
    className = value;
    requestedPage = 1;
  }

  function setKind(value: string) {
    requestedPage = 1;
    void setSearchParam('tab', value);
  }

  function openForm(user?: User) {
    selected = user;
    formOpen = true;
  }

  async function resetPassword() {
    if (!selected) return;
    try {
      credentials = await usersApi.resetPassword(selected.id);
    } catch {
      toast.error(m.admin_action_failed());
    }
  }

  async function remove() {
    if (!selected) return;
    try {
      await usersApi.remove(kind, selected.id);
    } catch {
      toast.error(m.admin_action_failed());
      return;
    }
    toast.success(m.admin_deleted());
    await invalidateAll().catch(() => {});
  }
</script>

<PageHeader title={m.admin_users()}>
  {#snippet actions()}
    <Button variant="outline" href="/admin/users/import"><UploadIcon />{m.import_action()}</Button>
    <Button disabled={failure !== null} onclick={() => openForm()}>
      <PlusIcon />{kind === 'student' ? m.admin_new_student() : m.admin_new_teacher()}
    </Button>
  {/snippet}
</PageHeader>

{#if failure !== null}
  <LoadError status={failure} />
{:else}
  <Tabs.Root value={kind} onValueChange={setKind} class="gap-4">
    <div class="flex flex-wrap gap-3">
      <Tabs.List class="max-sm:w-full">
        <Tabs.Trigger value="student">{m.admin_students()}</Tabs.Trigger>
        <Tabs.Trigger value="teacher">{m.admin_teachers()}</Tabs.Trigger>
      </Tabs.List>
      <SearchField
        class="min-w-40 flex-1"
        label={m.admin_search()}
        bind:value={() => search, setSearch}
      />
      {#if kind === 'student'}
        <NativeSelect.Root aria-label={m.admin_class()} bind:value={() => className, setClassName}>
          <NativeSelect.Option value="">{m.admin_all_classes()}</NativeSelect.Option>
          {#each classes as value (value)}
            <NativeSelect.Option {value}>{value}</NativeSelect.Option>
          {/each}
        </NativeSelect.Root>
      {/if}
    </div>

    <Tabs.Content value={kind}>
      <UserTable
        {kind}
        users={visible}
        onedit={openForm}
        onreset={(user) => {
          selected = user;
          resetOpen = true;
        }}
        ondelete={(user) => {
          selected = user;
          deleteOpen = true;
        }}
      />
      <Pager page={currentPage} {pageCount} onchange={(value) => (requestedPage = value)} />
    </Tabs.Content>
  </Tabs.Root>
{/if}

<UserDialog
  bind:open={formOpen}
  {kind}
  user={selected}
  {classes}
  oncreated={(value) => (credentials = value)}
/>
<CredentialsDialog bind:credentials />
<ConfirmDialog
  bind:open={resetOpen}
  title={`${m.admin_reset()}: ${selectedName}`}
  description={m.admin_reset_confirm()}
  confirmLabel={m.admin_reset()}
  danger={false}
  onconfirm={resetPassword}
/>
<ConfirmDialog
  bind:open={deleteOpen}
  title={`${m.admin_delete()}: ${selectedName}`}
  description={kind === 'teacher'
    ? m.admin_delete_teacher_confirm()
    : m.admin_delete_student_confirm()}
  confirmLabel={m.admin_delete()}
  onconfirm={remove}
/>
