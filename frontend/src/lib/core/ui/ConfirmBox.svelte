<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import Button from './Button.svelte';

  let {
    message,
    confirmLabel = t('admin.confirm'),
    danger = true,
    busy = false,
    onconfirm,
    oncancel
  }: {
    message: string;
    confirmLabel?: string;
    danger?: boolean;
    busy?: boolean;
    onconfirm: () => void;
    oncancel: () => void;
  } = $props();

  /** Starts on the safe choice and returns focus to the opener when the box is removed. */
  function confirmFocus(node: HTMLElement) {
    const opener = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    const focusCancel = () => {
      if (node.isConnected) node.querySelector<HTMLElement>('[data-cancel]')?.focus();
    };
    focusCancel();
    // The action can run before the confirmation buttons are mounted.
    queueMicrotask(focusCancel);
    return {
      destroy() {
        setTimeout(() => {
          if (document.activeElement === document.body && opener?.isConnected) opener.focus();
        });
      }
    };
  }
</script>

<div
  use:confirmFocus
  class="mt-4 rounded-xl border border-line p-4"
  role="group"
  aria-label={t('admin.confirm')}
>
  <p class="text-sm leading-relaxed">{message}</p>
  <div class="mt-3 flex flex-wrap gap-2">
    <Button variant={danger ? 'danger' : 'primary'} disabled={busy} onclick={onconfirm}>
      {confirmLabel}
    </Button>
    <Button data-cancel disabled={busy} onclick={oncancel}>{t('admin.cancel')}</Button>
  </div>
</div>
