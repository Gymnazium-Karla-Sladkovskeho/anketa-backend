<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import { confirmFocus } from '../utils/focus';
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
</script>

<!-- Start on the safe choice; when the box goes away, the action returns focus to its opener. -->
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
