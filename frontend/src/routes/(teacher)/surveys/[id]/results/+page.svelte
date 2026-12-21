<script lang="ts">
  import { LoadError, PageHeader } from '$lib/core/ui';
  import * as Card from '$lib/core/ui/card';
  import { createClock } from '$lib/core/utils';
  import { PdfDownload, pollPhase } from '$lib/features/surveys';
  import { m } from '$lib/paraglide/messages';

  let { data } = $props();
  const clock = createClock();
</script>

{#if data.failure !== null}
  <LoadError record status={data.failure} />
{:else}
  <PageHeader
    title={data.poll.name}
    back={{ href: '/surveys?tab=closed', label: m.filling_back() }}
  />
  <Card.Root>
    <Card.Header>
      <Card.Title>{m.teacher_results()}</Card.Title>
      <Card.Description>{m.pdf_results_pending()}</Card.Description>
    </Card.Header>
    <Card.Content>
      {#if pollPhase(data.poll, clock.now) === 'closed'}
        {#key data.poll.id}<PdfDownload id={data.poll.id} name={data.poll.name} />{/key}
      {:else}
        <p>{m.pdf_owner_only()}</p>
      {/if}
    </Card.Content>
  </Card.Root>
{/if}
