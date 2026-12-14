<script lang="ts">
  import type { Snippet } from 'svelte';

  let { id, children }: { id?: string; children: Snippet } = $props();
</script>

<p {id} class="my-2 rounded-md bg-danger px-3 py-2 text-sm leading-normal text-danger-fg">
  {@render children()}
</p>
