<script lang="ts">
  import { page } from '$app/state';
  import { t } from '$lib/core/i18n/index.svelte';
  import { Brand, Button } from '$lib/core/ui';
  import { homeFor, session } from '$lib/features/auth';

  // Unknown URLs and unhandled loader errors land here instead of SvelteKit's bare page.
  const notFound = $derived(page.status === 404);
  const home = $derived(session.user ? homeFor(session.user.role) : '/login');
</script>

<svelte:head>
  <title>{t(notFound ? 'error.notFoundTitle' : 'error.title')} · Anketa GYKAS</title>
</svelte:head>

<main class="mx-auto flex min-h-svh max-w-100 flex-col justify-center px-6 py-12">
  <div class="mb-10"><Brand /></div>
  <p class="mb-2 text-sm text-ink-muted">{page.status}</p>
  <h1 class="mb-4 font-serif text-[1.8rem] leading-tight">
    {t(notFound ? 'error.notFoundTitle' : 'error.title')}
  </h1>
  <p class="mb-8 text-sm leading-relaxed">{t(notFound ? 'error.notFoundText' : 'error.text')}</p>
  <Button variant="ink" href={home}>{t('error.home')} <span aria-hidden="true">→</span></Button>
</main>
