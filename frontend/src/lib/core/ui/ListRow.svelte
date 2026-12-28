<script lang="ts">
  import type { Snippet } from 'svelte';
  import * as Item from './item';

  /** One card of a list: title and details on the left, actions on the right. */
  let {
    title,
    href,
    description,
    badge,
    actions
  }: {
    title: string;
    href?: string;
    description?: string;
    badge?: Snippet;
    actions: Snippet;
  } = $props();
</script>

<li>
  <Item.Root variant="outline" class="flex-nowrap bg-card">
    <Item.Content class="min-w-0">
      <Item.Title class="line-clamp-none text-base wrap-anywhere">
        {#if href}
          <a
            class="rounded-sm outline-none hover:underline focus-visible:ring-3 focus-visible:ring-ring/50"
            {href}
          >
            {title}
          </a>
        {:else}{title}{/if}
      </Item.Title>
      {#if description}
        <div class="flex flex-wrap items-center gap-x-2.5 gap-y-1">
          <Item.Description class="line-clamp-none">{description}</Item.Description>
          {@render badge?.()}
        </div>
      {/if}
    </Item.Content>
    <Item.Actions>{@render actions()}</Item.Actions>
  </Item.Root>
</li>
