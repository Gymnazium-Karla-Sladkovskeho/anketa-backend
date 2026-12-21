<script lang="ts">
  import { untrack } from 'svelte';
  import { toast } from 'svelte-sonner';
  import { goto } from '$app/navigation';
  import { statusOf } from '$lib/core/api';
  import type {
    PollInput,
    Template,
    TemplateInput,
    TemplateSummary
  } from '$lib/core/api/contracts';
  import { FormError, PageHeader } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import * as NativeSelect from '$lib/core/ui/native-select';
  import { focusFirstInvalid, guardUnsaved } from '$lib/core/utils';
  import { m } from '$lib/paraglide/messages';
  import { DocumentDraft } from '../model/draft.svelte';
  import { defaultPeriod, periodErrors, toPeriod } from '../model/period';
  import DocumentFields from './DocumentFields.svelte';

  type Source = TemplateSummary & { global: boolean };

  let {
    initial = null,
    initialGlobal = false,
    sources,
    sourceFailed,
    loadTemplate,
    onsaveAsTemplate,
    onsave
  }: {
    initial?: Template | null;
    initialGlobal?: boolean;
    sources: Source[];
    sourceFailed: boolean;
    loadTemplate: (id: number, global: boolean) => Promise<Template>;
    onsaveAsTemplate: (document: TemplateInput) => Promise<unknown>;
    onsave: (survey: PollInput) => Promise<unknown>;
  } = $props();

  const sourceKey = (id: number, global: boolean) => `${global ? 'global' : 'personal'}-${id}`;

  // Questions of a global template are fixed when a survey is created from it.
  const draft = new DocumentDraft(
    untrack(() => initial),
    untrack(() => initialGlobal)
  );
  const initialPeriod = defaultPeriod();
  let period = $state({ ...initialPeriod });
  let invalid = $state({ from: false, to: false, startInPast: false });
  let source = $state(untrack(() => (initial ? sourceKey(initial.id, initialGlobal) : '')));

  let busy = $state<'survey' | 'template' | 'source' | null>(null);
  let saved = $state(false);
  let error = $state<(() => string) | null>(null);
  let form: HTMLFormElement;

  guardUnsaved(
    () =>
      !saved &&
      (draft.dirty || period.from !== initialPeriod.from || period.to !== initialPeriod.to)
  );

  function reject(message: () => string) {
    error = message;
    return focusFirstInvalid(form);
  }

  function saveError(status: number, fallback: () => string) {
    if (status === 401) return m.editor_expired;
    // The backend does not offer the route yet; trying again would not help.
    if (status === 404 || status === 501) return m.load_unavailable;
    return fallback;
  }

  async function applySource() {
    if (draft.dirty && !window.confirm(m.editor_replace_confirm())) return;
    busy = 'source';
    error = null;
    try {
      const template = sources.find((item) => sourceKey(item.id, item.global) === source);
      if (template) draft.load(await loadTemplate(template.id, template.global), template.global);
      else draft.load(null);
      draft.showErrors = false;
    } catch {
      error = m.editor_template_load_failed;
    } finally {
      busy = null;
    }
  }

  async function saveAsTemplate() {
    error = null;
    if (!draft.validate()) return reject(m.editor_invalid_questions);
    busy = 'template';
    try {
      await onsaveAsTemplate(draft.payload);
      toast.success(m.editor_template_saved_inline());
    } catch (e) {
      error = saveError(statusOf(e), m.editor_template_save_failed);
    } finally {
      busy = null;
    }
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (busy) return;
    error = null;
    invalid = periodErrors(period);
    if (!draft.validate()) return reject(m.editor_invalid_questions);
    if (invalid.startInPast) return reject(m.editor_start_in_past);
    if (invalid.from || invalid.to) return reject(m.editor_invalid_dates);

    busy = 'survey';
    try {
      await onsave({ ...draft.payload, ...toPeriod(period) });
      saved = true;
      toast.success(m.editor_survey_saved(), { description: m.editor_saved_unassigned() });
      await goto('/surveys?tab=scheduled');
    } catch (e) {
      error = saveError(statusOf(e), m.editor_save_failed);
    } finally {
      busy = null;
    }
  }
</script>

<PageHeader
  title={m.editor_new_survey()}
  hint={m.editor_unassigned()}
  back={{ href: '/surveys', label: m.filling_back() }}
/>

{#snippet templatePicker()}
  <Field.Field>
    <Field.Label for="source-template">{m.editor_source()}</Field.Label>
    <div class="flex gap-2 max-sm:flex-col">
      <NativeSelect.Root id="source-template" class="w-full" bind:value={source}>
        <NativeSelect.Option value="">{m.editor_from_scratch()}</NativeSelect.Option>
        {#each sources as { id, global, name } (sourceKey(id, global))}
          <NativeSelect.Option value={sourceKey(id, global)}>
            {name} · {global ? m.templates_global() : m.templates_personal()}
          </NativeSelect.Option>
        {/each}
      </NativeSelect.Root>
      <Button variant="secondary" onclick={applySource}>
        {busy === 'source' ? m.editor_loading_template() : m.editor_use_template()}
      </Button>
    </div>
    {#if sourceFailed}<Field.Description>{m.editor_sources_failed()}</Field.Description>{/if}
  </Field.Field>
{/snippet}

{#snippet dates()}
  <div class="grid items-start gap-5 sm:grid-cols-2">
    <Field.Field data-invalid={invalid.from}>
      <Field.Label for="opens-at">{m.editor_from()}</Field.Label>
      <Input
        id="opens-at"
        type="datetime-local"
        required
        bind:value={period.from}
        aria-invalid={invalid.from}
        aria-describedby={invalid.from ? 'opens-at-error' : undefined}
      />
      {#if invalid.from}
        <Field.Error id="opens-at-error">
          {invalid.startInPast ? m.editor_start_in_past() : m.editor_invalid_dates()}
        </Field.Error>
      {/if}
    </Field.Field>
    <Field.Field data-invalid={invalid.to}>
      <Field.Label for="closes-at">{m.editor_to()}</Field.Label>
      <Input
        id="closes-at"
        type="datetime-local"
        required
        bind:value={period.to}
        aria-invalid={invalid.to}
        aria-describedby={invalid.to ? 'closes-at-error' : undefined}
      />
      {#if invalid.to}<Field.Error id="closes-at-error">
          {m.editor_invalid_dates()}
        </Field.Error>{/if}
    </Field.Field>
  </div>
{/snippet}

<form bind:this={form} onsubmit={submit} novalidate aria-busy={busy !== null}>
  <fieldset class="grid min-w-0 gap-4" disabled={busy !== null}>
    <DocumentFields
      {draft}
      nameLabel={m.editor_survey_name()}
      before={templatePicker}
      after={dates}
    />
    <FormError text={error?.()} />
    <div class="flex flex-wrap justify-end gap-2 max-sm:flex-col-reverse">
      <Button variant="outline" onclick={saveAsTemplate}>
        {busy === 'template' ? m.editor_saving() : m.editor_save_as_template()}
      </Button>
      <Button type="submit">
        {busy === 'survey' ? m.editor_saving() : m.editor_create_unassigned()}
      </Button>
    </div>
  </fieldset>
</form>
