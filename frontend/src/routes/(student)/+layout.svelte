<script lang="ts">
  import { goto } from '$app/navigation';
  import { DashboardShell } from '$lib/core/ui';
  import { session } from '$lib/features/auth';

  let { children } = $props();

  function handleLogout() {
    session.signOut();
    void goto('/login');
  }
</script>

<DashboardShell homeHref="/fill" userName={session.user?.name ?? ''} onLogout={handleLogout}>
  <div class="px-3 pb-6 sm:px-0">
    {@render children()}
  </div>
</DashboardShell>
