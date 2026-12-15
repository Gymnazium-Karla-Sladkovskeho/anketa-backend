<script lang="ts">
  import { tick } from 'svelte';
  import { goto } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import { i18n, t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { Brand, Button } from '$lib/core/ui';
  import { focusOnMount, passwordIssue } from '$lib/core/utils';
  import { changePassword } from '../api/auth.api';
  import { homeFor } from '../model/routes';
  import { session } from '../model/session.svelte';

  let password = $state('');
  let confirmation = $state('');
  let visible = $state(false);
  let status = $state<'idle' | 'saving' | 'success' | 'error'>('idle');
  let errorKey = $state<MessageKey | null>(null);
  let errorField = $state<'password' | 'confirmation' | null>(null);
  let expired = $state(false);
  let passwordInput = $state<HTMLInputElement>();
  let confirmationInput = $state<HTMLInputElement>();

  const requiresChange = $derived(session.user?.mustChangePassword === true);
  const home = $derived(session.user ? homeFor(session.user.role) : '/login');

  /** Returns the first problem with the entered passwords, or null when they can be sent. */
  function validate(): { field: 'password' | 'confirmation'; key: MessageKey } | null {
    const issue = passwordIssue(password);
    if (issue === 'short') return { field: 'password', key: 'password.tooShort' };
    if (issue === 'simple') return { field: 'password', key: 'password.tooSimple' };
    if (password !== confirmation) return { field: 'confirmation', key: 'password.mismatch' };
    return null;
  }

  function showExpired() {
    session.signOut();
    expired = true;
    password = '';
    confirmation = '';
    errorKey = 'password.expired';
    status = 'error';
  }

  async function focusField(field: 'password' | 'confirmation') {
    await tick();
    (field === 'password' ? passwordInput : confirmationInput)?.focus();
  }

  async function handleSubmit(event: SubmitEvent) {
    event.preventDefault();
    if (status === 'saving' || expired) return;
    errorKey = null;
    errorField = null;

    const problem = validate();
    if (problem) {
      status = 'error';
      errorField = problem.field;
      errorKey = problem.key;
      await focusField(problem.field);
      return;
    }
    if (!session.user) return showExpired();

    status = 'saving';
    try {
      await changePassword(password);
      password = '';
      confirmation = '';
      visible = false;
      status = 'success';
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) return showExpired();
      status = 'error';
      const rejected = error instanceof ApiError && error.status === 400;
      errorKey = rejected ? 'password.rejected' : 'password.failed';
      // The disabled fieldset dropped focus; put it back on the field to retry.
      await focusField('password');
    }
  }

  function signOut() {
    session.signOut();
    void goto('/login');
  }

  const label = 'mb-2 block text-[0.8rem] font-semibold';
  const input =
    'min-h-11 w-full rounded-lg border border-control bg-white px-3.5 py-2.5 text-ink focus:border-transparent focus:outline-2 focus:outline-control-focus aria-invalid:border-error';
  const headerButton = 'rounded-lg p-2.5 hover:bg-panel';
</script>

<svelte:head>
  <title>{t(requiresChange ? 'password.title' : 'password.action')} · Anketa GYKAS</title>
</svelte:head>

<div class="min-h-svh bg-paper px-6 py-4 text-ink sm:px-10 sm:py-6">
  <header class="mx-auto flex max-w-310 items-center justify-between gap-4">
    <Brand size="compact" />
    <div class="flex items-center gap-4 text-xs font-semibold">
      <button
        class={headerButton}
        aria-label={t('nav.language')}
        onclick={() => (i18n.locale = i18n.locale === 'cs' ? 'en' : 'cs')}
      >
        {i18n.locale === 'cs' ? 'EN' : 'CS'}
      </button>
      <button class={headerButton} onclick={signOut}>{t('nav.logout')}</button>
    </div>
  </header>

  <main class="mx-auto mt-12 mb-12 w-full max-w-100 sm:mt-[clamp(3rem,12svh,8rem)]">
    {#if status === 'success'}
      <div
        class="mb-6 grid size-12 place-items-center rounded-full bg-panel text-2xl text-success-fg"
        aria-hidden="true"
      >
        ✓
      </div>
      <h1
        class="mb-4 font-serif text-[1.8rem] leading-tight outline-none sm:text-[2rem]"
        use:focusOnMount
      >
        {t('password.successTitle')}
      </h1>
      <p class="mb-8 text-sm leading-relaxed text-ink-soft" role="status">
        {t('password.successText')}
      </p>
      <Button variant="ink" href={home} class="w-full">
        {t('password.continue')} <span aria-hidden="true">→</span>
      </Button>
    {:else}
      <h1 class="mb-4 font-serif text-[1.8rem] leading-tight sm:text-[2rem]">
        {t(requiresChange ? 'password.title' : 'password.action')}
      </h1>
      <p class="mb-8 text-sm leading-relaxed text-ink-soft">
        {t(requiresChange ? 'password.firstLogin' : 'password.description')}
      </p>

      <form onsubmit={handleSubmit} novalidate aria-busy={status === 'saving'}>
        <fieldset class="min-w-0" disabled={status === 'saving' || expired}>
          <label class={label} for="new-password">{t('password.new')}</label>
          <input
            id="new-password"
            class={input}
            type={visible ? 'text' : 'password'}
            autocomplete="new-password"
            bind:this={passwordInput}
            bind:value={password}
            aria-describedby={errorField === 'password'
              ? 'password-rules password-error'
              : 'password-rules'}
            aria-invalid={errorField === 'password' || undefined}
          />
          <ul
            id="password-rules"
            class="mt-3 mb-6 list-disc pl-4.5 text-xs leading-relaxed text-ink-soft"
          >
            <li>{t('password.lengthRule')}</li>
            <li>{t('password.varietyRule')}</li>
          </ul>

          <label class={label} for="confirm-password">{t('password.confirm')}</label>
          <input
            id="confirm-password"
            class={input}
            type={visible ? 'text' : 'password'}
            autocomplete="new-password"
            bind:this={confirmationInput}
            bind:value={confirmation}
            aria-describedby={errorField === 'confirmation' ? 'password-error' : undefined}
            aria-invalid={errorField === 'confirmation' || undefined}
          />
          <button
            class="mt-2 ml-auto block py-1.5 text-xs underline underline-offset-3"
            type="button"
            aria-pressed={visible}
            onclick={() => (visible = !visible)}
          >
            {t(visible ? 'password.hide' : 'password.show')}
          </button>

          <p id="password-error" class="mt-3 mb-4 min-h-6 text-[0.8rem] text-error" role="alert">
            {errorKey ? t(errorKey) : ''}
          </p>
          <Button variant="ink" type="submit" class="w-full">
            {t(status === 'saving' ? 'password.saving' : 'password.save')}
            <span aria-hidden="true">→</span>
          </Button>
        </fieldset>
      </form>

      {#if expired}
        <a class="mt-4 block text-center text-sm underline" href="/login">{t('login.submit')}</a>
      {:else if !requiresChange && status !== 'saving'}
        <a class="mt-4 block text-center text-sm underline" href={home}>{t('password.cancel')}</a>
      {/if}
    {/if}
  </main>
</div>
