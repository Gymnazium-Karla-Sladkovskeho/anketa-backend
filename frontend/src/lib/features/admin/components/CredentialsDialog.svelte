<script lang="ts">
  import type { GeneratedCredentials } from '$lib/core/api/contracts';
  import { Button } from '$lib/core/ui/button';
  import * as Dialog from '$lib/core/ui/dialog';
  import { m } from '$lib/paraglide/messages';

  /** Shows a generated password once. A click outside must not lose it. */
  let { credentials = $bindable() }: { credentials: GeneratedCredentials | null } = $props();
</script>

<Dialog.Root bind:open={() => credentials !== null, (open) => !open && (credentials = null)}>
  <Dialog.Content
    showCloseButton={false}
    escapeKeydownBehavior="ignore"
    interactOutsideBehavior="ignore"
  >
    <Dialog.Header>
      <Dialog.Title>{m.admin_credentials()}</Dialog.Title>
      <Dialog.Description>{m.admin_credentials_hint()}</Dialog.Description>
    </Dialog.Header>
    <dl class="grid grid-cols-[auto_1fr] gap-x-4 gap-y-2 rounded-lg border p-4">
      <dt class="text-muted-foreground">{m.admin_username()}</dt>
      <dd class="font-mono wrap-anywhere select-all">{credentials?.username}</dd>
      <dt class="text-muted-foreground">{m.admin_password()}</dt>
      <dd class="font-mono wrap-anywhere select-all">{credentials?.password}</dd>
    </dl>
    <Dialog.Footer>
      <Button onclick={() => (credentials = null)}>{m.admin_dismiss()}</Button>
    </Dialog.Footer>
  </Dialog.Content>
</Dialog.Root>
