<script lang="ts">
  import { invalidateAll } from '$app/navigation';
  import { t } from '$lib/core/i18n/index.svelte';
  import Button from './Button.svelte';

  /**
   * One way to report a failed load on every screen. `status` is the HTTP status (0 when the
   * request never got an answer). Retrying reruns the page loaders unless `onretry` is given,
   * e.g. for screens that load in onMount.
   */
  let {
    status,
    onretry = invalidateAll,
    class: className = ''
  }: { status: number; onretry?: () => unknown; class?: string } = $props();

  let retrying = $state(false);

  async function retry() {
    retrying = true;
    try {
      await onretry();
    } finally {
      retrying = false;
    }
  }
</script>

<div class={['rounded-xl border border-line bg-surface p-5 leading-normal', className]}>
  {#if status === 404 || status === 501}
    <!-- The backend does not offer this route yet; retrying would not help. -->
    <p role="status">{t('load.unavailable')}</p>
  {:else if status === 403}
    <p role="alert">{t('load.forbidden')}</p>
  {:else}
    <p role="alert">{t('load.failed')}</p>
    <Button class="mt-3" aria-disabled={retrying} onclick={retry}>{t('load.retry')}</Button>
  {/if}
</div>
