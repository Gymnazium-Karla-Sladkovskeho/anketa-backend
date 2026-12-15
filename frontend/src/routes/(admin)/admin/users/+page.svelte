<script lang="ts">
  import { AdminUsersPage } from '$lib/features/admin';

  let { data } = $props();
</script>

<AdminUsersPage
  classes={data.classes}
  students={data.students}
  teachers={data.teachers}
  failure={data.failure}
/>
