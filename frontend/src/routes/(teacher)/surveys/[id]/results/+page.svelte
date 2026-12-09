<script lang="ts">
  import { t } from '$lib/core/i18n/index.svelte';
  import { PdfDownload } from '$lib/features/surveys';
  let { data } = $props();
</script>

<svelte:head><title>{t('teacher.results')} · Anketa GYKAS</title></svelte:head>
<main>
  <a href="/surveys">← {t('filling.back')}</a>
  {#if data.poll}<section>
      <h1>{data.poll.name}</h1>
      <p>{t('pdf.resultsPending')}</p>
      {#if Date.parse(data.poll.to) <= Date.now()}{#key data.poll.id}<PdfDownload
            id={data.poll.id}
            name={data.poll.name}
          />{/key}{:else}<p>{t('pdf.ownerOnly')}</p>{/if}
    </section>
  {:else}<p role="alert">{t('filling.loadFailed')}</p>{/if}
</main>

<style>
  main {
    max-width: 850px;
    margin: 1.5rem auto;
    padding: 0 0.75rem;
  }
  a {
    font-size: 0.85rem;
  }
  section {
    margin-top: 1rem;
    padding: 1.5rem;
    background: var(--surface);
    border-radius: 0.85rem;
  }
  h1 {
    font:
      1.8rem/1.3 Georgia,
      serif;
    overflow-wrap: anywhere;
    margin-bottom: 1rem;
  }
  p {
    font-size: 0.85rem;
    line-height: 1.7;
  }
</style>
