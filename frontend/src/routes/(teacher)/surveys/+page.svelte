<script lang="ts">
  import { SurveysPage } from '$lib/features/surveys';

  let { data } = $props();
</script>

<SurveysPage polls={data.polls} failure={data.failure} />
