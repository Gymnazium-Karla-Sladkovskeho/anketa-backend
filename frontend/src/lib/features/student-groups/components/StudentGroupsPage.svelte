<script lang="ts">
  import { untrack, tick } from 'svelte';
  import { Button } from '$lib/core/ui';
  import { ApiError } from '$lib/core/api';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import type { SchoolClass, Student, StudentListSummary } from '$lib/core/api/contracts';
  import { groupsApi } from '../api/groups.api';
  import { filterStudents, mergeStudents } from '../model/students';

  let {
    groups,
    students,
    classes,
    groupLoadFailed = false,
    directoryFailed = false
  }: {
    groups: StudentListSummary[];
    students: Student[];
    classes: SchoolClass[];
    groupLoadFailed?: boolean;
    directoryFailed?: boolean;
  } = $props();

  let items = $state(untrack(() => groups));
  let listFailed = $state(untrack(() => groupLoadFailed));
  let mode = $state<'none' | 'create' | 'edit'>('none');
  let editingId = $state<number | null>(null);
  let name = $state('');
  let selectedIds = $state<number[]>([]);
  let currentMembers = $state<Student[]>([]);
  let originalSignature = $state('');
  let query = $state('');
  let className = $state('');
  let groupQuery = $state('');
  let busy = $state(false);
  let confirmingDelete = $state<number | null>(null);
  let errorKey = $state<MessageKey | null>(null);
  let messageKey = $state<MessageKey | null>(null);
  const roster = $derived(mergeStudents(students, currentMembers));
  const visibleStudents = $derived(filterStudents(roster, query, className));
  const members = $derived(roster.filter((student) => selectedIds.includes(student.id)));
  const filteredGroups = $derived(
    items.filter((group) =>
      (group.name ?? '').toLocaleLowerCase().includes(groupQuery.trim().toLocaleLowerCase())
    )
  );
  const signature = $derived(
    JSON.stringify({ name: name.trim(), students: [...selectedIds].sort((a, b) => a - b) })
  );
  const dirty = $derived(mode !== 'none' && signature !== originalSignature);

  function groupName(group: StudentListSummary): string {
    return group.name?.trim() || `${t('groups.unnamed')} #${group.id}`;
  }

  function clearEditor() {
    mode = 'none';
    editingId = null;
    name = '';
    selectedIds = [];
    currentMembers = [];
    query = '';
    className = '';
  }

  function canLeaveEditor(): boolean {
    return !dirty || window.confirm(t('groups.discardConfirm'));
  }

  async function focusEditor() {
    await tick();
    const field = document.getElementById('group-name');
    field?.scrollIntoView({ block: 'center' });
    field?.focus({ preventScroll: true });
  }

  function createGroup() {
    if (busy || directoryFailed || !canLeaveEditor()) return;
    clearEditor();
    mode = 'create';
    originalSignature = JSON.stringify({ name: '', students: [] });
    confirmingDelete = null;
    errorKey = null;
    messageKey = null;
    void focusEditor();
  }

  async function openGroup(id: number) {
    if (busy || (editingId === id && mode === 'edit') || !canLeaveEditor()) return;
    busy = true;
    errorKey = null;
    messageKey = null;
    try {
      const group = await groupsApi.get(id);
      name = group.name ?? '';
      selectedIds = [...new Set(group.students.map((student) => student.id))];
      currentMembers = group.students;
      editingId = group.id;
      mode = 'edit';
      query = '';
      className = '';
      originalSignature = JSON.stringify({
        name: name.trim(),
        students: [...selectedIds].sort((a, b) => a - b)
      });
      confirmingDelete = null;
    } catch {
      errorKey = 'groups.openFailed';
    } finally {
      busy = false;
    }
    if (mode === 'edit' && editingId === id) void focusEditor();
  }

  function toggleStudent(id: number, checked: boolean) {
    selectedIds = checked
      ? [...new Set([...selectedIds, id])]
      : selectedIds.filter((value) => value !== id);
  }

  function addVisible() {
    selectedIds = [...new Set([...selectedIds, ...visibleStudents.map((student) => student.id)])];
  }

  function removeVisible() {
    const ids = new Set(visibleStudents.map((student) => student.id));
    selectedIds = selectedIds.filter((id) => !ids.has(id));
  }

  async function refreshList() {
    busy = true;
    try {
      items = await groupsApi.list();
      listFailed = false;
    } catch {
      listFailed = true;
    } finally {
      busy = false;
    }
  }

  async function save(event: SubmitEvent) {
    event.preventDefault();
    if (busy || directoryFailed || mode === 'none') return;
    errorKey = null;
    messageKey = null;
    if (!name.trim()) {
      errorKey = 'groups.nameRequired';
      void focusEditor();
      return;
    }
    busy = true;
    const input = {
      name: name.trim(),
      students: [...new Set(selectedIds)].map((id) => ({ id }))
    };
    try {
      if (editingId === null) await groupsApi.create(input);
      else await groupsApi.update(editingId, input);
    } catch (error) {
      errorKey =
        error instanceof ApiError && error.status === 401 ? 'editor.expired' : 'groups.saveFailed';
      busy = false;
      return;
    }
    messageKey = 'groups.saved';
    clearEditor();
    // Saving succeeded. A list-refresh failure is reported separately from the mutation.
    await refreshList();
  }

  async function removeGroup(id: number) {
    if (busy) return;
    busy = true;
    errorKey = null;
    messageKey = null;
    try {
      await groupsApi.remove(id);
      items = items.filter((group) => group.id !== id);
      confirmingDelete = null;
      if (editingId === id) clearEditor();
      messageKey = 'groups.deleted';
    } catch {
      errorKey = 'groups.deleteFailed';
    } finally {
      busy = false;
    }
  }
