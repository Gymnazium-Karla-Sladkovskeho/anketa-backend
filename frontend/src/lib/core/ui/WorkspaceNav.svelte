<script lang="ts">
  import { page } from '$app/state';
  import { t } from '$lib/core/i18n/index.svelte';
  let { admin = false }: { admin?: boolean } = $props();
  let toggleButton: HTMLButtonElement;
  let expanded = $state(false);
  let navigatedPath = $state('');
  const groups = $derived([
    {
      title: t('nav.personal'),
      links: [
        ['/surveys', t('surveys.heading')],
        ['/templates', t('templates.personal')],
        ...(!admin ? [['/student-groups', t('groups.title')]] : [])
      ]
    },
    ...(admin
      ? [
          {
            title: t('nav.school'),
            links: [
              ['/admin/users', t('admin.users')],
              ['/admin/groups', t('groups.title')],
              ['/admin/templates', t('templates.global')],
              ['/admin/surveys-overview', t('admin.overview')]
            ]
          }
        ]
      : [])
  ]);
  const active = (href: string) =>
    page.url.pathname === href || page.url.pathname.startsWith(href + '/');
  const current = $derived(
    groups.flatMap((group) => group.links).find(([href]) => active(href))?.[1] ?? t('nav.menu')
  );
  $effect(() => {
    if (navigatedPath !== page.url.pathname) {
      navigatedPath = page.url.pathname;
      expanded = false;
    }
  });
</script>

<svelte:window
  onkeydown={(event) => {
    if (expanded && event.key === 'Escape') {
      expanded = false;
      toggleButton?.focus();
    }
  }}
/>
<nav aria-label={t(admin ? 'nav.admin' : 'teacher.navigation')}>
  <button
    bind:this={toggleButton}
    class="mobile-toggle"
    aria-expanded={expanded}
    aria-controls="workspace-links"
    onclick={() => (expanded = !expanded)}
  >
    <span>{current}</span><span>{t('nav.menu')} {expanded ? '−' : '☰'}</span>
  </button>
  <div id="workspace-links" class="links" class:expanded>
    {#each groups as group}<div class="nav-group">
        {#if admin}<span class="group-title">{group.title}</span>{/if}
        <div class="group-links">
          {#each group.links as [href, label]}<a
              {href}
              aria-current={active(href) ? 'page' : undefined}
              onclick={() => (expanded = false)}
            >
              {label}
            </a>{/each}
        </div>
      </div>{/each}
  </div>
</nav>

<style>
  nav {
    margin-top: 1rem;
  }
  .links {
    display: flex;
    flex-wrap: wrap;
    gap: 1rem 2rem;
  }
  .nav-group {
    min-width: 0;
  }
  .group-title {
    display: block;
    font-size: 0.75rem;
    font-weight: 600;
    opacity: 0.75;
    margin: 0 0.85rem 0.4rem;
  }
  .group-links {
    display: flex;
    flex-wrap: wrap;
    gap: 0.35rem;
  }
  a {
    display: flex;
    align-items: center;
    min-height: 44px;
    padding: 0.65rem 0.85rem;
    border-radius: 0.6rem;
    font-size: 0.875rem;
  }
  a[aria-current='page'] {
    background: var(--surface);
    font-weight: 600;
    box-shadow: inset 0 -2px #79a9a0;
  }
  a:hover {
    background: var(--row);
  }
  .mobile-toggle {
    display: none;
  }
  @media (max-width: 700px) {
    nav {
      padding: 0 0.75rem;
    }
    .mobile-toggle {
      display: flex;
      width: 100%;
      min-height: 48px;
      align-items: center;
      justify-content: space-between;
      gap: 1rem;
      padding: 0.75rem;
      border: 1px solid var(--row-border);
      border-radius: 0.65rem;
      background: var(--surface);
      font-size: 0.875rem;
      text-align: left;
    }
    .links {
      display: none;
      padding: 1rem 0;
    }
    .links.expanded {
      display: flex;
      flex-direction: column;
      gap: 1.25rem;
    }
    .group-links {
      display: flex;
      flex-direction: column;
    }
    a {
      padding: 0.75rem;
    }
  }
</style>
