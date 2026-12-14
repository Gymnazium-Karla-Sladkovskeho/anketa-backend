<script lang="ts">
  let {
    label,
    value = $bindable(''),
    class: className = ''
  }: { label: string; value?: string; class?: string } = $props();
</script>

<label class={['block max-w-md text-sm', className]}>
  {label}
  <input class="mt-2 field" type="search" bind:value />
</label>
