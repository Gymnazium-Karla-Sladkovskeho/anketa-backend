<script lang="ts">
  import { tick } from 'svelte';
  import { goto } from '$app/navigation';
  import schoolPattern from '$lib/assets/school-pattern.svg';
  import { ApiError } from '$lib/core/api';
  import { i18n, t } from '$lib/core/i18n/index.svelte';
  import type { MessageKey } from '$lib/core/i18n/index.svelte';
  import { Brand, Button } from '$lib/core/ui';
  import { login as loginRequest } from '../api/auth.api';
  import { homeFor } from '../model/routes';
  import { session } from '../model/session.svelte';
  import type { User } from '../model/types';

  let login = $state('');
  let password = $state('');
  let status = $state<'idle' | 'loading' | 'error'>('idle');
  let errorKey = $state<MessageKey | null>(null);
  let loginInput: HTMLInputElement;
  let passwordInput: HTMLInputElement;

  async function focusField(field: 'login' | 'password') {
    await tick();
    (field === 'login' ? loginInput : passwordInput)?.focus();
  }

  async function handleSubmit(event: SubmitEvent) {
    event.preventDefault();
    if (!login.trim() || !password) {
      status = 'error';
      errorKey = 'login.empty';
      await focusField(!login.trim() ? 'login' : 'password');
      return;
    }

    status = 'loading';
    errorKey = null;
    let user: User;
    try {
      user = await loginRequest({ login: login.trim(), password });
    } catch (error) {
      status = 'error';
      errorKey =
        error instanceof ApiError && error.status === 401 ? 'login.failed' : 'login.unavailable';
      // The disabled fieldset dropped focus; put it back where the user retries.
      await focusField('password');
      return;
    }

    session.signIn(user);
    await goto(user.mustChangePassword ? '/change-password' : homeFor(user.role));
  }

  const label = 'mt-5 mb-2 block text-xs font-semibold';
  const input =
    'h-11 w-full rounded-md border border-control bg-white px-3 py-2.5 text-ink focus:border-transparent focus:outline-2 focus:outline-control-focus';
</script>

<svelte:head><title>{t('login.submit')} · Anketa GYKAS</title></svelte:head>

<main class="min-h-svh sm:grid sm:grid-cols-[56%_44%]">
  <!-- Branding column, shown on wide screens only. -->
  <section
    class="relative isolate hidden flex-col justify-between overflow-hidden bg-ink px-12 py-10 text-white sm:flex"
    aria-label={t('brand.school')}
  >
    <div
      class="pointer-events-none absolute inset-0 -z-10 [mask-image:radial-gradient(ellipse_at_center,transparent_12%,#000_78%)] bg-size-[740px_auto] bg-center opacity-20"
      style:background-image={`url("${schoolPattern}")`}
    ></div>
    <div
      class="pointer-events-none absolute inset-0 -z-10 bg-linear-to-b from-ink/60 via-transparent via-18% to-ink/60"
    ></div>
    <span class="text-xs tracking-wide text-on-ink">{t('brand.school')}</span>
    <div class="self-center py-20"><Brand size="hero" /></div>
    <p class="text-xs tracking-wide text-on-ink">{t('brand.description')}</p>
  </section>

  <section
    class="relative flex min-h-svh items-center justify-center px-6 py-24 sm:min-h-0 sm:px-10"
  >
    <button
      class="absolute top-5 right-5 flex gap-2.5 p-2 text-xs font-semibold sm:top-8 sm:right-10"
      aria-label={t('nav.language')}
      onclick={() => (i18n.locale = i18n.locale === 'cs' ? 'en' : 'cs')}
    >
      {i18n.locale === 'cs' ? 'EN' : 'CS'} <span aria-hidden="true">↗</span>
    </button>

    <div class="w-full max-w-80">
      <div class="mb-12 sm:hidden"><Brand /></div>
      <h1 class="mb-3 font-serif text-[1.65rem] leading-tight sm:text-[2rem]">
        {t('login.heading')}
      </h1>
      <p class="mb-9 text-sm text-ink-muted">{t('login.description')}</p>

      <form onsubmit={handleSubmit} aria-busy={status === 'loading'}>
        <fieldset class="min-w-0" disabled={status === 'loading'}>
          <label class={label} for="login">{t('login.login')}</label>
          <input
            id="login"
            class={input}
            type="text"
            autocomplete="username"
            bind:this={loginInput}
            bind:value={login}
            aria-invalid={status === 'error' || undefined}
            aria-describedby={status === 'error' ? 'login-error' : undefined}
          />
          <label class={label} for="password">{t('login.password')}</label>
          <input
            id="password"
            class={input}
            type="password"
            autocomplete="current-password"
            bind:this={passwordInput}
            bind:value={password}
            aria-invalid={status === 'error' || undefined}
            aria-describedby={status === 'error' ? 'login-error' : undefined}
          />
          <p id="login-error" class="my-2.5 min-h-6 text-xs text-error" role="alert">
            {errorKey ? t(errorKey) : ''}
          </p>
          <Button variant="ink" type="submit" class="w-full" disabled={status === 'loading'}>
            {status === 'loading' ? t('login.loading') : t('login.submit')}
            <span aria-hidden="true">→</span>
          </Button>
        </fieldset>
      </form>
      <p class="mt-5 text-xs leading-relaxed text-ink-muted">{t('login.help')}</p>
    </div>

    <p class="absolute bottom-6 text-[0.65rem] text-ink-muted sm:hidden">{t('brand.school')}</p>
  </section>
</main>
