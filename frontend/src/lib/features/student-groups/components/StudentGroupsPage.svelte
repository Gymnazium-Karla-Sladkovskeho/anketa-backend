<script lang="ts">
  import { untrack } from 'svelte';
  import { beforeNavigate, invalidateAll } from '$app/navigation';
  import { ApiError, statusOf } from '$lib/core/api';
  import type { SchoolClass, Student, StudentListSummary } from '$lib/core/api/contracts';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { Button, ConfirmBox, FieldError, LoadError, Notice, PageHeader } from '$lib/core/ui';
  import { matchesSearch } from '$lib/core/utils';
  import { groupsApi } from '../api/groups.api';
  import { filterStudents, mergeStudents } from '../model/students';

  let {
    groups,
    students,
    classes,
    groupLoadFailure = null,
    directoryFailed = false
  }: {
    groups: StudentListSummary[];
    students: Student[];
    classes: SchoolClass[];
    groupLoadFailure?: number | null;
    directoryFailed?: boolean;
  } = $props();

  // Saved lists (left column).
  let items = $state(untrack(() => groups));
  let listFailure = $state(untrack(() => groupLoadFailure));
  let groupQuery = $state('');
  let confirmingDelete = $state<number | null>(null);

  // Editor (right column). editingId is null while creating a new list.
  let mode = $state<'none' | 'create' | 'edit'>('none');
  let editingId = $state<number | null>(null);
  let name = $state('');
  let selectedIds = $state<number[]>([]);
  let currentMembers = $state<Student[]>([]);
  let savedSignature = $state('');
  let studentQuery = $state('');
  let className = $state('');
  let nameInput = $state<HTMLInputElement>();

  let busy = $state(false);
  let errorKey = $state<MessageKey | null>(null);
  let messageKey = $state<MessageKey | null>(null);

  const roster = $derived(mergeStudents(students, currentMembers));
  const visibleStudents = $derived(filterStudents(roster, studentQuery, className));
  const members = $derived(roster.filter((student) => selectedIds.includes(student.id)));
  const filteredGroups = $derived(
    items.filter((group) => matchesSearch(group.name ?? '', groupQuery))
  );
  const nameMissing = $derived(errorKey === 'groups.nameRequired' && !name.trim());

  const signature = (listName: string, ids: number[]) =>
    JSON.stringify({ name: listName.trim(), students: [...ids].sort((a, b) => a - b) });
  const dirty = $derived(mode !== 'none' && signature(name, selectedIds) !== savedSignature);

  // Leaving with unsaved changes (menu link, back button, closing the tab) asks first.
  beforeNavigate((navigation) => {
    if (!dirty) return;
    if (navigation.type === 'leave') navigation.cancel();
    else if (!window.confirm(t('ui.discardConfirm'))) navigation.cancel();
  });

  function groupName(group: StudentListSummary): string {
    return group.name?.trim() || `${t('groups.unnamed')} #${group.id}`;
  }

  function resetFeedback() {
    errorKey = null;
    messageKey = null;
  }

  function openEditor(
    nextMode: 'create' | 'edit',
    id: number | null,
    listName: string,
    ids: number[]
  ) {
    mode = nextMode;
    editingId = id;
    name = listName;
    selectedIds = ids;
    studentQuery = '';
    className = '';
    savedSignature = signature(listName, ids);
    confirmingDelete = null;
  }

  function closeEditor() {
    mode = 'none';
    editingId = null;
    name = '';
    selectedIds = [];
    currentMembers = [];
  }

  function canLeaveEditor(): boolean {
    return !dirty || window.confirm(t('ui.discardConfirm'));
  }

  async function focusEditor() {
    nameInput?.scrollIntoView({ block: 'center' });
    nameInput?.focus({ preventScroll: true });
  }

  function createGroup() {
    if (busy || directoryFailed || !canLeaveEditor()) return;
    resetFeedback();
    currentMembers = [];
    openEditor('create', null, '', []);
    void focusEditor();
  }

  async function openGroup(id: number) {
    if (busy || (mode === 'edit' && editingId === id) || !canLeaveEditor()) return;
    busy = true;
    resetFeedback();
    try {
      const group = await groupsApi.get(id);
      currentMembers = group.students;
      openEditor('edit', group.id, group.name ?? '', [
        ...new Set(group.students.map((student) => student.id))
      ]);
    } catch {
      errorKey = 'groups.openFailed';
    } finally {
      busy = false;
    }
    if (mode === 'edit' && editingId === id) void focusEditor();
  }

  function setSelected(id: number, selected: boolean) {
    selectedIds = selected
      ? [...new Set([...selectedIds, id])]
      : selectedIds.filter((value) => value !== id);
  }

  function selectVisible(selected: boolean) {
    const visibleIds = visibleStudents.map((student) => student.id);
    selectedIds = selected
      ? [...new Set([...selectedIds, ...visibleIds])]
      : selectedIds.filter((id) => !visibleIds.includes(id));
  }

  async function refreshList() {
    busy = true;
    try {
      items = await groupsApi.list();
      listFailure = null;
    } catch (error) {
      listFailure = statusOf(error);
    } finally {
      busy = false;
    }
  }

  async function save(event: SubmitEvent) {
    event.preventDefault();
    if (busy || directoryFailed || mode === 'none') return;
    resetFeedback();
    if (!name.trim()) {
      errorKey = 'groups.nameRequired';
      void focusEditor();
      return;
    }
    busy = true;
    const input = { name: name.trim(), students: [...new Set(selectedIds)] };
    try {
      if (editingId === null) await groupsApi.create(input);
      else await groupsApi.update(editingId, input);
    } catch (error) {
      const status = error instanceof ApiError ? error.status : 0;
      // 400 on save: the name is taken, or the list was deleted meanwhile (feat/student_list).
      errorKey =
        status === 401
          ? 'editor.expired'
          : status === 400
            ? 'groups.saveRejected'
            : 'groups.saveFailed';
      busy = false;
      return;
    }
    messageKey = 'groups.saved';
    closeEditor();
    // The save succeeded; a failed refresh is reported by the list itself.
    await refreshList();
  }

  async function removeGroup(id: number) {
    if (busy) return;
    busy = true;
    resetFeedback();
    try {
      await groupsApi.remove(id);
      items = items.filter((group) => group.id !== id);
      confirmingDelete = null;
      if (editingId === id) closeEditor();
      messageKey = 'groups.deleted';
    } catch (error) {
      // The backend answers 400 when a survey still uses the list.
      if (error instanceof ApiError && error.status === 400) errorKey = 'groups.inUse';
      else if (error instanceof ApiError && error.status === 401) errorKey = 'editor.expired';
      else errorKey = 'groups.deleteFailed';
    } finally {
      busy = false;
    }
  }

  const card = 'min-w-0 rounded-2xl bg-surface p-5';
  const label = 'mb-2 block text-sm';
