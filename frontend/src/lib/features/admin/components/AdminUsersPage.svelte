<script lang="ts">
  import { tick } from 'svelte';
  import { invalidateAll } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import type {
    GeneratedCredentials,
    SchoolClass,
    Student,
    Teacher
  } from '$lib/core/api/contracts';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { Button, ConfirmBox, LoadError, Notice, PageHeader } from '$lib/core/ui';
  import { focusOnMount, matchesSearch } from '$lib/core/utils';
  import { usersApi } from '$lib/features/users';

  type Kind = 'student' | 'teacher';
  type User = Student | Teacher;
  const PAGE_SIZE = 15;

  let {
    classes,
    students,
    teachers,
    failure = null
  }: {
    classes: SchoolClass[];
    students: Student[];
    teachers: Teacher[];
    failure?: number | null;
  } = $props();

  // Directory (left column). Switching tabs reuses data loaded by the route.
  let kind = $state<Kind>('student');
  let search = $state('');
  let selectedClass = $state('');
  let listPage = $state(1);
  let directoryPanel: HTMLElement;

  // Editor or confirmation (right column).
  let editorOpen = $state(false);
  let editing = $state<{ kind: Kind; id: number } | null>(null);
  let confirming = $state<{ action: 'delete' | 'reset'; kind: Kind; user: User } | null>(null);
  let form = $state({ username: '', name: '', lastname: '', className: '', active: true });
  let editorPanel: HTMLElement;
  let nameField = $state<HTMLInputElement>();
  let openerElement: HTMLElement | null = null;

  // Feedback.
  let busy = $state(false);
  let actionFailed = $state(false);
  let message = $state<MessageKey | null>(null);
  let credentials = $state<GeneratedCredentials | null>(null);

  const classNames = $derived([...new Set(classes.map((item) => item.name))].sort());
  const users = $derived<User[]>(kind === 'student' ? students : teachers);
  const rows = $derived(
    users.filter(
      (user) =>
        matchesSearch(`${user.name} ${user.lastname} ${user.username ?? ''}`, search) &&
        (!selectedClass || ('class' in user && user.class === selectedClass))
    )
  );
  const pageCount = $derived(Math.max(1, Math.ceil(rows.length / PAGE_SIZE)));
  const currentPage = $derived(Math.min(listPage, pageCount));
  const visibleRows = $derived(rows.slice((currentPage - 1) * PAGE_SIZE, currentPage * PAGE_SIZE));
  const editorKind = $derived(editing?.kind ?? kind);
  const isError = $derived(
    message === 'admin.required' ||
      message === 'admin.classHint' ||
      message === 'admin.userCreateRejected' ||
      message === 'editor.expired'
  );

  function switchKind(next: Kind) {
    kind = next;
    listPage = 1;
    selectedClass = '';
    closeEditor();
  }

  async function changePage(value: number) {
    listPage = value;
    await tick();
    directoryPanel.focus({ preventScroll: true });
    directoryPanel.scrollIntoView({ block: 'start' });
  }

  /** Shows the editor panel and moves focus into it; focus returns to the opener on close. */
  async function revealEditor(opener: HTMLElement | null = null) {
    if (opener) openerElement = opener;
    editorOpen = true;
    await tick();
    editorPanel.scrollIntoView({ block: 'start' });
    // A confirmation focuses its own Cancel button.
    if (!confirming) nameField?.focus({ preventScroll: true });
  }

  // A new search or class filter starts again from the first page.
  function setSearch(value: string) {
    search = value;
    listPage = 1;
  }

  function setClass(value: string) {
    selectedClass = value;
    listPage = 1;
  }

  function closeEditor() {
    editorOpen = false;
    editing = null;
    confirming = null;
    form = { username: '', name: '', lastname: '', className: '', active: true };
  }

  async function cancelEditor() {
    closeEditor();
    await tick();
    openerElement?.focus();
  }

  function eventElement(event: MouseEvent): HTMLElement | null {
    return event.currentTarget instanceof HTMLElement ? event.currentTarget : null;
  }

  function newUser(event: MouseEvent) {
    closeEditor();
    void revealEditor(eventElement(event));
  }

  function edit(user: User, event: MouseEvent) {
    closeEditor();
    editing = { kind, id: user.id };
    form = {
      username: user.username ?? '',
      name: user.name,
      lastname: user.lastname,
      className: 'class' in user ? (user.class ?? '') : '',
      active: 'active' in user ? user.active : true
    };
    actionFailed = false;
    message = null;
    void revealEditor(eventElement(event));
  }

  function ask(event: MouseEvent, action: 'delete' | 'reset', user: User) {
    // Close the "more actions" menu before moving focus to the confirmation.
    // Its summary is the stable element that can take focus back after the confirmation.
    const menu =
      event.currentTarget instanceof HTMLElement ? event.currentTarget.closest('details') : null;
    const summary = menu?.querySelector<HTMLElement>('summary') ?? null;
    summary?.focus();
    if (menu) menu.open = false;
    closeEditor();
    confirming = { action, kind, user };
    void revealEditor(summary);
  }

  function formValid(type: Kind): boolean {
    const username = form.username.trim();
    return (
      !!form.name.trim() &&
      !!form.lastname.trim() &&
      (type !== 'student' || !!form.className.trim()) &&
      (editing !== null || (username.length > 0 && username.length <= 25))
    );
  }

  async function save(event: SubmitEvent) {
    event.preventDefault();
    if (busy || failure !== null) return;
    const type = editorKind;
    if (!formValid(type)) {
      message = 'admin.required';
      return;
    }
    // The backend splits class filters on commas, so a comma would break that class.
    if (type === 'student' && form.className.includes(',')) {
      message = 'admin.classHint';
      return;
    }
    busy = true;
    actionFailed = false;
    message = null;
    credentials = null;
    const person = { name: form.name.trim(), lastname: form.lastname.trim() };
    const username = form.username.trim();

    try {
      if (editing && type === 'student') {
        await usersApi.updateStudent(editing.id, { ...person, class: form.className.trim() });
      } else if (editing) {
        await usersApi.updateTeacher(editing.id, { ...person, active: form.active });
      } else if (type === 'student') {
        credentials = await usersApi.createStudent({
          ...person,
          class: form.className.trim(),
          username
        });
      } else {
        credentials = await usersApi.createTeacher({ ...person, username });
      }
    } catch (error) {
      // 400 on create usually means the username is taken.
      if (error instanceof ApiError && error.status === 400 && !editing)
        message = 'admin.userCreateRejected';
      else if (error instanceof ApiError && error.status === 401) message = 'editor.expired';
      else actionFailed = true;
      busy = false;
      return;
    }

    message = 'admin.saved';
    closeEditor();
    // The route loader refreshes the directory; local feedback and focus stay put.
    await invalidateAll().catch(() => {});
    busy = false;
  }

  async function confirmAction() {
    if (!confirming || busy) return;
    const { action, kind: targetKind, user } = confirming;
    busy = true;
    actionFailed = false;
    credentials = null;
    message = null;

    try {
      if (action === 'reset') {
        credentials = await usersApi.resetPassword(user.id);
      } else {
        await usersApi.remove(targetKind, user.id);
        message = 'admin.deleted';
      }
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) message = 'editor.expired';
      else actionFailed = true;
      busy = false;
      return;
    }

    closeEditor();
    await invalidateAll().catch(() => {});
    busy = false;
  }

  const card = 'min-w-0 rounded-2xl bg-surface p-4 sm:p-5';
  const label = 'mb-3.5 block text-sm';
  const confirmMessage = (target: NonNullable<typeof confirming>): MessageKey =>
    target.action === 'reset'
      ? 'admin.resetConfirm'
      : target.kind === 'teacher'
        ? 'admin.deleteTeacherConfirm'
        : 'admin.deleteStudentConfirm';
