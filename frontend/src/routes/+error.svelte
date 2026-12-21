<script lang="ts">
  import { page } from '$app/state';
  import { Brand } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import { homeFor, session } from '$lib/features/auth';
  import { m } from '$lib/paraglide/messages';

  // Unknown URLs and unhandled loader errors land here instead of SvelteKit's bare page.
  const notFound = $derived(page.status === 404);
  const title = $derived(notFound ? m.error_not_found_title() : m.error_title());
</script>

<svelte:head><title>{title} · Anketa GYKAS</title></svelte:head>

<main class="mx-auto flex min-h-svh max-w-md flex-col items-start justify-center px-6 py-12">
  <div class="mb-10"><Brand /></div>
  <p class="text-sm text-muted-foreground">{page.status}</p>
  <h1 class="mt-1 text-2xl font-semibold tracking-tight sm:text-3xl">{title}</h1>
  <p class="mt-2 mb-8 text-muted-foreground">
    {notFound ? m.error_not_found_text() : m.error_text()}
  </p>
  <Button href={session.user ? homeFor(session.user.role) : '/login'}>{m.error_home()}</Button>
</main>
