<script lang="ts">
  import type { Snippet } from 'svelte';

  let { title, hint, actions }: { title: string; hint?: string; actions?: Snippet } = $props();
</script>

<div class="mb-5 flex flex-col gap-4 sm:flex-row sm:flex-wrap sm:items-center sm:justify-between">
  <h1 class="text-[1.7rem] leading-tight font-semibold tracking-tight sm:text-[2rem]">{title}</h1>
  {#if actions}<div class="flex flex-col sm:block">{@render actions()}</div>{/if}
</div>
{#if hint}<p class="mb-4 text-sm leading-relaxed opacity-80">{hint}</p>{/if}
