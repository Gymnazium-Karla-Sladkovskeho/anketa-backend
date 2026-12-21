import { tick } from 'svelte';

/** After a failed validation: moves focus to the first field marked with aria-invalid. */
export async function focusFirstInvalid(form: HTMLElement) {
  await tick();
  const field = form.querySelector<HTMLElement>('[aria-invalid="true"]');
  field?.focus({ preventScroll: true });
  field?.scrollIntoView({ block: 'center' });
}
