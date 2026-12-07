<script lang="ts">
    import '$lib/core/styles/workspace.css';
    import { goto } from '$app/navigation';
    import { DashboardShell } from '$lib/core/ui';
    import WorkspaceNav from '$lib/core/ui/WorkspaceNav.svelte';
    import { session, logout } from '$lib/features/auth';
    import '$lib/features/admin/admin.css';
    let { children } = $props();
    function handleLogout() { logout(); void goto('/login'); }
</script>
<DashboardShell homeHref="/admin/users" userName={session.user?.name ?? ''} onLogout={handleLogout}>
    <div class="work-area">
    <WorkspaceNav admin={session.user?.role === 'admin'} />
    {@render children()}
    </div>
</DashboardShell>
