<script lang="ts">
  import ArrowRightIcon from '@lucide/svelte/icons/arrow-right';
  import { Brand, LocaleButton, ThemeButton } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import { homeFor, session } from '$lib/features/auth';
  import { m } from '$lib/paraglide/messages';
</script>

<svelte:head><title>Anketa GYKAS</title></svelte:head>

<div class="absolute top-4 right-4 flex">
  <LocaleButton />
  <ThemeButton />
</div>
<main class="flex min-h-svh flex-col items-center justify-center px-6 py-24 text-center">
  <Brand />
  <h1 class="mt-10 text-2xl font-semibold tracking-tight sm:text-3xl">{m.brand_tagline()}</h1>
  <p class="mt-2 mb-8 text-muted-foreground">{m.landing_description()}</p>
  <Button size="lg" class="min-w-48" href={session.user ? homeFor(session.user.role) : '/login'}>
    {m.landing_start()}
    <ArrowRightIcon />
  </Button>
  <p class="mt-20 text-sm text-muted-foreground">{m.brand_school()}</p>
</main>
