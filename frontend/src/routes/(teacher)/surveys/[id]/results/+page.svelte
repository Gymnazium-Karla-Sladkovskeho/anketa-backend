<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import { Notice } from '$lib/core/ui';
  import { PdfDownload } from '$lib/features/surveys';

  let { data } = $props();
  const closed = $derived(data.poll !== null && Date.parse(data.poll.to) <= Date.now());
</script>

<svelte:head><title>{t('teacher.results')} · Anketa GYKAS</title></svelte:head>

<main class="mx-auto my-6 max-w-212">
  <a class="inline-flex min-h-11 items-center text-sm hover:underline" href="/surveys">
    ← {t('filling.back')}
  </a>
  {#if data.poll}
    <section class="mt-4 rounded-2xl bg-surface p-6 text-sm leading-relaxed">
      <h1 class="mb-4 font-serif text-[1.8rem] leading-snug wrap-anywhere">{data.poll.name}</h1>
      <p>{t('pdf.resultsPending')}</p>
      {#if closed}
        {#key data.poll.id}
          <PdfDownload id={data.poll.id} name={data.poll.name} />
        {/key}
      {:else}
        <p class="mt-3">{t('pdf.ownerOnly')}</p>
      {/if}
    </section>
  {:else}
    <Notice tone="error">{t('filling.loadFailed')}</Notice>
  {/if}
</main>
