<script lang="ts">
  import { TemplateEditor } from '$lib/features/survey-editor';
  import { templatesApi } from '$lib/features/templates';

  let { data } = $props();
</script>

<TemplateEditor
  returnHref={data.global ? '/templates?tab=global' : '/templates'}
  onsave={(document) => templatesApi.create(document, data.global)}
/>
