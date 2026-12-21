<script lang="ts">
  import { m } from '$lib/paraglide/messages';
  import { Button } from './button';

  let {
    page,
    pageCount,
    onchange
  }: { page: number; pageCount: number; onchange: (page: number) => void } = $props();
</script>

{#if pageCount > 1}
  <nav class="mt-4 flex items-center justify-center gap-3 text-sm" aria-label={m.ui_pagination()}>
    <Button variant="outline" disabled={page <= 1} onclick={() => onchange(page - 1)}>
      {m.admin_previous()}
    </Button>
    <span aria-live="polite">{page} / {pageCount}</span>
    <Button variant="outline" disabled={page >= pageCount} onclick={() => onchange(page + 1)}>
      {m.admin_next()}
    </Button>
  </nav>
{/if}
