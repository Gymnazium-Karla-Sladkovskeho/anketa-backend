<script lang="ts">
  import Workspace from '../Workspace.svelte';

  let { children } = $props();
</script>

<Workspace>{@render children()}</Workspace>
