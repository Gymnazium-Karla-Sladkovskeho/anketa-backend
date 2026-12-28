<script lang="ts">
  import { m } from '$lib/paraglide/messages';
  import * as AlertDialog from './alert-dialog';

  /** Asks before an action, waits for it to finish and closes. `onconfirm` reports its own errors. */
  let {
    open = $bindable(),
    title,
    description,
    confirmLabel,
    danger = true,
    onconfirm
  }: {
    open: boolean;
    title: string;
    description: string;
    confirmLabel: string;
    danger?: boolean;
    onconfirm: () => Promise<void>;
  } = $props();

  let busy = $state(false);

  async function confirm() {
    busy = true;
    try {
      await onconfirm();
    } finally {
      busy = false;
      open = false;
    }
  }
</script>

<!-- Escape must not look like a cancellation while the action is still running. -->
<AlertDialog.Root bind:open={() => open, (value) => !busy && (open = value)}>
  <AlertDialog.Content>
    <AlertDialog.Header>
      <AlertDialog.Title class="wrap-anywhere">{title}</AlertDialog.Title>
      <AlertDialog.Description>{description}</AlertDialog.Description>
    </AlertDialog.Header>
    <AlertDialog.Footer>
      <AlertDialog.Cancel disabled={busy}>{m.admin_cancel()}</AlertDialog.Cancel>
      <AlertDialog.Action
        variant={danger ? 'destructive' : 'default'}
        disabled={busy}
        onclick={confirm}
      >
        {confirmLabel}
      </AlertDialog.Action>
    </AlertDialog.Footer>
  </AlertDialog.Content>
</AlertDialog.Root>
