<script lang="ts">
  import { toast } from 'svelte-sonner';
  import { invalidateAll } from '$app/navigation';
  import { statusOf } from '$lib/core/api';
  import type { GeneratedCredentials } from '$lib/core/api/contracts';
  import { FormError } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as Dialog from '$lib/core/ui/dialog';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import { Switch } from '$lib/core/ui/switch';
  import { focusFirstInvalid } from '$lib/core/utils';
  import { usersApi } from '$lib/features/users';
  import { m } from '$lib/paraglide/messages';
  import type { User, UserKind } from '../model/user';

  /** Creates a user, or edits `user` when it is given. */
  let {
    open = $bindable(),
    kind,
    user,
    classes,
    oncreated
  }: {
    open: boolean;
    kind: UserKind;
    user?: User;
    classes: string[];
    oncreated: (credentials: GeneratedCredentials) => void;
  } = $props();

  let fields = $state({ name: '', lastname: '', username: '', className: '', active: true });
  let showErrors = $state(false);
  let saving = $state(false);
  let error = $state<(() => string) | null>(null);
  let form = $state<HTMLFormElement>();

  // Fill the form every time the dialog opens.
  $effect(() => {
    if (!open) return;
    fields = {
      name: user?.name ?? '',
      lastname: user?.lastname ?? '',
      username: user?.username ?? '',
      className: user && 'class' in user ? user.class : '',
      active: user && 'active' in user ? user.active : true
    };
    showErrors = false;
    error = null;
  });

  const createTitle = $derived(kind === 'student' ? m.admin_new_student() : m.admin_new_teacher());
  const className = $derived(fields.className.trim());
  const invalid = $derived({
    name: !fields.name.trim(),
    lastname: !fields.lastname.trim(),
    username: !user && !fields.username.trim(),
    // The backend splits class filters on commas, so a comma would break that class.
    className: kind === 'student' && (!className || className.includes(','))
  });

  async function save(): Promise<GeneratedCredentials | void> {
    const person = { name: fields.name.trim(), lastname: fields.lastname.trim() };
    const username = fields.username.trim();
    if (kind === 'student') {
      const value = { ...person, class: className };
      if (user) await usersApi.updateStudent(user.id, value);
      else return usersApi.createStudent({ ...value, username });
    } else if (user) {
      await usersApi.updateTeacher(user.id, { ...person, active: fields.active });
    } else {
      return usersApi.createTeacher({ ...person, username });
    }
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (saving || !form) return;
    showErrors = true;
    error = null;
    if (Object.values(invalid).some(Boolean)) return focusFirstInvalid(form);

    saving = true;
    try {
      const credentials = await save();
      open = false;
      if (credentials) oncreated(credentials);
      else toast.success(m.admin_saved());
      await invalidateAll();
    } catch (e) {
      // 400 on create usually means the username is taken.
      error = statusOf(e) === 400 && !user ? m.admin_user_create_rejected : m.admin_action_failed;
    } finally {
      saving = false;
    }
  }
</script>

{#snippet textField(
  key: 'name' | 'lastname' | 'username' | 'className',
  label: string,
  attributes: { maxlength: number; list?: string; autocomplete?: 'off' }
)}
  {@const hasError = showErrors && invalid[key]}
  <Field.Field data-invalid={hasError}>
    <Field.Label for={`user-${key}`}>{label}</Field.Label>
    <Input
      id={`user-${key}`}
      required
      {...attributes}
      bind:value={fields[key]}
      aria-invalid={hasError}
      aria-describedby={hasError ? `user-${key}-error` : undefined}
    />
    {#if hasError}
      <Field.Error id={`user-${key}-error`}>
        {fields[key].includes(',') ? m.admin_class_hint() : m.ui_required_field()}
      </Field.Error>
    {/if}
  </Field.Field>
{/snippet}

<!-- The dialog cannot be closed while a save is running. -->
<Dialog.Root bind:open={() => open, (value) => !saving && (open = value)}>
  <Dialog.Content>
    <Dialog.Header>
      <Dialog.Title>{user ? m.admin_edit_user() : createTitle}</Dialog.Title>
    </Dialog.Header>
    <form bind:this={form} onsubmit={submit} novalidate aria-busy={saving}>
      <Field.Group class="gap-5">
        {@render textField('name', m.admin_name(), { maxlength: 256 })}
        {@render textField('lastname', m.admin_lastname(), { maxlength: 256 })}
        {#if !user}
          {@render textField('username', m.admin_username(), {
            maxlength: 25,
            autocomplete: 'off'
          })}
        {/if}
        {#if kind === 'student'}
          {@render textField('className', m.admin_class(), { maxlength: 256, list: 'classes' })}
          <datalist id="classes">
            {#each classes as value (value)}<option {value}></option>{/each}
          </datalist>
        {:else if user}
          <Field.Field orientation="horizontal">
            <Switch id="user-active" bind:checked={fields.active} />
            <Field.Label for="user-active">{m.admin_active()}</Field.Label>
          </Field.Field>
        {/if}
        <FormError text={error?.()} />
        <Dialog.Footer>
          <Button variant="outline" disabled={saving} onclick={() => (open = false)}>
            {m.admin_cancel()}
          </Button>
          <Button type="submit" disabled={saving}>
            {saving ? m.editor_saving() : m.admin_save()}
          </Button>
        </Dialog.Footer>
      </Field.Group>
    </form>
  </Dialog.Content>
</Dialog.Root>
