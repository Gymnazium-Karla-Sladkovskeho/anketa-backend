<script lang="ts">
  import CircleAlertIcon from '@lucide/svelte/icons/circle-alert';
  import * as Alert from './alert';

  /** Error of a whole form; renders nothing without a text. */
  let { text }: { text?: string | null } = $props();
</script>

{#if text}
  <Alert.Root variant="destructive">
    <CircleAlertIcon />
    <Alert.Description>{text}</Alert.Description>
  </Alert.Root>
{/if}
