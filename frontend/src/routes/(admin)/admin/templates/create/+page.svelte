<script lang="ts">
  import { DocumentEditor } from '$lib/features/survey-editor';
  import { templatesApi } from '$lib/features/templates';
</script>

<DocumentEditor
  mode="template"
  returnHref="/admin/templates"
  onsave={(document) => templatesApi.create(document, true)}
/>
