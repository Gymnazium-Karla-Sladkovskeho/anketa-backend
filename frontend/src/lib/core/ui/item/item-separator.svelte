<script lang="ts">
  import { Separator } from '$lib/core/ui/separator/index.js';
  import { cn } from '$lib/core/utils/cn.js';
  import type { ComponentProps } from 'svelte';

  let {
    ref = $bindable(null),
    class: className,
    ...restProps
  }: ComponentProps<typeof Separator> = $props();
</script>

<Separator
  bind:ref
  data-slot="item-separator"
  orientation="horizontal"
  class={cn('my-2', className)}
  {...restProps}
/>
