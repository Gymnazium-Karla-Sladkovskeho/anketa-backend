<script lang="ts">
  import { UsersPage } from '$lib/features/admin';

  let { data } = $props();
</script>

<UsersPage
  classes={data.classes}
  students={data.students}
  teachers={data.teachers}
  failure={data.failure}
/>
