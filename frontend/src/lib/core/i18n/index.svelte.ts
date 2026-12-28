import { getLocale, overwriteGetLocale, setLocale, type Locale } from '$lib/paraglide/runtime';

/**
 * Paraglide reloads the page when the language changes, which would drop unsaved forms.
 * Reading the locale from a rune instead makes every `m.message()` call in a template update
 * in place.
 */
let locale = $state<Locale>(getLocale());
overwriteGetLocale(() => locale);

export function toggleLocale() {
  const next: Locale = locale === 'cs' ? 'en' : 'cs';
  void setLocale(next, { reload: false }); // remembers the choice in localStorage
  locale = next;
}
