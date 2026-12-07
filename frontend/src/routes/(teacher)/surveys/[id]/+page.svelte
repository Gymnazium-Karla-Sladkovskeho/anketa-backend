<script lang="ts">
    import { SurveyDetailPage } from '$lib/features/surveys';
    let { data } = $props();
</script>
{#key data.poll?.id}<SurveyDetailPage poll={data.poll} />{/key}
