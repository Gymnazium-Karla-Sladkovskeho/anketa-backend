<script lang="ts">
  import { invalidateAll } from '$app/navigation';
  import { m } from '$lib/paraglide/messages';
  import { Button } from './button';
  import * as Empty from './empty';

  /**
   * One way to report a failed load on every screen. `status` is the HTTP status (0 when the
   * request never got an answer). Retrying reruns the page loaders. Pages of a single record
   * set `record`, as there a 404 means that the record is gone.
   */
  let { status, record = false }: { status: number; record?: boolean } = $props();

  // Neither a missing record nor a route the backend does not offer yet is worth retrying.
  const unavailable = $derived(status === 404 || status === 501);
  let retrying = $state(false);

  async function retry() {
    retrying = true;
    await invalidateAll().catch(() => {});
    retrying = false;
  }
</script>

<Empty.Root class="border border-solid bg-card" role={unavailable ? 'status' : 'alert'}>
  <Empty.Description>
    {#if unavailable}
      {record && status === 404 ? m.load_not_found() : m.load_unavailable()}
    {:else if status === 403}
      {m.load_forbidden()}
    {:else}
      {m.load_failed()}
    {/if}
  </Empty.Description>
  {#if !unavailable && status !== 403}
    <Button variant="outline" disabled={retrying} onclick={retry}>{m.load_retry()}</Button>
  {/if}
</Empty.Root>