</script>

<svelte:head><title>{t('groups.title')} · Anketa GYKAS</title></svelte:head>

<main class="my-6">
  <PageHeader title={t('groups.title')}>
    {#snippet actions()}
      <Button variant="primary" disabled={busy || directoryFailed} onclick={createGroup}>
        ＋ {t('groups.new')}
      </Button>
    {/snippet}
  </PageHeader>

  {#if messageKey}<Notice tone="success" focus>{t(messageKey)}</Notice>{/if}
  {#if errorKey && !nameMissing}<Notice tone="error" focus>{t(errorKey)}</Notice>{/if}
  {#if directoryFailed}
    <Notice tone="error">
      {t('groups.directoryFailed')}
      <Button class="ml-2" onclick={() => invalidateAll()}>{t('load.retry')}</Button>
    </Notice>
  {/if}

  <div
    class="grid items-start gap-6 md:grid-cols-[minmax(230px,0.8fr)_minmax(0,1.8fr)]"
    aria-busy={busy}
  >
    <aside class={card} aria-label={t('groups.list')}>
      <label class={label} for="group-search">{t('groups.searchGroups')}</label>
      <input id="group-search" class="field" type="search" bind:value={groupQuery} />

      {#if listFailure !== null}
        <LoadError class="mt-4" status={listFailure} onretry={refreshList} />
      {/if}

      <div class="mt-4 flex flex-col gap-3">
        {#each filteredGroups as group (group.id)}
          <article
            class={[
              'rounded-xl border border-line bg-panel p-4 text-panel-fg',
              editingId === group.id && 'outline-2 outline-offset-1 outline-focus'
            ]}
          >
            <button
              class="mb-2.5 block w-full text-left text-sm font-semibold wrap-anywhere hover:underline disabled:opacity-50"
              disabled={busy}
              aria-pressed={editingId === group.id}
              onclick={() => openGroup(group.id)}
            >
              {groupName(group)}
            </button>
            <Button
              variant="danger"
              disabled={busy}
              aria-label={`${t('groups.delete')}: ${groupName(group)}`}
              onclick={() => (confirmingDelete = group.id)}
            >
              {t('groups.delete')}
            </Button>
            {#if confirmingDelete === group.id}
              <ConfirmBox
                message={t('groups.deleteConfirm')}
                confirmLabel={t('groups.confirmDelete')}
                {busy}
                onconfirm={() => removeGroup(group.id)}
                oncancel={() => (confirmingDelete = null)}
              />
            {/if}
          </article>
        {:else}
          {#if listFailure === null}
            <p class="px-2 py-6 text-center text-sm leading-relaxed">
              {t(groupQuery ? 'groups.noSearchResults' : 'groups.empty')}
            </p>
          {/if}
        {/each}
      </div>
    </aside>

    <!-- On narrow screens the editor sits above the list and is hidden until a list is open. -->
    <section
      class={[card, mode === 'none' ? 'max-md:hidden' : 'max-md:-order-1']}
      aria-label={t('groups.members')}
    >
      {#if mode === 'none'}
        <p class="px-4 py-20 text-center leading-relaxed">{t('groups.chooseGroup')}</p>
      {:else}
        <form onsubmit={save} novalidate>
          <fieldset class="min-w-0" disabled={busy || directoryFailed}>
            <h2 class="mb-5 text-2xl font-semibold">
              {t(mode === 'create' ? 'groups.new' : 'groups.edit')}
            </h2>

            <label class={label} for="group-name">{t('groups.name')}</label>
            <input
              id="group-name"
              class="field"
              required
              bind:this={nameInput}
              bind:value={name}
              aria-invalid={nameMissing || undefined}
            />
            {#if nameMissing}<FieldError>{t('groups.nameRequired')}</FieldError>{/if}

            <div class="mt-5 grid gap-4 sm:grid-cols-[1fr_1.5fr]">
              <div>
                <label class={label} for="class-filter">{t('groups.class')}</label>
                <select id="class-filter" class="field" bind:value={className}>
                  <option value="">{t('groups.allClasses')}</option>
                  {#each classes as item (item.name)}
                    <option value={item.name}>{item.name}</option>
                  {/each}
                </select>
              </div>
              <div>
                <label class={label} for="student-search">{t('groups.searchStudents')}</label>
                <input id="student-search" class="field" type="search" bind:value={studentQuery} />
              </div>
            </div>

            <div class="my-4 flex flex-wrap gap-3">
              <Button disabled={visibleStudents.length === 0} onclick={() => selectVisible(true)}>
                {t('groups.addVisible')}
              </Button>
              <Button
                disabled={!visibleStudents.some((student) => selectedIds.includes(student.id))}
                onclick={() => selectVisible(false)}
              >
                {t('groups.removeVisible')}
              </Button>
            </div>

            <div
              class="max-h-90 overflow-y-auto rounded-xl border border-line bg-panel text-panel-fg"
              role="region"
              aria-label={t('groups.availableStudents')}
            >
              {#each visibleStudents as student (student.id)}
                <label
                  class="flex cursor-pointer items-center gap-3 border-b border-line p-3.5 last:border-b-0"
                >
                  <input
                    class="size-4 shrink-0 accent-accent"
                    type="checkbox"
                    checked={selectedIds.includes(student.id)}
                    onchange={(event) => setSelected(student.id, event.currentTarget.checked)}
                  />
                  <span>
                    <span class="font-medium">{student.name} {student.lastname}</span>
                    {#if student.username}
                      <small class="mt-1 block text-sm">{student.username}</small>
                    {/if}
                  </span>
                  {#if student.class}<span class="ml-auto shrink-0 text-sm">
                      {student.class}
                    </span>{/if}
                </label>
              {:else}
                <p class="px-2 py-6 text-center text-sm">{t('groups.noStudents')}</p>
              {/each}
            </div>

            <h3 class="mt-6 mb-3 text-sm font-semibold">
              {t('groups.members')} <span aria-live="polite">({members.length})</span>
            </h3>
            <div class="flex flex-wrap gap-2">
              {#each members as student (student.id)}
                <span
                  class="inline-flex items-center gap-2 rounded-lg bg-row py-1 pr-1 pl-2.5 text-sm text-panel-fg"
                >
                  {student.name}
                  {student.lastname}
                  <button
                    type="button"
                    class="grid size-7 place-items-center rounded-md text-lg hover:bg-panel"
                    aria-label={`${t('groups.removeStudent')}: ${student.name} ${student.lastname}`}
                    onclick={() => setSelected(student.id, false)}
                  >
                    ×
                  </button>
                </span>
              {:else}
                <p class="text-sm">{t('groups.noneSelected')}</p>
              {/each}
            </div>

            <div class="mt-6 flex flex-wrap gap-4">
              <Button variant="primary" type="submit" class="max-sm:flex-1">
                {t(busy ? 'editor.saving' : 'groups.save')}
              </Button>
              <Button
                variant="text"
                class="max-sm:flex-1"
                onclick={() => {
                  if (canLeaveEditor()) closeEditor();
                }}
              >
                {t('editor.cancel')}
              </Button>
            </div>
          </fieldset>
        </form>
      {/if}
    </section>
  </div>
</main>
