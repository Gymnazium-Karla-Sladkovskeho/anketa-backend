<script lang="ts">
  import * as Empty from './empty';

  let { text }: { text: string } = $props();
</script>

<Empty.Root class="border border-solid bg-card">
  <Empty.Description>{text}</Empty.Description>
</Empty.Root>
