<script lang="ts">
  import { goto } from '$app/navigation';
  import { DashboardShell, WorkspaceNav } from '$lib/core/ui';
  import { session } from '$lib/features/auth';

  let { children } = $props();

  function handleLogout() {
    session.signOut();
    void goto('/login');
  }
</script>

<DashboardShell homeHref="/admin/users" userName={session.user?.name ?? ''} onLogout={handleLogout}>
  <WorkspaceNav admin={session.user?.role === 'admin'} />
  <div class="px-3 pb-6 sm:px-0">
    {@render children()}
  </div>
</DashboardShell>
