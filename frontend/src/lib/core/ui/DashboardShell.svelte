<script lang="ts">
  import type { Snippet } from 'svelte';
  import { i18n, t } from '$lib/core/i18n/index.svelte';
  import { themePreference } from '$lib/core/theme/index.svelte';
  import Brand from './Brand.svelte';

  let {
    userName,
    homeHref,
    onLogout,
    children
  }: { userName: string; homeHref: string; onLogout: () => void; children: Snippet } = $props();

  let systemDark = $state(false);
  const dark = $derived(
    themePreference.mode === 'system' ? systemDark : themePreference.mode === 'dark'
  );
  // The label names the chosen mode, including "system"; the icon shows what is on screen.
  const themeKey = $derived(
    themePreference.mode === 'system'
      ? 'theme.system'
      : themePreference.mode === 'dark'
        ? 'theme.dark'
        : 'theme.light'
  );
  const themeLabel = $derived(`${t('nav.theme')}: ${t(themeKey)}`);

  $effect(() => {
    const media = window.matchMedia('(prefers-color-scheme: dark)');
    const sync = () => (systemDark = media.matches);
    sync();
    media.addEventListener('change', sync);
    return () => media.removeEventListener('change', sync);
  });

  const utility =
    'inline-flex min-h-11 min-w-11 items-center justify-center gap-1.5 rounded-xl p-2 text-sm hover:bg-toolbar';
</script>

<div class={['min-h-svh bg-page p-0 text-fg sm:p-5', dark && 'dark']}>
  <div class="mx-auto max-w-310">
    <header
      class="flex min-h-14 items-center justify-between gap-4 bg-surface px-3 py-2 sm:min-h-12 sm:rounded-xl sm:py-1.5"
    >
      <a href={homeHref} class="flex items-center px-1" aria-label={t('nav.home')}>
        <Brand size="compact" />
      </a>
      <nav class="flex items-center gap-1.5 sm:gap-2.5" aria-label={t('nav.account')}>
        {#if userName}
          <span class="hidden max-w-48 truncate text-sm sm:inline" title={userName}>
            {userName}
          </span>
        {/if}
        <button
          class={[utility, 'text-xs font-semibold']}
          aria-label={t('nav.language')}
          title={t('nav.language')}
          onclick={() => (i18n.locale = i18n.locale === 'cs' ? 'en' : 'cs')}
        >
          {i18n.locale === 'cs' ? 'EN' : 'CS'}
        </button>
        <button
          class={utility}
          aria-label={themeLabel}
          title={themeLabel}
          onclick={() => (themePreference.mode = dark ? 'light' : 'dark')}
        >
          <svg
            class="size-5.5"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="1.5"
            aria-hidden="true"
          >
            {#if dark}
              <path d="M20 15A9 9 0 0 1 9 4a9 9 0 1 0 11 11Z" />
            {:else}
              <circle cx="12" cy="12" r="4" />
              <path
                d="M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19M5 19l1.5-1.5m11-11L19 5"
              />
            {/if}
          </svg>
        </button>
        <a class={utility} href="/change-password" title={t('password.action')}>
          <svg
            class="size-4.5"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="1.7"
            aria-hidden="true"
          >
            <rect x="5" y="10" width="14" height="11" rx="2" />
            <path d="M8 10V7a4 4 0 0 1 8 0v3m-4 4v3" />
          </svg>
          <span class="sr-only sm:not-sr-only">{t('password.action')}</span>
        </a>
        <button
          class="-order-1 min-h-11 rounded-xl bg-toolbar px-3.5 py-1.5 text-sm font-semibold hover:brightness-110 sm:order-none"
          onclick={onLogout}
        >
          {t('nav.logout')}
        </button>
      </nav>
    </header>
    {@render children()}
  </div>
</div>
