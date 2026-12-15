<script lang="ts">
  import { afterNavigate } from '$app/navigation';
  import { page } from '$app/state';
  import { t } from '$lib/core/i18n/index.svelte';

  let { admin = false }: { admin?: boolean } = $props();

  type NavGroup = { title: string; links: { href: string; label: string }[] };

  const groups = $derived.by((): NavGroup[] => {
    const personal: NavGroup = {
      title: t('nav.personal'),
      links: [
        { href: '/surveys', label: t('surveys.heading') },
        { href: '/templates', label: t('templates.personal') }
      ]
    };
    if (!admin) {
      personal.links.push({ href: '/student-groups', label: t('groups.title') });
      return [personal];
    }
    const school: NavGroup = {
      title: t('nav.school'),
      links: [
        { href: '/admin/users', label: t('admin.users') },
        { href: '/admin/groups', label: t('groups.title') },
        { href: '/admin/templates', label: t('templates.global') },
        { href: '/admin/surveys-overview', label: t('admin.overview') }
      ]
    };
    return [personal, school];
  });

  const isActive = (href: string) =>
    page.url.pathname === href || page.url.pathname.startsWith(`${href}/`);
  const currentLabel = $derived(
    groups.flatMap((group) => group.links).find((link) => isActive(link.href))?.label ??
      t('nav.menu')
  );

  let expanded = $state(false);
  let toggleButton: HTMLButtonElement;

  // Close the mobile menu after every navigation.
  afterNavigate(() => {
    expanded = false;
  });

  function closeOnEscape(event: KeyboardEvent) {
    if (expanded && event.key === 'Escape') {
      expanded = false;
      toggleButton.focus();
    }
  }
</script>

<svelte:window onkeydown={closeOnEscape} />

<nav class="mt-4 px-3 sm:px-0" aria-label={t(admin ? 'nav.admin' : 'teacher.navigation')}>
  <button
    bind:this={toggleButton}
    class="flex min-h-12 w-full items-center justify-between gap-4 rounded-xl border border-line bg-surface p-3 text-left text-sm sm:hidden"
    aria-expanded={expanded}
    aria-controls="workspace-links"
    onclick={() => (expanded = !expanded)}
  >
    <span>{currentLabel}</span>
    <span>{t('nav.menu')} {expanded ? '−' : '☰'}</span>
  </button>
  <div
    id="workspace-links"
    class={[
      'flex-col gap-5 py-4 sm:flex sm:flex-row sm:flex-wrap sm:gap-x-8 sm:gap-y-4 sm:py-0',
      expanded ? 'flex' : 'hidden'
    ]}
  >
    {#each groups as group (group.title)}
      <div class="min-w-0">
        {#if admin}
          <span class="mx-3.5 mb-1.5 block text-xs font-semibold opacity-75">{group.title}</span>
        {/if}
        <div class="flex flex-col gap-1.5 sm:flex-row sm:flex-wrap">
          {#each group.links as link (link.href)}
            <a
              href={link.href}
              aria-current={isActive(link.href) ? 'page' : undefined}
              class="flex min-h-11 items-center rounded-lg px-3.5 py-2.5 text-sm hover:bg-row aria-[current=page]:bg-surface aria-[current=page]:font-semibold aria-[current=page]:shadow-[inset_0_-2px_var(--color-focus)]"
            >
              {link.label}
            </a>
          {/each}
        </div>
      </div>
    {/each}
  </div>
</nav>
