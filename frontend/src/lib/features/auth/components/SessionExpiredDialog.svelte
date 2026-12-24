<script lang="ts">
  import { invalidateAll } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import { FormError } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as Dialog from '$lib/core/ui/dialog';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import { m } from '$lib/paraglide/messages';
  import { login } from '../api/auth.api';
  import { session } from '../model/session.svelte';
  import { signOut } from '../model/sign-out';

  /**
   * Asks for the password again when the backend rejects the token. The page underneath
   * stays mounted, so a half-filled form survives; after signing in the user saves again.
   */
  const open = $derived(session.expired && session.user !== null);

  let password = $state('');
  let busy = $state(false);
  let error = $state<(() => string) | null>(null);

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (busy || !session.user) return;
    if (!password) {
      error = m.login_empty;
      return;
    }
    busy = true;
    error = null;
    try {
      // Only the same account can continue on this page, so its unsaved input never ends up
      // under someone else's session.
      const user = await login({ login: session.user.username, password });
      session.signIn(user);
      password = '';
    } catch (e) {
      error = e instanceof ApiError && e.status === 401 ? m.login_failed : m.login_unavailable;
      return;
    } finally {
      busy = false;
    }
    // Reload page data that failed while the session was expired; form state is kept.
    await invalidateAll().catch(() => {});
  }

  async function leave() {
    password = '';
    error = null;
    await signOut();
  }
</script>

<!-- It must not close by itself: without a valid session every request would fail. -->
<Dialog.Root {open}>
  <Dialog.Content
    showCloseButton={false}
    escapeKeydownBehavior="ignore"
    interactOutsideBehavior="ignore"
  >
    <Dialog.Header>
      <Dialog.Title>{m.session_expired_title()}</Dialog.Title>
      <Dialog.Description>{m.session_expired_text()}</Dialog.Description>
    </Dialog.Header>
    <form class="grid gap-5" onsubmit={submit} novalidate>
      <Field.Field>
        <Field.Label for="session-username">{m.login_login()}</Field.Label>
        <Input
          id="session-username"
          autocomplete="username"
          readonly
          value={session.user?.username}
        />
      </Field.Field>
      <Field.Field>
        <Field.Label for="session-password">{m.login_password()}</Field.Label>
        <Input
          id="session-password"
          type="password"
          autocomplete="current-password"
          autofocus
          bind:value={password}
          aria-invalid={!!error}
        />
      </Field.Field>
      <FormError text={error?.()} />
      <Dialog.Footer>
        <Button variant="outline" disabled={busy} onclick={leave}>{m.session_sign_out()}</Button>
        <Button type="submit" disabled={busy}>
          {busy ? m.login_loading() : m.login_submit()}
        </Button>
      </Dialog.Footer>
    </form>
  </Dialog.Content>
</Dialog.Root>
