<script lang="ts">
  import { ApiError } from '$lib/core/api';
  import { onMount, tick } from 'svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { t } from '$lib/core/i18n/index.svelte';
  import { usersApi } from '$lib/features/users';
  import type { GeneratedCredentials, Student, Teacher } from '$lib/core/api/contracts';
  import { Button } from '$lib/core/ui';
  let showEditor = $state(false);
  let editorPanel: HTMLElement;
  let opener: HTMLElement | null = null;
  let directoryPanel: HTMLElement;
  async function changePage(value: number) {
    listPage = value;
    await tick();
    directoryPanel?.focus({ preventScroll: true });
    directoryPanel?.scrollIntoView({ block: 'start' });
  }
  async function closeEditor() {
    confirming = null;
    clear();
    await tick();
    opener?.focus();
  }
  async function revealEditor() {
    opener = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    showEditor = true;
    await tick();
    editorPanel?.scrollIntoView({ block: 'start' });
    editorPanel?.querySelector<HTMLElement>('input,button')?.focus({ preventScroll: true });
  }
  type Kind = 'student' | 'teacher';
  let kind = $state<Kind>('student');
  let students = $state<Student[]>([]),
    teachers = $state<Teacher[]>([]);
  let search = $state(''),
    selectedClass = $state('');
  let loading = $state(true),
    failed = $state(false),
    busy = $state(false);
  let error = $state(false);
  let message = $state<MessageKey | null>(null);
  let editing = $state<{ kind: Kind; id: number } | null>(null);
  let username = $state('');
  let name = $state(''),
    lastname = $state(''),
    className = $state(''),
    active = $state(true);
  let credentials = $state<GeneratedCredentials | null>(null);
  let confirming = $state<{
    action: 'delete' | 'reset';
    kind: Kind;
    user: Student | Teacher;
  } | null>(null);
  const normalize = (s: string) => s.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
  const rows = $derived(
    (kind === 'student' ? students : teachers).filter(
      (user) =>
        normalize(
          `${user.name} ${user.lastname} ${'username' in user ? user.username : ''}`
        ).includes(normalize(search)) &&
        (kind !== 'student' || !selectedClass || ('class' in user && user.class === selectedClass))
    )
  );
  let listPage = $state(1);
  const pageCount = $derived(Math.max(1, Math.ceil(rows.length / 15)));
  const visibleRows = $derived(rows.slice((listPage - 1) * 15, listPage * 15));
  $effect(() => {
    search;
    selectedClass;
    kind;
    listPage = 1;
  });
  $effect(() => {
    if (listPage > pageCount) listPage = pageCount;
  });
  const classes = $derived(
    [
      ...new Set(students.map((user) => user.class).filter((value): value is string => !!value))
    ].sort()
  );
  async function load() {
    loading = true;
    failed = false;
    try {
      if (kind === 'student') {
        const classes = await usersApi.classes();
        students = classes.length ? await usersApi.students(classes.map((c) => c.name)) : [];
      } else teachers = await usersApi.allTeachers();
    } catch {
      failed = true;
    } finally {
      loading = false;
    }
  }
  onMount(load);
  function clear() {
    showEditor = false;
    editing = null;
    username = '';
    name = '';
    lastname = '';
    className = '';
    active = true;
  }
  function edit(user: Student | Teacher) {
    username = 'username' in user ? (user.username ?? '') : '';
    editing = { kind, id: user.id };
    name = user.name;
    lastname = user.lastname;
    className = 'class' in user ? (user.class ?? '') : '';
    active = 'active' in user ? user.active : true;
    confirming = null;
    error = false;
    message = null;
    void revealEditor();
  }
  function ask(action: 'delete' | 'reset', user: Student | Teacher) {
    confirming = { action, kind, user };
    void revealEditor();
  }
  function askFromMenu(event: MouseEvent, action: 'delete' | 'reset', user: Student | Teacher) {
    const menu = (event.currentTarget as HTMLButtonElement).closest('details');
    if (menu) {
      menu.open = false;
      menu.querySelector('summary')?.focus();
    }
    ask(action, user);
  }
  async function save(event: SubmitEvent) {
    event.preventDefault();
    if (busy || loading || failed) return;
    const type = editing?.kind ?? kind;
    if (
      !name.trim() ||
      !lastname.trim() ||
      (type === 'student' && !className.trim()) ||
      (!editing && (!username.trim() || username.trim().length > 25))
    ) {
      message = 'admin.required';
      return;
    }
    busy = true;
    error = false;
    message = null;
    credentials = null;
    try {
      const value = { name: name.trim(), lastname: lastname.trim() };
      if (editing) {
        if (type === 'student')
          await usersApi.updateStudent(editing.id, { ...value, class: className.trim() });
        else await usersApi.updateTeacher(editing.id, { ...value, active });
      } else
        credentials =
          type === 'student'
            ? await usersApi.createStudent({
                ...value,
                class: className.trim(),
                username: username.trim()
              })
            : await usersApi.createTeacher({ ...value, username: username.trim() });
      message = 'admin.saved';
      clear();
      await load();
    } catch (e) {
      if (e instanceof ApiError && e.status === 400 && !editing)
        message = 'admin.userCreateRejected';
      else error = true;
    } finally {
      busy = false;
    }
  }
  async function confirm() {
    if (!confirming || busy) return;
    const target = confirming;
    busy = true;
    error = false;
    credentials = null;
    message = null;
    try {
      if (target.action === 'reset') credentials = await usersApi.resetPassword(target.user.id);
      else {
        await usersApi.remove(target.kind, target.user.id);
        message = 'admin.deleted';
      }
      confirming = null;
      clear();
      await load();
    } catch {
      error = true;
    } finally {
      busy = false;
    }
  }
