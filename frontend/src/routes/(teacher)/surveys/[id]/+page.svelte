<script lang="ts">
  import { LoadError } from '$lib/core/ui';
  import { SurveyDetailPage } from '$lib/features/surveys';

  let { data } = $props();
</script>

{#if data.failure !== null}
  <LoadError record status={data.failure} />
{:else}
  {#key data.poll.id}<SurveyDetailPage poll={data.poll} />{/key}
{/if}
