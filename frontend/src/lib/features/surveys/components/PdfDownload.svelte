<script lang="ts">
  import DownloadIcon from '@lucide/svelte/icons/download';
  import { toast } from 'svelte-sonner';
  import { goto } from '$app/navigation';
  import { statusOf } from '$lib/core/api';
  import { ConfirmDialog, FormError } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import { Checkbox } from '$lib/core/ui/checkbox';
  import { Label } from '$lib/core/ui/label';
  import { downloadBlob } from '$lib/core/utils';
  import { m } from '$lib/paraglide/messages';
  import { surveysApi } from '../api/surveys.api';

  let { id, name }: { id: number; name: string } = $props();

  let busy = $state(false);
  let deleteAfterDownload = $state(false);
  let confirmOpen = $state(false);
  let error = $state<(() => string) | null>(null);

  /** File name without characters that operating systems reject. */
  const fileName = $derived(
    `${name.replace(/[<>:"/\\|?*\u0000-\u001f]/g, '_').slice(0, 100) || 'anketa'}.pdf`
  );

  function downloadError(status: number) {
    if (status === 404 || status === 501) return m.pdf_unavailable;
    if (status === 403) return m.pdf_owner_only;
    return m.pdf_failed;
  }

  async function download() {
    busy = true;
    error = null;
    try {
      const blob = await surveysApi.pdf(id);
      const isPdf = blob.type.split(';')[0].toLowerCase() === 'application/pdf';
      if (!isPdf || blob.size === 0) throw new Error('Expected a PDF response');
      downloadBlob(blob, fileName);
      toast.success(m.pdf_downloaded());
      confirmOpen = deleteAfterDownload;
    } catch (e) {
      error = downloadError(statusOf(e));
    } finally {
      busy = false;
    }
  }

  async function remove() {
    try {
      await surveysApi.remove(id);
    } catch {
      error = m.pdf_delete_failed;
      return;
    }
    toast.success(m.pdf_deleted());
    await goto('/surveys?tab=closed').catch(() => {});
  }
</script>

<div class="grid justify-items-start gap-4">
  <Label class="font-normal">
    <Checkbox bind:checked={deleteAfterDownload} disabled={busy} />
    {m.pdf_delete_option()}
  </Label>
  <Button disabled={busy} onclick={download}>
    <DownloadIcon />
    {busy ? m.pdf_busy() : m.pdf_download()}
  </Button>
  <FormError text={error?.()} />
</div>

<ConfirmDialog
  bind:open={confirmOpen}
  title={m.detail_delete()}
  description={m.pdf_delete_confirm()}
  confirmLabel={m.admin_delete()}
  onconfirm={remove}
/>
