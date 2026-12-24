<script lang="ts">
  import { untrack } from 'svelte';
  import XIcon from '@lucide/svelte/icons/x';
  import { SvelteSet } from 'svelte/reactivity';
  import { toast } from 'svelte-sonner';
  import { goto } from '$app/navigation';
  import { statusOf } from '$lib/core/api';
  import type { Student, StudentList, StudentListInput } from '$lib/core/api/contracts';
  import { FormError, PageHeader, SearchField } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as Card from '$lib/core/ui/card';
  import { Checkbox } from '$lib/core/ui/checkbox';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import { Label } from '$lib/core/ui/label';
  import * as NativeSelect from '$lib/core/ui/native-select';
  import { focusFirstInvalid, guardUnsaved } from '$lib/core/utils';
  import { m } from '$lib/paraglide/messages';
  import { filterStudents, mergeStudents } from '../model/students';

  /** Creates a list, or edits `group` when it is given. */
  let {
    group = null,
    classes,
    students,
    onsave
  }: {
    group?: StudentList | null;
    classes: string[];
    students: Student[];
    onsave: (value: StudentListInput) => Promise<unknown>;
  } = $props();

  let name = $state(untrack(() => group?.name ?? ''));
  const selected = new SvelteSet(untrack(() => group?.students.map((student) => student.id) ?? []));
  let search = $state('');
  let className = $state('');

  const roster = $derived(mergeStudents(students, group?.students ?? []));
  const visible = $derived(filterStudents(roster, search, className));
  const members = $derived(roster.filter((student) => selected.has(student.id)));
  const allVisibleSelected = $derived(
    visible.length > 0 && visible.every((student) => selected.has(student.id))
  );
  const someVisibleSelected = $derived(visible.some((student) => selected.has(student.id)));

  const snapshot = $derived(JSON.stringify([name.trim(), [...selected].sort((a, b) => a - b)]));
  const baseline = untrack(() => snapshot);

  let nameMissing = $state(false);
  let saving = $state(false);
  let saved = $state(false);
  let error = $state<(() => string) | null>(null);
  let form: HTMLFormElement;

  guardUnsaved(() => snapshot !== baseline && !saved);

  function select(items: Student[], checked: boolean) {
    for (const { id } of items) {
      if (checked) selected.add(id);
      else selected.delete(id);
    }
  }

  function saveError(status: number) {
    if (status === 401) return m.editor_expired;
    // The name is taken, or the list was deleted meanwhile.
    if (status === 400) return m.groups_save_rejected;
    return m.groups_save_failed;
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (saving || saved) return;
    error = null;
    nameMissing = !name.trim();
    if (nameMissing) return focusFirstInvalid(form);

    saving = true;
    try {
      await onsave({ name: name.trim(), students: [...selected] });
      saved = true;
    } catch (e) {
      error = saveError(statusOf(e));
      return;
    } finally {
      saving = false;
    }
    toast.success(m.groups_saved());
    await goto('/student-groups').catch(() => {});
  }
</script>

<PageHeader
  title={group ? m.groups_edit() : m.groups_new()}
  back={{ href: '/student-groups', label: m.groups_back() }}
/>

<form bind:this={form} onsubmit={submit} novalidate aria-busy={saving}>
  <fieldset class="grid min-w-0 gap-4" disabled={saving || saved}>
    <Card.Root>
      <Card.Content>
        <Field.Field data-invalid={nameMissing}>
          <Field.Label for="group-name">{m.groups_name()}</Field.Label>
          <Input
            id="group-name"
            required
            bind:value={name}
            aria-invalid={nameMissing}
            aria-describedby={nameMissing ? 'group-name-error' : undefined}
          />
          {#if nameMissing}<Field.Error id="group-name-error">
              {m.groups_name_required()}
            </Field.Error>{/if}
        </Field.Field>
      </Card.Content>
    </Card.Root>

    <div class="grid items-start gap-4 lg:grid-cols-[1.5fr_1fr]">
      <Card.Root class="gap-0 py-0">
        <div class="flex flex-wrap gap-3 border-b p-4">
          <SearchField
            class="min-w-40 flex-1"
            label={m.groups_search_students()}
            bind:value={search}
          />
          <NativeSelect.Root bind:value={className} aria-label={m.groups_class()}>
            <NativeSelect.Option value="">{m.groups_all_classes()}</NativeSelect.Option>
            {#each classes as value (value)}
              <NativeSelect.Option {value}>{value}</NativeSelect.Option>
            {/each}
          </NativeSelect.Root>
        </div>
        {#if visible.length > 0}
          <Label class="min-h-11 cursor-pointer border-b bg-muted px-4">
            <Checkbox
              checked={allVisibleSelected}
              indeterminate={someVisibleSelected && !allVisibleSelected}
              onCheckedChange={(checked) => select(visible, checked)}
            />
            {m.groups_select_visible({ count: visible.length })}
          </Label>
        {/if}
        <ul class="max-h-96 divide-y overflow-y-auto" aria-label={m.groups_available_students()}>
          {#each visible as student (student.id)}
            <li>
              <Label class="min-h-11 cursor-pointer px-4 font-normal hover:bg-muted">
                <Checkbox
                  checked={selected.has(student.id)}
                  onCheckedChange={(checked) => select([student], checked)}
                />
                <span class="min-w-0 flex-1 wrap-anywhere">
                  {student.lastname}
                  {student.name}
                  <span class="text-muted-foreground">· {student.username}</span>
                </span>
                <span class="text-muted-foreground">{student.class}</span>
              </Label>
            </li>
          {:else}
            <li class="p-8 text-center text-sm text-muted-foreground">{m.groups_no_students()}</li>
          {/each}
        </ul>
      </Card.Root>

      <Card.Root size="sm">
        <Card.Header>
          <Card.Title aria-live="polite">{m.groups_members()} ({members.length})</Card.Title>
        </Card.Header>
        <Card.Content class="flex-row flex-wrap gap-2">
          {#each members as student (student.id)}
            <span
              class="inline-flex items-center gap-1 rounded-md bg-secondary pl-2.5 text-secondary-foreground"
            >
              {student.name}
              {student.lastname}
              <Button
                variant="ghost"
                size="icon-sm"
                aria-label={`${m.groups_remove_student()}: ${student.name} ${student.lastname}`}
                onclick={() => selected.delete(student.id)}
              >
                <XIcon />
              </Button>
            </span>
          {:else}
            <p class="text-muted-foreground">{m.groups_none_selected()}</p>
          {/each}
        </Card.Content>
      </Card.Root>
    </div>

    <FormError text={error?.()} />
    <Button type="submit" class="justify-self-end max-sm:w-full">
      {saving ? m.editor_saving() : m.groups_save()}
    </Button>
  </fieldset>
</form>
