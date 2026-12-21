<script lang="ts" module>
  export type NavLink = { href: string; label: string };
</script>

<script lang="ts">
  import type { Snippet } from 'svelte';
  import LogOutIcon from '@lucide/svelte/icons/log-out';
  import MenuIcon from '@lucide/svelte/icons/menu';
  import UserIcon from '@lucide/svelte/icons/user';
  import { afterNavigate } from '$app/navigation';
  import { page } from '$app/state';
  import { m } from '$lib/paraglide/messages';
  import Brand from './Brand.svelte';
  import { Button } from './button';
  import LocaleButton from './LocaleButton.svelte';
  import * as Sheet from './sheet';
  import ThemeButton from './ThemeButton.svelte';

  /** Header and navigation around every signed-in page. Without links there is no side menu. */
  let {
    userName,
    homeHref,
    accountHref,
    links = [],
    onlogout,
    children
  }: {
    userName: string;
    homeHref: string;
    accountHref: string;
    links?: NavLink[];
    onlogout: () => void;
    children: Snippet;
  } = $props();

  let menuOpen = $state(false);
  afterNavigate(() => (menuOpen = false));

  const isActive = (href: string) =>
    page.url.pathname === href || page.url.pathname.startsWith(`${href}/`);

  // The header keeps its dark background in both themes, so its buttons need their own hover.
  const onHeader = 'hover:bg-white/10 hover:text-current dark:hover:bg-white/10';
</script>

{#snippet navigation()}
  <nav class="grid gap-1" aria-label={m.nav_menu()}>
    {#each links as { href, label } (href)}
      <Button
        {href}
        variant={isActive(href) ? 'default' : 'ghost'}
        class="justify-start"
        aria-current={isActive(href) ? 'page' : undefined}
      >
        {label}
      </Button>
    {/each}
  </nav>
{/snippet}

<header class="bg-header text-header-foreground [--ring:white]">
  <!-- Full width: the controls sit at the screen edges, the page content stays centred. -->
  <div class="flex h-15 items-center gap-1 px-3 sm:gap-2 sm:px-6">
    {#if links.length > 0}
      <Sheet.Root bind:open={menuOpen}>
        <Sheet.Trigger>
          {#snippet child({ props })}
            <Button
              {...props}
              variant="ghost"
              size="icon"
              class={['md:hidden', onHeader]}
              aria-label={m.nav_menu()}
            >
              <MenuIcon />
            </Button>
          {/snippet}
        </Sheet.Trigger>
        <Sheet.Content side="left" class="p-4">
          <Sheet.Title class="flex h-8 items-center">{m.nav_menu()}</Sheet.Title>
          {@render navigation()}
        </Sheet.Content>
      </Sheet.Root>
    {/if}
    <a
      href={homeHref}
      class="mr-auto flex items-center gap-2 rounded-md font-semibold outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
    >
      <Brand size="compact" />
      Anketa
    </a>
    <Button
      variant="ghost"
      href={accountHref}
      class={['max-w-48', links.length > 0 && 'max-sm:hidden', onHeader]}
      aria-label={`${m.nav_account()}: ${userName}`}
      title={m.nav_account()}
    >
      <!-- Phones have room for an icon only; staff find the account in the side menu. -->
      <UserIcon class="sm:hidden" />
      <span class="truncate max-sm:hidden">{userName}</span>
    </Button>
    <LocaleButton class={onHeader} />
    <ThemeButton class={onHeader} />
    <!-- Wide enough for the longer Czech text, so the header stays still when the language changes. -->
    <Button
      variant="ghost"
      class={['sm:min-w-28', onHeader]}
      aria-label={m.nav_logout()}
      title={m.nav_logout()}
      onclick={onlogout}
    >
      <LogOutIcon class="sm:hidden" />
      <span class="max-sm:hidden">{m.nav_logout()}</span>
    </Button>
  </div>
</header>

<div class="mx-auto flex max-w-6xl gap-8 px-3 py-6 sm:px-4 sm:py-10">
  {#if links.length > 0}
    <aside class="w-48 shrink-0 max-md:hidden">{@render navigation()}</aside>
  {/if}
  <main class={['min-w-0 flex-1', links.length === 0 && 'mx-auto max-w-3xl']}>
    {@render children()}
  </main>
</div>
