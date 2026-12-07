<script lang="ts">
    import { TemplatesPage } from '$lib/features/templates';
    let { data } = $props();
</script>

<TemplatesPage sources={data.sources} failed={data.failed} />
