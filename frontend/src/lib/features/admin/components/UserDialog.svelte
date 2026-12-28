<script lang="ts">
  import type { GeneratedCredentials } from '$lib/core/api/contracts';
  import * as Dialog from '$lib/core/ui/dialog';
  import { m } from '$lib/paraglide/messages';
  import type { User, UserKind } from '../model/user';
  import UserForm from './UserForm.svelte';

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

  let saving = $state(false);
  const createTitle = $derived(kind === 'student' ? m.admin_new_student() : m.admin_new_teacher());
</script>

<!-- The dialog cannot be closed while a save is running. -->
<Dialog.Root bind:open={() => open, (value) => !saving && (open = value)}>
  <Dialog.Content>
    <Dialog.Header>
      <Dialog.Title>{user ? m.admin_edit_user() : createTitle}</Dialog.Title>
    </Dialog.Header>
    <UserForm bind:saving {kind} {user} {classes} onclose={() => (open = false)} {oncreated} />
  </Dialog.Content>
</Dialog.Root>
