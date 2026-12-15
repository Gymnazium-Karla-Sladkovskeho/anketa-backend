<script lang="ts">
  import '$lib/core/styles/app.css';
  import favicon from '$lib/assets/favicon.svg';
  import { onUnauthorized } from '$lib/core/api';
  import { i18n } from '$lib/core/i18n/index.svelte';
  import { session, SessionExpiredDialog } from '$lib/features/auth';

  // An expired or revoked token opens the sign-in dialog; the page and its input stay.
  onUnauthorized(() => session.expire());

  // Screen readers pick pronunciation from <html lang>; keep it in step with the switcher.
  $effect(() => {
    document.documentElement.lang = i18n.locale;
  });

  let { children } = $props();
</script>

<svelte:head><link rel="icon" type="image/svg+xml" href={favicon} /></svelte:head>

{@render children()}

<SessionExpiredDialog />
