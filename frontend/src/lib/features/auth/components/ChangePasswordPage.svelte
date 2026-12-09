<script lang="ts">
  import { goto } from '$app/navigation';
  import { ApiError } from '$lib/core/api';
  import { Brand, Button } from '$lib/core/ui';
  import { i18n, t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { passwordIssue } from '$lib/core/utils/password';
  import { changePassword } from '../api/auth.api';
  import { session, logout } from '../model/session.svelte';
  import { homeFor } from '../model/routes';

  let password = $state('');
  let confirmation = $state('');
  let visible = $state(false);
  let status = $state<'idle' | 'saving' | 'success' | 'error'>('idle');
  let errorKey = $state<MessageKey | null>(null);
  let errorField = $state<'password' | 'confirmation' | null>(null);
  let expired = $state(false);
  const requiresChange = $derived(session.user?.mustChangePassword === true);
  const home = $derived(session.user ? homeFor(session.user.role) : '/login');

  async function handleSubmit(event: SubmitEvent) {
    event.preventDefault();
    if (status === 'saving' || expired) return;
    errorKey = null;
    errorField = null;

    const issue = passwordIssue(password);
    if (issue || password !== confirmation) {
      status = 'error';
      errorField = issue ? 'password' : 'confirmation';
      errorKey =
        issue === 'short'
          ? 'password.tooShort'
          : issue === 'simple'
            ? 'password.tooSimple'
            : 'password.mismatch';
      return;
    }

    const user = session.user;
    if (!user) {
      expired = true;
      errorKey = 'password.expired';
      status = 'error';
      return;
    }

    status = 'saving';
    try {
      await changePassword(password);
      if (session.user !== user) return;
      password = '';
      confirmation = '';
      visible = false;
      status = 'success';
    } catch (error) {
      status = 'error';
      if (error instanceof ApiError && error.status === 401) {
        logout();
        expired = true;
        password = '';
        confirmation = '';
        errorKey = 'password.expired';
      } else {
        errorKey =
          error instanceof ApiError && error.status === 400
            ? 'password.rejected'
            : 'password.failed';
      }
    }
  }

  function signOut() {
    logout();
    void goto('/login');
  }
</script>

<svelte:head>
  <title>{t(requiresChange ? 'password.title' : 'password.action')} · Anketa GYKAS</title>
</svelte:head>

<div class="password-page">
  <header>
    <Brand compact />
    <div class="header-actions">
      <button
        aria-label={t('nav.language')}
        onclick={() => (i18n.locale = i18n.locale === 'cs' ? 'en' : 'cs')}
      >
        {i18n.locale === 'cs' ? 'EN' : 'CS'}
      </button>
      <button onclick={signOut}>{t('nav.logout')}</button>
    </div>
  </header>
  <main>
    {#if status === 'success'}
      <div class="success-icon" aria-hidden="true">✓</div>
      <h1>{t('password.successTitle')}</h1>
      <p class="description" role="status">{t('password.successText')}</p>
      <a class="continue" href={home}>
        {t('password.continue')} <span aria-hidden="true">→</span>
      </a>
    {:else}
      <h1>{t(requiresChange ? 'password.title' : 'password.action')}</h1>
      <p class="description">
        {t(requiresChange ? 'password.firstLogin' : 'password.description')}
      </p>
      <form onsubmit={handleSubmit} novalidate aria-busy={status === 'saving'}>
        <fieldset disabled={status === 'saving' || expired}>
          <label for="new-password">{t('password.new')}</label>
          <input
            id="new-password"
            name="new-password"
            type={visible ? 'text' : 'password'}
            autocomplete="new-password"
            bind:value={password}
            aria-describedby={errorField === 'password'
              ? 'password-rules password-error'
              : 'password-rules'}
            aria-invalid={errorField === 'password' || undefined}
          />
          <ul id="password-rules">
            <li>{t('password.lengthRule')}</li>
            <li>{t('password.varietyRule')}</li>
          </ul>
          <label for="confirm-password">{t('password.confirm')}</label>
          <input
            id="confirm-password"
            name="confirm-password"
            type={visible ? 'text' : 'password'}
            autocomplete="new-password"
            bind:value={confirmation}
            aria-describedby={errorField === 'confirmation' ? 'password-error' : undefined}
            aria-invalid={errorField === 'confirmation' || undefined}
          />
          <button
            class="visibility"
            type="button"
            aria-pressed={visible}
            onclick={() => (visible = !visible)}
          >
            {t(visible ? 'password.hide' : 'password.show')}
          </button>
          <p id="password-error" class="error" role="alert">
            {errorKey ? t(errorKey) : ''}
          </p>
          <Button type="submit" class="w-full" disabled={status === 'saving' || expired}>
            {t(status === 'saving' ? 'password.saving' : 'password.save')}
            <span aria-hidden="true">→</span>
          </Button>
        </fieldset>
      </form>
      {#if expired}<a class="sign-in" href="/login">{t('login.submit')}</a>
      {:else if !requiresChange && status !== 'saving'}<a class="sign-in" href={home}>
          {t('password.cancel')}
        </a>{/if}
    {/if}
  </main>
</div>

<style>
  .password-page {
    min-height: 100svh;
    background: #fafbf9;
    color: var(--ink);
    padding: 1.5rem 2.5rem;
  }
  header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 1rem;
    max-width: 1240px;
    margin: auto;
  }
  .header-actions {
    display: flex;
    align-items: center;
    gap: 1rem;
    font-size: 0.75rem;
    font-weight: 600;
  }
  .header-actions button {
    padding: 0.6rem;
    border-radius: 0.5rem;
  }
  .header-actions button:hover {
    background: #e4ece6;
  }
  main {
    width: 100%;
    max-width: 25rem;
    margin: clamp(3rem, 12svh, 8rem) auto 3rem;
  }
  h1 {
    font:
      2rem/1.2 Georgia,
      serif;
    margin-bottom: 1rem;
  }
  .description {
    color: #627680;
    font-size: 0.9rem;
    line-height: 1.7;
    margin-bottom: 2rem;
  }
  fieldset {
    min-width: 0;
    border: 0;
    padding: 0;
  }
  label {
    display: block;
    font-size: 0.8rem;
    font-weight: 600;
    margin-bottom: 0.5rem;
  }
  input {
    width: 100%;
    min-height: 2.9rem;
    border: 1px solid #9aaab2;
    border-radius: 0.5rem;
    background: white;
    color: var(--ink);
    padding: 0.7rem 0.85rem;
  }
  input:focus {
    outline: 2px solid #6b9696;
    border-color: transparent;
  }
  input[aria-invalid='true'] {
    border-color: #a12f39;
  }
  ul {
    padding-left: 1.1rem;
    margin: 0.7rem 0 1.5rem;
    color: #627680;
    font-size: 0.75rem;
    line-height: 1.7;
    list-style: disc;
  }
  .visibility {
    display: block;
    margin: 0.5rem 0 0 auto;
    padding: 0.4rem 0;
    font-size: 0.75rem;
    text-decoration: underline;
    text-underline-offset: 3px;
  }
  .error {
    color: #a12f39;
    font-size: 0.8rem;
    line-height: 1.5;
    min-height: 1.5rem;
    margin: 0.7rem 0 1rem;
  }
  .continue {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 1rem;
    min-height: 2.9rem;
    padding: 0.75rem 1rem;
    border-radius: 0.75rem;
    background: var(--ink);
    color: white;
    font-size: 0.9rem;
    font-weight: 600;
  }
  .success-icon {
    display: grid;
    place-items: center;
    width: 3rem;
    height: 3rem;
    margin-bottom: 1.5rem;
    border-radius: 50%;
    background: #e4ece6;
    color: #27673f;
    font-size: 1.5rem;
  }
  .sign-in {
    display: block;
    margin-top: 1rem;
    text-align: center;
    font-size: 0.85rem;
    text-decoration: underline;
  }
  @media (max-width: 700px) {
    .password-page {
      padding: 1rem 1.5rem;
    }
    h1 {
      font-size: 1.8rem;
    }
    main {
      margin-top: 3rem;
    }
  }
</style>
