<script lang="ts">
  import { StudentGroupsPage } from '$lib/features/student-groups';

  let { data } = $props();
</script>

<StudentGroupsPage groups={data.groups} failure={data.failure} />
