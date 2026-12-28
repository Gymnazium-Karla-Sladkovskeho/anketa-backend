<script lang="ts">
  import { LoadError } from '$lib/core/ui';
  import { GroupEditor, groupsApi } from '$lib/features/student-groups';

  let { data } = $props();
</script>

{#if data.failure !== null}
  <LoadError status={data.failure} />
{:else}
  <GroupEditor {...data.directory} onsave={groupsApi.create} />
{/if}
