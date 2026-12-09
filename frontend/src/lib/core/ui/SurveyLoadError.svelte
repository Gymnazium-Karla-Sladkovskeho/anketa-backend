<script lang="ts">
  import { invalidateAll } from '$app/navigation';
  import { t } from '$lib/core/i18n/index.svelte';
  let { status }: { status: number } = $props();
  let retrying = $state(false);
  async function retry() {
    retrying = true;
    try {
      await invalidateAll();
    } finally {
      retrying = false;
    }
  }
</script>

<div class="notice">
  {#if status === 404 || status === 501}
    <p role="status">{t('surveys.unavailable')}</p>
  {:else if status === 401}
    <p role="alert">{t('editor.expired')}</p>
    <a href="/login">{t('login.submit')}</a>
  {:else if status === 403}
    <p role="alert">{t('surveys.forbidden')}</p>
  {:else}
    <p role="alert">{t('surveys.loadFailed')}</p>
    <button onclick={retry} disabled={retrying}>{t('surveys.retry')}</button>
  {/if}
</div>

<style>
  .notice {
    padding: 1.25rem;
    border: 1px solid var(--row-border);
    border-radius: 0.75rem;
    background: var(--surface);
  }
  p {
    line-height: 1.5;
  }
  a,
  button {
    display: inline-flex;
    align-items: center;
    min-height: 44px;
    margin-top: 0.5rem;
    text-decoration: underline;
    text-underline-offset: 0.2em;
  }
</style>
