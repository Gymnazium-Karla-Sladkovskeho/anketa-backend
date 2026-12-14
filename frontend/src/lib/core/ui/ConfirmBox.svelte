<script lang="ts">
  import { onMount } from 'svelte';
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

  let box: HTMLElement;

  // Start on the safe choice, so a stray Enter cannot confirm a deletion; when the box goes
  // away, give focus back to whatever opened it.
  onMount(() => {
    const opener = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    box.querySelector<HTMLElement>('[data-cancel]')?.focus();
    return () => {
      setTimeout(() => {
        if (document.activeElement === document.body && opener?.isConnected) opener.focus();
      });
    };
  });
</script>

<div
  bind:this={box}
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
