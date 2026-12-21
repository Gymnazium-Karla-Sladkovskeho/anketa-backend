<script lang="ts">
  import type { Snippet } from 'svelte';
  import ArrowLeftIcon from '@lucide/svelte/icons/arrow-left';
  import { Button } from './button';

  let {
    title,
    hint,
    back,
    actions
  }: {
    title: string;
    hint?: string;
    back?: { href: string; label: string };
    actions?: Snippet;
  } = $props();
</script>

<svelte:head><title>{title} · Anketa GYKAS</title></svelte:head>

{#if back}
  <Button variant="ghost" href={back.href} class="mb-2 -ml-3.5">
    <ArrowLeftIcon />
    {back.label}
  </Button>
{/if}
<div class="mb-6 flex flex-wrap items-end justify-between gap-4">
  <div class="min-w-0">
    <h1 class="text-2xl font-semibold tracking-tight wrap-anywhere sm:text-3xl">{title}</h1>
    {#if hint}<p class="mt-1.5 text-muted-foreground">{hint}</p>{/if}
  </div>
  {#if actions}
    <div class="flex flex-wrap gap-2 max-sm:w-full max-sm:*:flex-1">{@render actions()}</div>
  {/if}
</div>
