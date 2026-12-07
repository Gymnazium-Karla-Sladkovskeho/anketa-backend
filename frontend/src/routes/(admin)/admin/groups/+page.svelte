<script lang="ts">
    import { goto } from '$app/navigation';
    import { DashboardShell } from '$lib/core/ui';
    import { StudentGroupsPage } from '$lib/features/student-groups';
    import { session, logout } from '$lib/features/auth';
    import { t } from '$lib/core/i18n/index.svelte';
    let { data } = $props();
    function signOut() {
        logout();
        void goto('/login');
    }
</script>

<DashboardShell homeHref="/surveys" userName={session.user?.name ?? ''} onLogout={signOut}>
    <a class="back" href="/surveys">← {t('filling.back')}</a>
    <StudentGroupsPage {...data} />
</DashboardShell>

<style>.back { display: inline-block; margin: 1rem .75rem 0; font-size: .8rem; text-decoration: underline; text-underline-offset: 3px; }</style>
