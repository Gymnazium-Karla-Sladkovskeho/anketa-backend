<script lang="ts">
  import '$lib/core/styles/app.css';
  import { ModeWatcher } from 'mode-watcher';
  import favicon from '$lib/assets/favicon.svg';
  import '$lib/core/i18n/index.svelte';
  import { Toaster } from '$lib/core/ui/sonner';
  import { SessionExpiredDialog } from '$lib/features/auth';
  import { getLocale } from '$lib/paraglide/runtime';

  // Screen readers pick pronunciation from <html lang>; keep it in step with the switcher.
  $effect(() => {
    document.documentElement.lang = getLocale();
  });

  let { children } = $props();
</script>

<svelte:head><link rel="icon" type="image/svg+xml" href={favicon} /></svelte:head>

<ModeWatcher />
<Toaster position="bottom-right" />

{@render children()}

<SessionExpiredDialog />
