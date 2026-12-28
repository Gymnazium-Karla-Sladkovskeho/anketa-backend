<script lang="ts">
  import { LoadError } from '$lib/core/ui';
  import { GroupEditor, groupsApi } from '$lib/features/student-groups';

  let { data } = $props();
</script>

{#if data.failure !== null}
  <LoadError record status={data.failure} />
{:else}
  {@const { id } = data.group}
  {#key id}
    <GroupEditor
      {...data.directory}
      group={data.group}
      onsave={(value) => groupsApi.update(id, value)}
    />
  {/key}
{/if}
