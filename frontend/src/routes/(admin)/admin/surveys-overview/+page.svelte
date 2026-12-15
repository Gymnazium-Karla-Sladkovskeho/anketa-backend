<script lang="ts">
  import { AdminOverviewPage } from '$lib/features/admin';

  let { data } = $props();
</script>

<AdminOverviewPage
  result={data.result}
  failure={data.failure}
  pageNumber={data.page}
  author={data.author}
  teachers={data.teachers}
  authorsFailure={data.authorsFailure}
/>
