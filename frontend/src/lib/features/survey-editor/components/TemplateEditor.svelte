<script lang="ts">
  import { untrack } from 'svelte';
  import { toast } from 'svelte-sonner';
  import { goto } from '$app/navigation';
  import { statusOf } from '$lib/core/api';
  import type { Template, TemplateInput } from '$lib/core/api/contracts';
  import { FormError, PageHeader } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import { focusFirstInvalid, guardUnsaved } from '$lib/core/utils';
  import { m } from '$lib/paraglide/messages';
  import { DocumentDraft } from '../model/draft.svelte';
  import { templateSaveError } from '../model/save-error';
  import DocumentFields from './DocumentFields.svelte';

  let {
    initial = null,
    returnHref,
    onsave
  }: {
    initial?: Template | null;
    returnHref: string;
    onsave: (document: TemplateInput) => Promise<unknown>;
  } = $props();

  const draft = new DocumentDraft(untrack(() => initial));
  let saving = $state(false);
  let saved = $state(false);
  let error = $state<(() => string) | null>(null);
  let form: HTMLFormElement;

  guardUnsaved(() => draft.dirty && !saved);

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (saving || saved) return;
    error = null;
    if (!draft.validate()) {
      error = m.editor_invalid_questions;
      return focusFirstInvalid(form);
    }
    saving = true;
    try {
      await onsave(draft.payload);
      saved = true;
    } catch (e) {
      error = templateSaveError(statusOf(e));
      return;
    } finally {
      saving = false;
    }
    toast.success(m.editor_template_saved());
    await goto(returnHref).catch(() => {});
  }
</script>

<PageHeader
  title={initial ? m.editor_edit_template() : m.editor_new_template()}
  back={{ href: returnHref, label: m.editor_back_templates() }}
/>

<form bind:this={form} onsubmit={submit} novalidate aria-busy={saving}>
  <fieldset class="grid min-w-0 gap-4" disabled={saving || saved}>
    <DocumentFields {draft} nameLabel={m.editor_template_name()} />
    <FormError text={error?.()} />
    <Button type="submit" class="justify-self-end max-sm:w-full">
      {saving ? m.editor_saving() : m.editor_save_template()}
    </Button>
  </fieldset>
</form>
