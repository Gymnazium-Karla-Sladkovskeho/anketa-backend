<script lang="ts">
  import { untrack } from 'svelte';
  import { goto, invalidateAll } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import { t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { Button } from '$lib/core/ui';
  import { login } from '../api/auth.api';
  import { logout, session } from '../model/session.svelte';

  /**
   * Asks for the password again when the backend rejects the token. The page underneath
   * stays mounted, so a half-filled form survives; after signing in the user saves again.
   */
  const open = $derived(session.expired && session.user !== null);

  let dialog: HTMLDialogElement;
  let passwordField: HTMLInputElement;
  let username = $state('');
  let password = $state('');
  let busy = $state(false);
  let errorKey = $state<MessageKey | null>(null);

  $effect(() => {
    if (open && !dialog.open) {
      username = untrack(() => session.user?.username ?? '');
      password = '';
      errorKey = null;
      dialog.showModal();
      passwordField.focus();
    } else if (!open && dialog.open) {
      dialog.close();
    }
  });

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (busy) return;
    if (!username.trim() || !password) {
      errorKey = 'login.empty';
      return;
    }
    busy = true;
    errorKey = null;
    try {
      // The login field is read-only: only the same account can continue on this page,
      // so its unsaved input never ends up under someone else's session.
      const user = await login({ login: username.trim(), password });
      session.user = user;
      session.expired = false;
      if (user.mustChangePassword) await goto('/change-password');
      // Reload page data that failed while the session was expired; form state is kept.
      else await invalidateAll();
    } catch (error) {
      errorKey =
        error instanceof ApiError && error.status === 401 ? 'login.failed' : 'login.unavailable';
    } finally {
      busy = false;
    }
  }

  async function signOut() {
    logout();
    await goto('/login');
  }

  const label = 'mt-4 mb-1.5 block text-sm font-semibold';
</script>

<!-- Escape must not close it: without a valid session every request would fail. -->
<dialog
  bind:this={dialog}
  class="m-auto w-[min(26rem,calc(100%-2rem))] rounded-2xl bg-surface p-6 text-fg shadow-xl backdrop:bg-ink/60"
  aria-labelledby="session-expired-title"
  aria-describedby="session-expired-text"
  oncancel={(event) => event.preventDefault()}
>
  <h2 id="session-expired-title" class="text-lg font-semibold">{t('session.expiredTitle')}</h2>
  <p id="session-expired-text" class="mt-2 text-sm leading-relaxed">
    {t('session.expiredText')}
  </p>

  <form onsubmit={submit} novalidate>
    <label class={label} for="session-username">{t('login.login')}</label>
    <input
      id="session-username"
      class="field"
      autocomplete="username"
      readonly
      bind:value={username}
    />
    <label class={label} for="session-password">{t('login.password')}</label>
    <input
      id="session-password"
      class="field"
      type="password"
      autocomplete="current-password"
      bind:this={passwordField}
      bind:value={password}
      aria-invalid={errorKey ? true : undefined}
      aria-describedby={errorKey ? 'session-error' : undefined}
    />
    <p id="session-error" class="mt-2 min-h-5 text-sm text-danger-fg" role="alert">
      {errorKey ? t(errorKey) : ''}
    </p>
    <div class="mt-3 flex flex-wrap gap-2">
      <Button variant="primary" type="submit" aria-disabled={busy}>
        {busy ? t('login.loading') : t('login.submit')}
      </Button>
      <Button variant="text" disabled={busy} onclick={signOut}>{t('session.signOut')}</Button>
    </div>
  </form>
</dialog>
