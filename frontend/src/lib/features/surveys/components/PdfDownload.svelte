<script lang="ts">
  import { goto } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { surveysApi } from '../api/surveys.api';
  let { id, name }: { id: number; name: string } = $props();
  let busy = $state(false),
    downloaded = $state(false),
    offerDelete = $state(false),
    confirming = $state(false);
  let deleted = $state(false);
  let error = $state<MessageKey | null>(null);
  async function download() {
    if (busy) return;
    busy = true;
    error = null;
    downloaded = false;
    confirming = false;
    try {
      const blob = await surveysApi.pdf(id);
      if (blob.type.split(';')[0].toLowerCase() !== 'application/pdf' || blob.size === 0)
        throw new Error('Expected a PDF response');
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `${name.replace(/[<>:"/\\|?*\u0000-\u001f]/g, '_').slice(0, 100) || 'anketa'}.pdf`;
      document.body.append(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 60_000);
      downloaded = true;
      confirming = offerDelete;
    } catch (e) {
      error =
        e instanceof ApiError && e.status === 501
          ? 'pdf.unavailable'
          : e instanceof ApiError && e.status === 403
            ? 'pdf.ownerOnly'
            : 'pdf.failed';
    } finally {
      busy = false;
    }
  }
  async function remove() {
    if (busy || !downloaded) return;
    busy = true;
    error = null;
    try {
      await surveysApi.remove(id);
      confirming = false;
      deleted = true;
    } catch {
      error = 'pdf.deleteFailed';
    } finally {
      busy = false;
    }
    if (deleted) {
      try {
        await goto('/surveys', { invalidateAll: true });
      } catch {
        /* The deletion already succeeded. */
      }
    }
  }
</script>

<div class="pdf-actions">
  {#if deleted}<p class="feedback" role="status">{t('pdf.deleted')}</p>
    <a class="ui-action ui-action--secondary" href="/surveys">{t('filling.back')}</a>{:else}
    <label>
      <input type="checkbox" bind:checked={offerDelete} disabled={busy} />
      {t('pdf.deleteOption')}
    </label>
    <button class="ui-action ui-action--primary" disabled={busy} onclick={download}>
      {t(busy ? 'pdf.busy' : 'pdf.download')}
    </button>
    {#if downloaded}<p class="feedback" role="status">{t('pdf.downloaded')}</p>{/if}
    {#if error}<p role="alert">{t(error)}</p>{/if}
    {#if confirming}<div class="confirm">
        <p>{t('pdf.deleteConfirm')}</p>
        <button class="ui-action ui-action--danger" disabled={busy} onclick={remove}>
          {t('admin.confirm')}
        </button><button
          class="ui-action ui-action--secondary"
          disabled={busy}
          onclick={() => (confirming = false)}
        >
          {t('admin.cancel')}
        </button>
      </div>{/if}
  {/if}
</div>

<style>
  .pdf-actions {
    padding: 1rem;
    border: 1px solid var(--row-border);
    border-radius: 0.75rem;
    margin-top: 1.5rem;
  }
  label {
    display: block;
    font-size: 0.875rem;
    margin-bottom: 1rem;
  }
  button {
    padding: 0.75rem 1rem;
    background: #355e76;
    color: white;
    border-radius: 0.65rem;
    margin: 0 0.5rem 0.5rem 0;
    font-size: 0.875rem;
  }
  button:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }
  p {
    margin: 0.75rem 0;
    font-size: 0.875rem;
    line-height: 1.7;
  }
  .confirm {
    border-top: 1px solid var(--row-border);
    margin-top: 1rem;
  }
</style>
