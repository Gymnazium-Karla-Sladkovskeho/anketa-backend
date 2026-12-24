<script lang="ts">
  import EllipsisIcon from '@lucide/svelte/icons/ellipsis';
  import PlusIcon from '@lucide/svelte/icons/plus';
  import { toast } from 'svelte-sonner';
  import { invalidateAll } from '$app/navigation';
  import { page } from '$app/state';
  import {
    ConfirmDialog,
    EmptyState,
    LoadError,
    ListRow,
    PageHeader,
    SearchField
  } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as DropdownMenu from '$lib/core/ui/dropdown-menu';
  import * as Tabs from '$lib/core/ui/tabs';
  import { matchesSearch, setSearchParam } from '$lib/core/utils';
  import { m } from '$lib/paraglide/messages';
  import { templatesApi, type TemplateSource } from '../api/templates.api';

  let {
    sources,
    failure = null,
    canEditGlobal = false
  }: { sources: TemplateSource[]; failure?: number | null; canEditGlobal?: boolean } = $props();

  let search = $state('');
  let deleteOpen = $state(false);
  let deleting = $state<TemplateSource>();

  // A new template is created in the scope of the open tab.
  const scope = $derived(page.url.searchParams.get('tab') === 'global' ? 'global' : 'personal');
  const scopes = [
    { value: 'personal', label: m.templates_personal },
    { value: 'global', label: m.templates_global }
  ];
  const inScope = (value: string) =>
    sources.filter(
      (template) => template.global === (value === 'global') && matchesSearch(template.name, search)
    );
  const globalQuery = (global: boolean) => (global ? '?global=true' : '');

  async function remove() {
    if (!deleting) return;
    try {
      await templatesApi.remove(deleting.id, deleting.global);
    } catch {
      toast.error(m.templates_delete_failed());
      return;
    }
    toast.success(m.templates_deleted());
    await invalidateAll().catch(() => {});
  }
</script>

<PageHeader
  title={m.templates_title()}
  hint={scope === 'global' ? m.admin_global_hint() : m.templates_personal_hint()}
>
  {#snippet actions()}
    {#if failure === null && (scope === 'personal' || canEditGlobal)}
      <Button href={`/templates/create${globalQuery(scope === 'global')}`}>
        <PlusIcon />{m.editor_new_template()}
      </Button>
    {/if}
  {/snippet}
</PageHeader>

{#if failure !== null}
  <LoadError status={failure} />
{:else}
  <Tabs.Root value={scope} onValueChange={(value) => setSearchParam('tab', value)} class="gap-4">
    <div class="flex flex-wrap gap-3">
      <Tabs.List class="max-sm:w-full">
        {#each scopes as { value, label } (value)}
          <Tabs.Trigger {value}>{label()}</Tabs.Trigger>
        {/each}
      </Tabs.List>
      <SearchField class="min-w-48 flex-1" label={m.ui_search_templates()} bind:value={search} />
    </div>

    {#each scopes as { value } (value)}
      {@const items = inScope(value)}
      <Tabs.Content {value}>
        {#if items.length === 0}
          <EmptyState text={search ? m.admin_empty() : m.templates_empty()} />
        {:else}
          <ul class="grid gap-3">
            {#each items as template (template.id)}
              <ListRow title={template.name}>
                {#snippet actions()}
                  <Button
                    variant="secondary"
                    href={`/surveys/create?template=${template.id}&global=${template.global}`}
                    aria-label={`${m.templates_use()}: ${template.name}`}
                  >
                    <span class="max-sm:hidden">{m.templates_use()}</span>
                    <span class="sm:hidden">{m.templates_use_short()}</span>
                  </Button>
                  {#if !template.global || canEditGlobal}
                    <DropdownMenu.Root>
                      <DropdownMenu.Trigger>
                        {#snippet child({ props })}
                          <Button
                            {...props}
                            variant="ghost"
                            size="icon"
                            aria-label={`${m.admin_more_actions()}: ${template.name}`}
                          >
                            <EllipsisIcon />
                          </Button>
                        {/snippet}
                      </DropdownMenu.Trigger>
                      <DropdownMenu.Content align="end" class="w-44">
                        <DropdownMenu.Item>
                          {#snippet child({ props })}
                            <a
                              {...props}
                              href={`/templates/${template.id}/edit${globalQuery(template.global)}`}
                            >
                              {m.admin_edit()}
                            </a>
                          {/snippet}
                        </DropdownMenu.Item>
                        <DropdownMenu.Separator />
                        <DropdownMenu.Item
                          variant="destructive"
                          onSelect={() => {
                            deleting = template;
                            deleteOpen = true;
                          }}
                        >
                          {m.admin_delete()}
                        </DropdownMenu.Item>
                      </DropdownMenu.Content>
                    </DropdownMenu.Root>
                  {/if}
                {/snippet}
              </ListRow>
            {/each}
          </ul>
        {/if}
      </Tabs.Content>
    {/each}
  </Tabs.Root>
{/if}

<ConfirmDialog
  bind:open={deleteOpen}
  title={deleting?.name ?? ''}
  description={m.templates_delete_confirm()}
  confirmLabel={m.admin_delete()}
  onconfirm={remove}
/>