</script>

<svelte:head><title>{t('admin.users')} · Anketa GYKAS</title></svelte:head>

<main class="my-6">
  <PageHeader title={t('admin.users')}>
    {#snippet actions()}
      <Button
        variant="primary"
        disabled={busy || failure !== null}
        onclick={(event) => newUser(event)}
      >
        ＋ {t('admin.newUser')}
      </Button>
    {/snippet}
  </PageHeader>

  {#if actionFailed}<Notice tone="error" focus>{t('admin.actionFailed')}</Notice>{/if}
  {#if message}
    <Notice tone={isError ? 'error' : 'success'} focus={!credentials}>{t(message)}</Notice>
  {/if}

  {#if credentials}
    <section
      class={[card, 'mb-4 outline-none']}
      aria-label={t('admin.credentials')}
      role="status"
      use:focusOnMount
    >
      <h2 class="mb-2 font-semibold">{t('admin.credentials')}</h2>
      <p class="mb-3 text-sm opacity-80">{t('admin.credentialsHint')}</p>
      <p class="mb-4 font-mono text-sm leading-loose wrap-anywhere whitespace-pre-wrap select-text">
        {t('admin.username')}: {credentials.username}<br />
        {t('admin.password')}: {credentials.password}
      </p>
      <Button onclick={() => (credentials = null)}>{t('admin.dismiss')}</Button>
    </section>
  {/if}

  <div class="mb-4 flex flex-wrap gap-2.5" role="group" aria-label={t('admin.users')}>
    {#each [['student', 'admin.students'], ['teacher', 'admin.teachers']] as const as [value, key] (value)}
      <Button
        variant={kind === value ? 'primary' : 'secondary'}
        aria-pressed={kind === value}
        disabled={busy || failure !== null}
        onclick={() => switchKind(value)}
      >
        {t(key)}
      </Button>
    {/each}
  </div>

  {#if failure !== null}
    <LoadError class="mb-4" status={failure} />
  {/if}

  <div
    class={[
      'grid items-start gap-5',
      editorOpen && 'md:grid-cols-[minmax(0,1.4fr)_minmax(270px,1fr)]'
    ]}
  >
    <section
      bind:this={directoryPanel}
      class={card}
      tabindex="-1"
      aria-label={t(kind === 'student' ? 'admin.students' : 'admin.teachers')}
      aria-busy={busy}
    >
      <label class={label}>
        {t('admin.search')}
        <input class="mt-1.5 field" type="search" bind:value={() => search, setSearch} />
      </label>
      {#if kind === 'student'}
        <label class={label}>
          {t('admin.class')}
          <select class="mt-1.5 field" bind:value={() => selectedClass, setClass}>
            <option value="">{t('admin.allClasses')}</option>
            {#each classNames as value (value)}
              <option>{value}</option>
            {/each}
          </select>
        </label>
      {/if}

      {#if failure === null}
        <div class="flex flex-col gap-3">
          {#each visibleRows as user (user.id)}
            <article class="rounded-xl border border-line bg-panel p-4 text-panel-fg">
              <h3 class="font-semibold wrap-anywhere">{user.name} {user.lastname}</h3>
              <p class="text-sm leading-relaxed">
                {[
                  user.username,
                  `#${user.id}`,
                  'class' in user ? user.class : undefined,
                  'active' in user && !user.active ? t('admin.inactive') : undefined
                ]
                  .filter(Boolean)
                  .join(' · ')}
              </p>
              <div class="mt-3 flex flex-wrap items-start gap-2.5">
                <Button disabled={busy} onclick={(event) => edit(user, event)}>
                  {t('admin.edit')}
                </Button>
                <details class="group">
                  <summary
                    class="inline-flex min-h-11 list-none items-center gap-1 px-2 text-sm font-semibold after:content-['▾'] group-open:after:content-['▴'] [&::-webkit-details-marker]:hidden"
                  >
                    {t('admin.moreActions')}
                  </summary>
                  <div class="mt-1.5 flex flex-wrap gap-2">
                    <Button disabled={busy} onclick={(event) => ask(event, 'reset', user)}>
                      {t('admin.reset')}
                    </Button>
                    <Button
                      variant="danger"
                      disabled={busy}
                      onclick={(event) => ask(event, 'delete', user)}
                    >
                      {t('admin.delete')}
                    </Button>
                  </div>
                </details>
              </div>
            </article>
          {:else}
            <p class="py-8 text-center text-sm">{t('admin.empty')}</p>
          {/each}
        </div>

        {#if pageCount > 1}
          <nav
            class="mt-4 flex flex-wrap items-center gap-3 text-sm"
            aria-label={t('ui.pagination')}
          >
            <Button disabled={currentPage <= 1} onclick={() => changePage(currentPage - 1)}>
              {t('admin.previous')}
            </Button>
            <span>{currentPage} / {pageCount} · {rows.length}</span>
            <Button disabled={currentPage >= pageCount} onclick={() => changePage(currentPage + 1)}>
              {t('admin.next')}
            </Button>
          </nav>
        {/if}
      {/if}
    </section>

    <!-- On narrow screens the editor appears above the directory. -->
    <section
      bind:this={editorPanel}
      class={[card, 'scroll-mt-4 max-md:-order-1 md:sticky md:top-4']}
      hidden={!editorOpen}
      aria-labelledby="user-editor-title"
    >
      {#if confirming}
        <h2 id="user-editor-title" class="font-semibold">
          {confirming.user.name}
          {confirming.user.lastname}
        </h2>
        <ConfirmBox
          message={t(confirmMessage(confirming))}
          danger={confirming.action === 'delete'}
          {busy}
          onconfirm={confirmAction}
          oncancel={cancelEditor}
        />
      {:else}
        <h2 id="user-editor-title" class="mb-4 font-semibold">
          {t(editing ? 'admin.editUser' : 'admin.newUser')} ·
          {t(editorKind === 'student' ? 'admin.students' : 'admin.teachers')}
        </h2>
        <form onsubmit={save} novalidate>
          <fieldset class="min-w-0" disabled={busy || failure !== null}>
            <label class={label}>
              {t('admin.name')}
              <input
                class="mt-1.5 field"
                required
                maxlength={256}
                bind:this={nameField}
                bind:value={form.name}
              />
            </label>
            <label class={label}>
              {t('admin.lastname')}
              <input class="mt-1.5 field" required maxlength={256} bind:value={form.lastname} />
            </label>
            {#if !editing}
              <label class={label}>
                {t('admin.username')}
                <input
                  class="mt-1.5 field"
                  required
                  maxlength={25}
                  autocomplete="off"
                  bind:value={form.username}
                />
              </label>
            {:else if form.username}
              <p class="mb-3.5 text-sm opacity-80">{t('admin.username')}: {form.username}</p>
            {/if}
            {#if editorKind === 'student'}
              <label class={label}>
                {t('admin.class')}
                <input
                  class="mt-1.5 field"
                  required
                  maxlength={256}
                  list="known-classes"
                  bind:value={form.className}
                />
              </label>
              <datalist id="known-classes">
                {#each classNames as value (value)}<option {value}></option>{/each}
              </datalist>
            {/if}
            {#if editing && editorKind === 'teacher'}
              <label class="mb-3.5 flex items-center gap-2 text-sm">
                <input type="checkbox" class="accent-accent" bind:checked={form.active} />
                {t('admin.active')}
              </label>
            {/if}
            <div class="flex flex-wrap gap-2.5">
              <Button variant="primary" type="submit">
                {t(busy ? 'admin.busy' : 'admin.save')}
              </Button>
              <Button onclick={cancelEditor}>{t('admin.cancel')}</Button>
            </div>
          </fieldset>
        </form>
      {/if}
    </section>
  </div>
</main>
