<script lang="ts">
  import { session } from '$lib/features/auth';
  import { TemplatesPage } from '$lib/features/templates';

  let { data } = $props();
</script>

<TemplatesPage
  sources={data.sources}
  failure={data.failure}
  canEditGlobal={session.user?.role === 'admin'}
/>
