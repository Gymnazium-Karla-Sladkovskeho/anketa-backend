// Public API of the 'templates' feature. Other code imports only from here.

export { templatesApi } from './api/templates.api';
export { getTemplateSources } from './api/templates.api';
export type { TemplateSource } from './api/templates.api';
export { default as TemplatesPage } from './components/TemplatesPage.svelte';
