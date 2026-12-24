<script lang="ts">
  import { goto, invalidateAll } from '$app/navigation';
  import { navigating, page } from '$app/state';
  import type { Poll, PollPage, PollSummary, Teacher } from '$lib/core/api/contracts';
  import { EmptyState, FormError, LoadError, ListRow, PageHeader, Pager } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as NativeSelect from '$lib/core/ui/native-select';
  import * as Sheet from '$lib/core/ui/sheet';
  import { formatDateTime } from '$lib/core/utils';
  import { QuestionList, surveysApi } from '$lib/features/surveys';
  import { m } from '$lib/paraglide/messages';

  let {
    result,
    failure,
    pageNumber,
    author,
    teachers,
    authorsFailure
  }: {
    result: PollPage | null;
    failure: number | null;
    pageNumber: number;
    author: number | null;
    teachers: Teacher[];
    authorsFailure: number | null;
  } = $props();

  // Another page or author of this overview is on its way.
  const loading = $derived(navigating.to?.url.pathname === page.url.pathname);
  let retryingAuthors = $state(false);

  let previewOpen = $state(false);
  let preview = $state<Promise<Poll>>();
  let previewName = $state('');

  const summary = ({ teacher, from, to }: PollSummary) =>
    `${teacher.name} ${teacher.lastname} · ${formatDateTime(from)} – ${formatDateTime(to)}`;

  /** The URL owns the page and the author filter; the route loader reads them. */
  function show(targetPage: number, targetAuthor: string) {
    if (loading) return;
    const url = new URL(page.url);
    url.searchParams.set('page', String(targetPage));
    if (targetAuthor) url.searchParams.set('author', targetAuthor);
    else url.searchParams.delete('author');
    void goto(url, { keepFocus: true }).catch(() => {});
  }

  async function retryAuthors() {
    retryingAuthors = true;
    await invalidateAll().catch(() => {});
    retryingAuthors = false;
  }
</script>

<PageHeader title={m.admin_overview()} hint={m.admin_overview_hint()} />

<div class="mb-4 grid gap-2">
  <NativeSelect.Root
    class="max-sm:w-full"
    aria-label={m.admin_author()}
    disabled={loading}
    value={author === null ? '' : String(author)}
    onchange={(event) => show(1, event.currentTarget.value)}
  >
    <NativeSelect.Option value="">{m.admin_all_authors()}</NativeSelect.Option>
    {#each teachers as teacher (teacher.id)}
      <NativeSelect.Option value={String(teacher.id)}>
        {teacher.name}
        {teacher.lastname}
      </NativeSelect.Option>
    {/each}
  </NativeSelect.Root>
  {#if authorsFailure !== null}
    <div class="flex flex-wrap items-center gap-3">
      <p class="text-sm text-muted-foreground" role="status">{m.admin_authors_failed()}</p>
      <Button variant="outline" disabled={retryingAuthors} onclick={retryAuthors}>
        {m.load_retry()}
      </Button>
    </div>
  {/if}
</div>

{#if loading}
  <p class="text-muted-foreground" role="status">{m.ui_loading()}</p>
{:else if failure !== null}
  <LoadError status={failure} />
{:else if !result || result.payload.length === 0}
  <EmptyState text={m.admin_empty()} />
{:else}
  <ul class="grid gap-3">
    {#each result.payload as poll (poll.id)}
      <ListRow title={poll.name} description={summary(poll)}>
        {#snippet actions()}
          <Button
            variant="secondary"
            aria-label={`${m.admin_detail()}: ${poll.name}`}
            onclick={() => {
              preview = surveysApi.get(poll.id);
              previewName = poll.name;
              previewOpen = true;
            }}
          >
            {m.admin_questions()}
          </Button>
        {/snippet}
      </ListRow>
    {/each}
  </ul>
  <Pager
    page={pageNumber}
    pageCount={result.total_pages}
    onchange={(value) => show(value, author === null ? '' : String(author))}
  />
{/if}

<Sheet.Root bind:open={previewOpen}>
  <Sheet.Content class="overflow-y-auto p-6">
    <Sheet.Title class="pr-10 text-base wrap-anywhere">{previewName}</Sheet.Title>
    {#await preview}
      <p class="text-muted-foreground" role="status">{m.ui_loading()}</p>
    {:then poll}
      <QuestionList questions={poll?.questions ?? []} />
    {:catch}
      <FormError text={m.load_failed()} />
    {/await}
  </Sheet.Content>
</Sheet.Root>
