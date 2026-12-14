<script lang="ts">
  import { goto } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { Button, ConfirmBox, Notice } from '$lib/core/ui';
  import { surveysApi } from '../api/surveys.api';

  let { id, name }: { id: number; name: string } = $props();

  let busy = $state(false);
  let downloaded = $state(false);
  let deleteAfterDownload = $state(false);
  let confirming = $state(false);
  let deleted = $state(false);
  let error = $state<MessageKey | null>(null);

  /** File name without characters that operating systems reject. */
  const fileName = () =>
    `${name.replace(/[<>:"/\\|?*\u0000-\u001f]/g, '_').slice(0, 100) || 'anketa'}.pdf`;

  function saveBlob(blob: Blob) {
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName();
    document.body.append(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
  }

  async function download() {
    if (busy) return;
    busy = true;
    error = null;
    downloaded = false;
    confirming = false;
    try {
      const blob = await surveysApi.pdf(id);
      const isPdf = blob.type.split(';')[0].toLowerCase() === 'application/pdf';
      if (!isPdf || blob.size === 0) throw new Error('Expected a PDF response');
      saveBlob(blob);
      downloaded = true;
      confirming = deleteAfterDownload;
    } catch (e) {
      const status = e instanceof ApiError ? e.status : 0;
      error = status === 501 ? 'pdf.unavailable' : status === 403 ? 'pdf.ownerOnly' : 'pdf.failed';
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
    if (deleted) await goto('/surveys', { invalidateAll: true }).catch(() => {});
  }
</script>

<div class="mt-6 rounded-xl border border-line p-4">
  {#if deleted}
    <Notice tone="success" focus>{t('pdf.deleted')}</Notice>
    <Button href="/surveys">{t('filling.back')}</Button>
  {:else}
    <label class="mb-4 flex items-center gap-2 text-sm">
      <input type="checkbox" bind:checked={deleteAfterDownload} disabled={busy} />
      {t('pdf.deleteOption')}
    </label>
    <Button variant="primary" disabled={busy} onclick={download}>
      {t(busy ? 'pdf.busy' : 'pdf.download')}
    </Button>
    {#if downloaded}<Notice tone="success" focus={!confirming}>{t('pdf.downloaded')}</Notice>{/if}
    {#if error}<Notice tone="error" focus>{t(error)}</Notice>{/if}
    {#if confirming}
      <ConfirmBox
        message={t('pdf.deleteConfirm')}
        {busy}
        onconfirm={remove}
        oncancel={() => (confirming = false)}
      />
    {/if}
  {/if}
</div>
