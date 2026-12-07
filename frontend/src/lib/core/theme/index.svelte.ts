/** Shared across role layouts; the initial preference continues to follow the system. */
export const themePreference = $state<{ mode: 'system' | 'light' | 'dark' }>({ mode: 'system' });
