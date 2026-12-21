<script lang="ts">
  import { Input } from './input';

  let {
    label,
    value = $bindable(''),
    class: className
  }: { label: string; value?: string; class?: string } = $props();
</script>

<Input type="search" class={className} placeholder={label} aria-label={label} bind:value />