</script>

<svelte:head><title>{t('groups.title')} · Anketa GYKAS</title></svelte:head>

<main>
  <div class="page-heading">
    <h1>{t('groups.title')}</h1>
    <Button
      variant="primary"
      color="#355e76"
      onclick={createGroup}
      disabled={busy || directoryFailed}
    >
      ＋ {t('groups.new')}
    </Button>
  </div>
  {#if messageKey}<p class="feedback" role="status">{t(messageKey)}</p>{/if}
  {#if errorKey}<p class="feedback" role="alert">{t(errorKey)}</p>{/if}
  {#if directoryFailed}<p class="feedback" role="alert">{t('groups.directoryFailed')}</p>{/if}
  <div class="workspace" aria-busy={busy}>
    <aside aria-label={t('groups.list')}>
      <label for="group-search">{t('groups.searchGroups')}</label>
      <input id="group-search" type="search" bind:value={groupQuery} />
      {#if listFailed}
        <p class="empty" role="alert">{t('groups.listFailed')}</p>
        <button class="text-button ui-action ui-action--text" disabled={busy} onclick={refreshList}>
          {t('groups.retry')}
        </button>
      {/if}
      <div class="group-list">
        {#each filteredGroups as group (group.id)}
          <article class:current={editingId === group.id}>
            <button
              class="group-name ui-action ui-action--text"
              disabled={busy}
              onclick={() => openGroup(group.id)}
              aria-pressed={editingId === group.id}
            >
              {groupName(group)}
            </button>
            <button
              class="text-button ui-action ui-action--danger"
              disabled={busy}
              aria-label={`${t('groups.delete')}: ${groupName(group)}`}
              onclick={() => (confirmingDelete = group.id)}
            >
              {t('groups.delete')}
            </button>
            {#if confirmingDelete === group.id}
              <div class="confirmation">
                <p>{t('groups.deleteConfirm')}</p>
                <button
                  class="ui-action ui-action--danger"
                  disabled={busy}
                  onclick={() => removeGroup(group.id)}
                >
                  {t('groups.confirmDelete')}
                </button>
                <button
                  class="ui-action ui-action--secondary"
                  disabled={busy}
                  onclick={() => (confirmingDelete = null)}
                >
                  {t('editor.cancel')}
                </button>
              </div>
            {/if}
          </article>
        {:else}
          {#if !listFailed}<p class="empty">
              {t(groupQuery ? 'groups.noSearchResults' : 'groups.empty')}
            </p>{/if}
        {/each}
      </div>
    </aside>
    <section class="editor" class:editing-mode={mode !== 'none'} aria-label={t('groups.members')}>
      {#if mode === 'none'}
        <p class="welcome">{t('groups.chooseGroup')}</p>
      {:else}
        <form onsubmit={save} novalidate>
          <fieldset disabled={busy || directoryFailed}>
            <h2>{t(mode === 'create' ? 'groups.new' : 'groups.edit')}</h2>
            <label for="group-name">{t('groups.name')}</label>
            <input
              id="group-name"
              bind:value={name}
              aria-invalid={(errorKey === 'groups.nameRequired' && !name.trim()) || undefined}
              required
            />
            {#if errorKey === 'groups.nameRequired' && !name.trim()}<p class="field-error">
                {t('groups.nameRequired')}
              </p>{/if}
            <div class="filters">
              <div>
                <label for="class-filter">{t('groups.class')}</label><select
                  id="class-filter"
                  bind:value={className}
                >
                  <option value="">
                    {t('groups.allClasses')}
                  </option>{#each classes as item (item.name)}<option value={item.name}>
                      {item.name}
                    </option>{/each}
                </select>
              </div>
              <div>
                <label for="student-search">
                  {t('groups.searchStudents')}
                </label><input id="student-search" type="search" bind:value={query} />
              </div>
            </div>
            <div class="bulk-actions">
              <button
                class="ui-action ui-action--secondary"
                type="button"
                disabled={visibleStudents.length === 0}
                onclick={addVisible}
              >
                {t('groups.addVisible')}
              </button>
              <button
                class="ui-action ui-action--secondary"
                type="button"
                disabled={!visibleStudents.some((student) => selectedIds.includes(student.id))}
                onclick={removeVisible}
              >
                {t('groups.removeVisible')}
              </button>
            </div>
            <div class="roster" role="region" aria-label={t('groups.availableStudents')}>
              {#each visibleStudents as student (student.id)}
                <label class="student-row">
                  <input
                    type="checkbox"
                    checked={selectedIds.includes(student.id)}
                    onchange={(event) => toggleStudent(student.id, event.currentTarget.checked)}
                  />
                  <span>
                    <strong>
                      {student.name}
                      {student.lastname}
                    </strong>{#if student.username}<small>
                        {student.username}
                      </small>{/if}
                  </span>
                  {#if student.class}<span class="class-name">
                      {student.class}
                    </span>{/if}
                </label>
              {:else}<p class="empty">{t('groups.noStudents')}</p>{/each}
            </div>
            <h3>
              {t('groups.members')} <span aria-live="polite">({members.length})</span>
            </h3>
            <div class="selected-students">
              {#each members as student (student.id)}
                <span class="member">
                  {student.name}
                  {student.lastname}<button
                    class="ui-action ui-action--secondary"
                    type="button"
                    aria-label={`${t('groups.removeStudent')}: ${student.name} ${student.lastname}`}
                    onclick={() => toggleStudent(student.id, false)}
                  >
                    ×
                  </button>
                </span>
              {:else}<p class="hint">{t('groups.noneSelected')}</p>{/each}
            </div>
            <div class="form-actions">
              <Button
                variant="primary"
                type="submit"
                color="#355e76"
                disabled={busy || directoryFailed}
              >
                {t(busy ? 'editor.saving' : 'groups.save')}
              </Button>
              <button
                class="cancel ui-action ui-action--text"
                type="button"
                onclick={() => {
                  if (canLeaveEditor()) clearEditor();
                }}
              >
                {t('editor.cancel')}
              </button>
            </div>
          </fieldset>
        </form>
      {/if}
    </section>
  </div>
</main>

<style>
  main {
    margin: 1.5rem 0;
  }
  .page-heading {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 1rem;
    margin-bottom: 1.5rem;
  }
  h1 {
    font:
      2rem/1.2 Arial,
      Helvetica,
      sans-serif;
    font-weight: 600;
  }
  h2 {
    font:
      1.5rem/1.3 Arial,
      Helvetica,
      sans-serif;
    font-weight: 600;
    margin-bottom: 1.25rem;
  }
  .workspace {
    display: grid;
    grid-template-columns: minmax(230px, 0.8fr) minmax(0, 1.8fr);
    gap: 1.5rem;
    align-items: start;
  }
  aside,
  .editor {
    min-width: 0;
    background: var(--surface);
    border-radius: 0.85rem;
    padding: 1.25rem;
  }
  label {
    display: block;
    font-size: 0.875rem;
    margin: 0 0 0.5rem;
  }
  input:not([type='checkbox']),
  select {
    width: 100%;
    min-height: 2.75rem;
    border: 1px solid #97aab4;
    border-radius: 0.5rem;
    padding: 0.65rem 0.75rem;
    background: white;
    color: #294350;
  }
  .group-list {
    display: flex;
    flex-direction: column;
    gap: 0.75rem;
    margin-top: 1rem;
  }
  article {
    padding: 1rem;
    background: var(--panel);
    color: var(--panel-text);
    border: 1px solid var(--row-border);
    border-radius: 0.65rem;
  }
  article.current {
    outline: 2px solid #79a9a0;
    outline-offset: 1px;
  }
  .group-name {
    display: block;
    width: 100%;
    text-align: left;
    overflow-wrap: anywhere;
    font-size: 0.9rem;
    font-weight: 600;
    margin-bottom: 0.65rem;
  }
  .text-button {
    font-size: 0.875rem;
    text-decoration: underline;
    text-underline-offset: 3px;
    padding: 0.25rem 0;
  }
  .confirmation {
    margin-top: 0.75rem;
    padding-top: 0.75rem;
    border-top: 1px solid var(--row-border);
  }
  .confirmation p {
    font-size: 0.875rem;
    line-height: 1.6;
    margin-bottom: 0.6rem;
  }
  .confirmation button {
    border-radius: 0.4rem;
    padding: 0.4rem 0.6rem;
    background: var(--row);
    font-size: 0.875rem;
    margin: 0 0.4rem 0.4rem 0;
  }
  .welcome {
    text-align: center;
    padding: 5rem 1rem;
    line-height: 1.7;
  }
  fieldset {
    border: 0;
    padding: 0;
    min-width: 0;
  }
  .filters {
    display: grid;
    grid-template-columns: 1fr 1.5fr;
    gap: 1rem;
    margin-top: 1.25rem;
  }
  .bulk-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 0.75rem;
    margin: 1rem 0;
  }
  .bulk-actions button {
    padding: 0.5rem 0.7rem;
    background: var(--row);
    color: var(--panel-text);
    border: 1px solid var(--row-border);
    border-radius: 0.5rem;
    font-size: 0.875rem;
  }
  .roster {
    max-height: 360px;
    overflow-y: auto;
    border: 1px solid var(--row-border);
    border-radius: 0.65rem;
    background: var(--panel);
    color: var(--panel-text);
  }
  .student-row {
    display: flex;
    align-items: center;
    gap: 0.75rem;
    padding: 0.85rem;
    margin: 0;
    border-bottom: 1px solid var(--row-border);
    cursor: pointer;
  }
  .student-row:last-child {
    border-bottom: 0;
  }
  .student-row input {
    width: 1rem;
    height: 1rem;
    flex-shrink: 0;
    accent-color: #537e76;
  }
  .student-row strong {
    font-weight: 500;
  }
  .student-row small {
    display: block;
    margin-top: 0.25rem;
    font-size: 0.875rem;
  }
  .class-name {
    margin-left: auto;
    flex-shrink: 0;
    font-size: 0.875rem;
  }
  h3 {
    margin: 1.5rem 0 0.75rem;
    font-size: 0.875rem;
    font-weight: 600;
  }
  .selected-students {
    display: flex;
    flex-wrap: wrap;
    gap: 0.5rem;
  }
  .member {
    display: inline-flex;
    gap: 0.5rem;
    align-items: center;
    padding: 0.4rem 0.6rem;
    border-radius: 0.5rem;
    background: var(--row);
    color: var(--panel-text);
    font-size: 0.875rem;
  }
  .member button {
    min-width: 1.5rem;
    min-height: 1.5rem;
    font-size: 1.1rem;
  }
  .empty {
    padding: 1.5rem 0.5rem;
    text-align: center;
    font-size: 0.875rem;
    line-height: 1.6;
  }
  .hint {
    font-size: 0.875rem;
  }
  .form-actions {
    display: flex;
    flex-wrap: wrap;
    gap: 1rem;
    margin-top: 1.5rem;
  }
  .cancel {
    padding: 0.7rem 1rem;
    text-decoration: underline;
    font-size: 0.875rem;
    text-underline-offset: 3px;
  }
  .feedback {
    padding: 1rem;
    margin-bottom: 1rem;
    background: var(--surface);
    border: 1px solid var(--row-border);
    border-radius: 0.65rem;
    font-size: 0.875rem;
    line-height: 1.6;
  }
  button:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }
  @media (max-width: 700px) {
    main {
      padding: 0 0.75rem 1.5rem;
    }
    h1 {
      font-size: 1.7rem;
    }
    .page-heading {
      flex-direction: column;
      align-items: stretch;
    }
    .workspace {
      grid-template-columns: 1fr;
    }
    .editor:not(.editing-mode) {
      display: none;
    }
    .editor.editing-mode {
      order: -1;
    }
    .filters {
      grid-template-columns: 1fr;
    }
    .welcome {
      padding: 2rem 0.5rem;
    }
    .form-actions :global(button) {
      flex: 1;
    }
  }
</style>
