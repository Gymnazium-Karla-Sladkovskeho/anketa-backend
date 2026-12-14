import { i18n } from '$lib/core/i18n/index.svelte';

/** Date and time in the current interface language. */
export function formatDateTime(value: string): string {
  return new Date(value).toLocaleString(i18n.locale === 'cs' ? 'cs-CZ' : 'en-GB');
}