</script>

<svelte:head><title>{t('admin.users')} · Anketa GYKAS</title></svelte:head>
<main class="admin-page">
  <div class="page-heading">
    <h1>{t('admin.users')}</h1>
    <Button
      variant="primary"
      disabled={busy || loading || failed}
      onclick={() => {
        clear();
        confirming = null;
        void revealEditor();
      }}
    >
      ＋ {t('admin.newUser')}
    </Button>
  </div>
  {#if error}<p class="feedback" role="alert">{t('admin.actionFailed')}</p>{/if}
  {#if message}<p
      class="feedback"
      role={message === 'admin.required' || message === 'admin.userCreateRejected'
        ? 'alert'
        : 'status'}
    >
      {t(message)}
    </p>{/if}
  {#if credentials}<section class="panel" aria-label={t('admin.credentials')}>
      <h2>{t('admin.credentials')}</h2>
      <p class="hint">{t('admin.credentialsHint')}</p>
      <p class="credentials">
        {t('admin.username')}: {credentials.username}<br />{t('admin.password')}: {credentials.password}
      </p>
      <button class="ui-action ui-action--secondary" onclick={() => (credentials = null)}>
        {t('admin.dismiss')}
      </button>
    </section>{/if}
  <div class="toolbar" role="group" aria-label={t('admin.users')}>
    <button
      class="ui-action ui-action--secondary"
      disabled={busy || loading}
      aria-pressed={kind === 'student'}
      class:ui-action--primary={kind === 'student'}
      onclick={() => {
        kind = 'student';
        clear();
        confirming = null;
        void load();
      }}
    >
      {t('admin.students')}
    </button>
    <button
      class="ui-action ui-action--secondary"
      disabled={busy || loading}
      aria-pressed={kind === 'teacher'}
      class:ui-action--primary={kind === 'teacher'}
      onclick={() => {
        kind = 'teacher';
        clear();
        confirming = null;
        void load();
      }}
    >
      {t('admin.teachers')}
    </button>
  </div>
  {#if failed}<p role="alert" class="feedback">
      {t('admin.loadFailed')}
      <button class="ui-action ui-action--secondary" disabled={loading || busy} onclick={load}>
        {t('admin.retry')}
      </button>
    </p>{/if}
  <div class="user-grid grid" class:with-editor={showEditor}>
    <section
      class="panel"
      bind:this={directoryPanel}
      tabindex="-1"
      aria-label={t(kind === 'student' ? 'admin.students' : 'admin.teachers')}
      aria-busy={loading}
    >
      <label>{t('admin.search')}<input type="search" bind:value={search} /></label>
      {#if kind === 'student'}<label>
          {t('admin.class')}<select bind:value={selectedClass}>
            <option value="">
              {t('admin.allClasses')}
            </option>{#each classes as value}<option>
                {value}
              </option>{/each}
          </select>
        </label>{/if}
      {#if loading}<p role="status">{t('admin.busy')}</p>{:else if !failed}
        {#each visibleRows as user (user.id)}<article class="item">
            <h3>{user.name} {user.lastname}</h3>
            <p>
              {#if 'username' in user}{user.username} ·
              {/if}#{user.id}{#if 'class' in user}
                · {user.class ?? ''}{/if}{#if 'active' in user && !user.active}
                · {t('admin.inactive')}{/if}
            </p>
            <div class="actions">
              <button
                class="ui-action ui-action--secondary"
                disabled={busy}
                onclick={() => edit(user)}
              >
                {t('admin.edit')}
              </button>
              <details class="user-actions">
                <summary class="ui-action ui-action--text">
                  {t('admin.moreActions')}
                </summary>
                <div class="user-actions-options">
                  <button
                    class="ui-action ui-action--secondary"
                    disabled={busy}
                    onclick={(event) => askFromMenu(event, 'reset', user)}
                  >
                    {t('admin.reset')}
                  </button>
                  <button
                    class="ui-action ui-action--danger"
                    disabled={busy}
                    onclick={(event) => askFromMenu(event, 'delete', user)}
                  >
                    {t('admin.delete')}
                  </button>
                </div>
              </details>
            </div>
          </article>{:else}<p class="empty">{t('admin.empty')}</p>{/each}
        {#if pageCount > 1}<div class="toolbar" aria-label={t('ui.pagination')}>
            <button
              class="ui-action ui-action--secondary"
              disabled={listPage <= 1}
              onclick={() => changePage(listPage - 1)}
            >
              {t('admin.previous')}
            </button><span>{listPage} / {pageCount} · {rows.length}</span><button
              class="ui-action ui-action--secondary"
              disabled={listPage >= pageCount}
              onclick={() => changePage(listPage + 1)}
            >
              {t('admin.next')}
            </button>
          </div>{/if}
      {/if}
    </section>
    <section
      class="panel editor-panel"
      aria-labelledby="user-editor-title"
      hidden={!showEditor}
      bind:this={editorPanel}
    >
      {#if confirming}
        <h2 id="user-editor-title">{confirming.user.name} {confirming.user.lastname}</h2>
        <p>
          {t(
            confirming.action === 'reset'
              ? 'admin.resetConfirm'
              : confirming.kind === 'teacher'
                ? 'admin.deleteTeacherConfirm'
                : 'admin.deleteStudentConfirm'
          )}
        </p>
        <div class="actions">
          <button disabled={busy} class="danger ui-action ui-action--danger" onclick={confirm}>
            {t('admin.confirm')}
          </button><button
            class="ui-action ui-action--secondary"
            disabled={busy}
            onclick={closeEditor}
          >
            {t('admin.cancel')}
          </button>
        </div>
      {:else}
        <h2 id="user-editor-title">
          {t(editing ? 'admin.editUser' : 'admin.newUser')} · {t(
            kind === 'student' ? 'admin.students' : 'admin.teachers'
          )}
        </h2>
        <form onsubmit={save}>
          <fieldset disabled={busy || loading || failed}>
            <label>{t('admin.name')}<input bind:value={name} required /></label>
            <label>{t('admin.lastname')}<input bind:value={lastname} required /></label>
            {#if !editing}<label>
                {t('admin.username')}<input
                  bind:value={username}
                  maxlength={25}
                  autocomplete="off"
                  required
                />
              </label>
            {:else if username}<p class="hint">
                {t('admin.username')}: {username}
              </p>{/if}
            {#if kind === 'student'}
              <label>
                {t('admin.class')}<input bind:value={className} required />
              </label>
            {/if}
            {#if editing && kind === 'teacher'}<label>
                <input type="checkbox" bind:checked={active} />{t('admin.active')}
              </label>{/if}
            <div class="actions">
              <button type="submit" class="primary ui-action ui-action--primary">
                {t(busy ? 'admin.busy' : 'admin.save')}
              </button><button
                class="ui-action ui-action--secondary"
                type="button"
                onclick={closeEditor}
              >
                {t('admin.cancel')}
              </button>
            </div>
          </fieldset>
        </form>
      {/if}
    </section>
  </div>
</main>
