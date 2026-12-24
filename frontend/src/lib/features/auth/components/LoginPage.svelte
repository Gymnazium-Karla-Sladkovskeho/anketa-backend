<script lang="ts">
  import { tick } from 'svelte';
  import ArrowRightIcon from '@lucide/svelte/icons/arrow-right';
  import { goto } from '$app/navigation';
  import schoolPattern from '$lib/assets/school-pattern.svg';
  import { ApiError } from '$lib/core/api';
  import { Brand, FormError, LocaleButton, ThemeButton } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import { m } from '$lib/paraglide/messages';
  import { login as loginRequest } from '../api/auth.api';
  import { homeFor } from '../model/routes';
  import { session } from '../model/session.svelte';
  import type { User } from '../model/types';

  let login = $state('');
  let password = $state('');
  let loading = $state(false);
  let error = $state<(() => string) | null>(null);
  let loginInput = $state<HTMLElement | null>(null);
  let passwordInput = $state<HTMLElement | null>(null);

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (loading) return;
    if (!login.trim() || !password) {
      error = m.login_empty;
      (login.trim() ? passwordInput : loginInput)?.focus();
      return;
    }

    loading = true;
    error = null;
    let user: User;
    try {
      user = await loginRequest({ login: login.trim(), password });
    } catch (e) {
      error = e instanceof ApiError && e.status === 401 ? m.login_failed : m.login_unavailable;
      loading = false;
      // The disabled fields dropped focus; put it back where the user retries.
      await tick();
      passwordInput?.focus();
      return;
    }
    session.signIn(user);
    // The user is signed in; a failed navigation must not look like a failed login.
    await goto(homeFor(user.role)).catch(() => {});
    loading = false;
  }
</script>

<svelte:head><title>{m.login_submit()} · Anketa GYKAS</title></svelte:head>

<main class="min-h-svh md:grid md:grid-cols-[1.2fr_1fr]">
  <!-- Branding column, shown on wide screens only. -->
  <section
    class="relative isolate flex flex-col justify-between overflow-hidden bg-header p-10 text-sm text-header-foreground max-md:hidden"
    aria-label={m.brand_school()}
  >
    <div
      class="pointer-events-none absolute inset-0 -z-10 [mask-image:radial-gradient(ellipse_at_center,transparent_12%,#000_78%)] bg-size-[740px_auto] bg-center opacity-20"
      style:background-image={`url("${schoolPattern}")`}
    ></div>
    <span>{m.brand_school()}</span>
    <div class="self-center py-20"><Brand size="hero" /></div>
    <p>{m.brand_description()}</p>
  </section>

  <section class="relative flex items-center justify-center px-6 py-24 max-md:min-h-svh">
    <div class="absolute top-4 right-4 flex">
      <LocaleButton />
      <ThemeButton />
    </div>

    <div class="w-full max-w-xs">
      <div class="mb-10 md:hidden"><Brand /></div>
      <h1 class="text-2xl font-semibold tracking-tight sm:text-3xl">{m.login_heading()}</h1>
      <p class="mt-1.5 mb-8 text-muted-foreground">{m.login_description()}</p>

      <form onsubmit={submit} novalidate aria-busy={loading}>
        <Field.Group class="gap-5">
          <Field.Field>
            <Field.Label for="login">{m.login_login()}</Field.Label>
            <Input
              id="login"
              autocomplete="username"
              disabled={loading}
              bind:ref={loginInput}
              bind:value={login}
              aria-invalid={!!error}
            />
          </Field.Field>
          <Field.Field>
            <Field.Label for="password">{m.login_password()}</Field.Label>
            <Input
              id="password"
              type="password"
              autocomplete="current-password"
              disabled={loading}
              bind:ref={passwordInput}
              bind:value={password}
              aria-invalid={!!error}
            />
          </Field.Field>
          <FormError text={error?.()} />
          <Button type="submit" disabled={loading}>
            {loading ? m.login_loading() : m.login_submit()}
            <ArrowRightIcon />
          </Button>
        </Field.Group>
      </form>
      <p class="mt-5 text-sm text-muted-foreground">{m.login_help()}</p>
    </div>
  </section>
</main>
