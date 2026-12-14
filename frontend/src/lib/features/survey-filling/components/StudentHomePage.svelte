<script lang="ts">
  import { onMount } from 'svelte';
  import type { PollSummary } from '$lib/core/api/contracts';
  import { t } from '$lib/core/i18n/index.svelte';
  import { LoadError } from '$lib/core/ui';

  let { polls, failure = null }: { polls: PollSummary[]; failure?: number | null } = $props();

  let now = $state(Date.now());
  const sections = $derived([
    {
      kind: 'active',
      title: t('surveys.active'),
      empty: t('surveys.activeEmpty'),
      items: polls.filter((poll) => Date.parse(poll.from) <= now && Date.parse(poll.to) > now)
    },
    {
      kind: 'completed',
      title: t('surveys.completed'),
      empty: t('surveys.completedEmpty'),
      items: polls.filter((poll) => Date.parse(poll.to) <= now)
    }
  ]);

  onMount(() => {
    const timer = setInterval(() => (now = Date.now()), 30_000);
    return () => clearInterval(timer);
  });
</script>

<svelte:head><title>{t('surveys.heading')} · Anketa GYKAS</title></svelte:head>

<main class="mt-6 sm:mt-5">
  <h1 class="sr-only">{t('surveys.heading')}</h1>

  {#if failure !== null}
    <LoadError status={failure} />
  {:else}
    <div class="grid gap-6 sm:grid-cols-2 sm:rounded-xl sm:bg-surface sm:p-5">
      {#each sections as section (section.kind)}
        <!-- Sections can collapse on mobile; on desktop the chevron appears on hover only. -->
        <!-- The heading sits outside <summary>: a summary is a button, which hides headings
             inside it from screen-reader heading navigation. -->
        <section aria-labelledby={`section-${section.kind}`}>
          <h2 id={`section-${section.kind}`} class="sr-only">{section.title}</h2>
          <details class="group" open>
            <summary
              class="flex list-none items-center justify-between gap-2 rounded border border-control bg-white px-2 py-1.5 text-ink sm:mx-1.5 sm:mb-2.5 sm:border-0 sm:bg-transparent sm:p-0 sm:text-inherit [&::-webkit-details-marker]:hidden"
            >
              <span class="text-[0.8rem] font-semibold sm:text-base sm:uppercase">
                {section.title}
              </span>
              <svg
                class="size-4 shrink-0 transition-transform group-open:rotate-180 sm:opacity-0 sm:group-hover:opacity-100"
                viewBox="0 0 16 16"
                fill="none"
                stroke="currentColor"
                stroke-width="1.5"
                aria-hidden="true"
              >
                <path d="m4 6 4 4 4-4" />
              </svg>
            </summary>

            <div
              class={[
                'flex min-h-32 flex-col rounded-b-md bg-panel p-5 text-panel-fg sm:min-h-[clamp(300px,52svh,520px)] sm:rounded-xl sm:border sm:p-6',
                section.kind === 'completed' ? 'sm:border-completed' : 'sm:border-transparent',
                section.items.length > 0 ? 'gap-3' : 'items-center justify-center text-center'
              ]}
            >
              {#each section.items as poll (poll.id)}
                <div
                  class="flex items-center justify-between gap-4 rounded-xl border border-line bg-row px-3 py-2.5 text-sm"
                >
                  <span class="wrap-anywhere">{poll.name}</span>
                  {#if section.kind === 'active'}
                    <a
                      class="shrink-0 rounded-lg bg-panel px-2.5 py-1.5 text-xs font-semibold hover:underline hover:underline-offset-3"
                      href={`/fill/${poll.id}`}
                    >
                      {t('surveys.fill')} <span aria-hidden="true">→</span>
                    </a>
                  {/if}
                </div>
              {:else}
                <p class="max-w-68 text-[0.8rem] leading-normal sm:text-sm">{section.empty}</p>
              {/each}
            </div>
          </details>
        </section>
      {/each}
    </div>
  {/if}
</main>
