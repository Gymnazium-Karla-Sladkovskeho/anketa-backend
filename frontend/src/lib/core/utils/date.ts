import { getLocale } from '$lib/paraglide/runtime';

const languageTag = () => (getLocale() === 'cs' ? 'cs-CZ' : 'en-GB');

/** Date and time in the current interface language. */
export function formatDateTime(value: string): string {
  return new Date(value).toLocaleString(languageTag(), { dateStyle: 'medium', timeStyle: 'short' });
}

export function formatTime(value: string): string {
  return new Date(value).toLocaleTimeString(languageTag(), { timeStyle: 'short' });
}

/** Day and month, with the year only when it is not the current one. */
export function formatDay(value: string, now = Date.now()): string {
  const date = new Date(value);
  return date.toLocaleDateString(languageTag(), {
    day: 'numeric',
    month: 'long',
    year: date.getFullYear() === new Date(now).getFullYear() ? undefined : 'numeric'
  });
}

/** Whole calendar days from now until the date; 0 means today. */
export function daysUntil(value: string, now = Date.now()): number {
  const midnight = (time: number | string) => new Date(time).setHours(0, 0, 0, 0);
  return Math.round((midnight(value) - midnight(now)) / 86_400_000);
}
