<script lang="ts">
  import { AdminTemplatesPage } from '$lib/features/admin';

  let { data } = $props();
</script>

<AdminTemplatesPage templates={data.templates} failure={data.failure} />
