<script lang="ts">
  import { OverviewPage } from '$lib/features/admin';

  let { data } = $props();
</script>

<OverviewPage
  result={data.result}
  failure={data.failure}
  pageNumber={data.page}
  author={data.author}
  teachers={data.teachers}
  authorsFailure={data.authorsFailure}
/>
