<script lang="ts">
  import type { Snippet } from 'svelte';
  import { goto } from '$app/navigation';
  import { AppShell, type NavLink } from '$lib/core/ui';
  import { homeFor, session } from '$lib/features/auth';
  import { m } from '$lib/paraglide/messages';

  /** The app shell with the navigation of the signed-in role. */
  let { children }: { children: Snippet } = $props();

  const links = $derived.by((): NavLink[] => {
    const account = { href: '/account', label: m.nav_account() };
    const templates = { href: '/templates', label: m.templates_title() };
    const groups = { href: '/student-groups', label: m.groups_title() };
    const surveys = { href: '/surveys', label: m.surveys_heading() };
    switch (session.user?.role) {
      case 'admin':
        return [
          surveys,
          { href: '/admin/users', label: m.admin_users() },
          templates,
          groups,
          { href: '/admin/surveys-overview', label: m.admin_overview() },
          account
        ];
      case 'teacher':
        return [surveys, templates, groups, account];
      default:
        return [];
    }
  });

  function logout() {
    session.signOut();
    void goto('/login');
  }
</script>

<AppShell
  userName={session.user?.name ?? ''}
  homeHref={session.user ? homeFor(session.user.role) : '/login'}
  accountHref="/account"
  {links}
  onlogout={logout}
>
  {@render children()}
</AppShell>
