<script lang="ts">
  import { toast } from 'svelte-sonner';
  import { ApiError } from '$lib/core/api';
  import { FormError, PageHeader } from '$lib/core/ui';
  import { Button } from '$lib/core/ui/button';
  import * as Card from '$lib/core/ui/card';
  import * as Field from '$lib/core/ui/field';
  import { Input } from '$lib/core/ui/input';
  import { Switch } from '$lib/core/ui/switch';
  import { focusFirstInvalid, passwordIssue } from '$lib/core/utils';
  import { m } from '$lib/paraglide/messages';
  import { changePassword } from '../api/auth.api';
  import { session } from '../model/session.svelte';

  let password = $state('');
  let confirmation = $state('');
  let visible = $state(false);
  let saving = $state(false);
  // Errors are message functions, so they follow a language change.
  let passwordError = $state<(() => string) | null>(null);
  let confirmationError = $state<(() => string) | null>(null);
  let formError = $state<(() => string) | null>(null);
  let form: HTMLFormElement;

  function validate(): boolean {
    const issue = passwordIssue(password);
    passwordError = null;
    confirmationError = null;
    if (issue === 'short') passwordError = m.password_too_short;
    else if (issue === 'simple') passwordError = m.password_too_simple;
    else if (password !== confirmation) confirmationError = m.password_mismatch;
    return !passwordError && !confirmationError;
  }

  async function submit(event: SubmitEvent) {
    event.preventDefault();
    if (saving) return;
    formError = null;
    if (!validate()) {
      return focusFirstInvalid(form);
    }

    saving = true;
    try {
      await changePassword(password);
      password = '';
      confirmation = '';
      toast.success(m.password_success_title(), { description: m.password_success_text() });
    } catch (error) {
      const rejected = error instanceof ApiError && error.status === 400;
      formError = rejected ? m.password_rejected : m.password_failed;
    } finally {
      saving = false;
    }
  }
</script>

<PageHeader title={m.nav_account()} hint={session.user?.name} />

<Card.Root class="max-w-lg">
  <Card.Header><Card.Title>{m.password_action()}</Card.Title></Card.Header>
  <Card.Content>
    <form bind:this={form} onsubmit={submit} novalidate>
      <Field.Group>
        <Field.Field data-invalid={!!passwordError}>
          <Field.Label for="new-password">{m.password_new()}</Field.Label>
          <Input
            id="new-password"
            type={visible ? 'text' : 'password'}
            autocomplete="new-password"
            bind:value={password}
            aria-invalid={!!passwordError}
            aria-describedby={passwordError ? 'password-rules password-error' : 'password-rules'}
          />
          <Field.Description id="password-rules">
            {m.password_length_rule()}
            {m.password_variety_rule()}
          </Field.Description>
          {#if passwordError}<Field.Error id="password-error">{passwordError()}</Field.Error>{/if}
        </Field.Field>
        <Field.Field data-invalid={!!confirmationError}>
          <Field.Label for="confirm-password">{m.password_confirm()}</Field.Label>
          <Input
            id="confirm-password"
            type={visible ? 'text' : 'password'}
            autocomplete="new-password"
            bind:value={confirmation}
            aria-invalid={!!confirmationError}
            aria-describedby={confirmationError ? 'confirmation-error' : undefined}
          />
          {#if confirmationError}<Field.Error id="confirmation-error">
              {confirmationError()}
            </Field.Error>{/if}
        </Field.Field>
        <Field.Field orientation="horizontal">
          <Switch id="show-passwords" bind:checked={visible} />
          <Field.Label for="show-passwords">{m.password_show()}</Field.Label>
        </Field.Field>
        <FormError text={formError?.()} />
        <Button type="submit" class="self-start max-sm:w-full" disabled={saving}>
          {saving ? m.password_saving() : m.password_save()}
        </Button>
      </Field.Group>
    </form>
  </Card.Content>
</Card.Root>
