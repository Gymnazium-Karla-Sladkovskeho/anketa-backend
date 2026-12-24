import { browser } from '$app/environment';

/**
 * sessionStorage that never throws. The browser may block access to it, and its content can be
 * edited or left over from an older version, so everything read from it is checked.
 */
export function readStored<T>(key: string, isValid: (value: unknown) => value is T): T | null {
  if (!browser) return null;
  try {
    const value: unknown = JSON.parse(sessionStorage.getItem(key) ?? 'null');
    if (isValid(value)) return value;
  } catch {
    // Blocked storage or malformed JSON: the same as nothing stored.
  }
  removeStored(key);
  return null;
}

export function writeStored(key: string, value: unknown) {
  try {
    sessionStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Without storage the session still works, it only ends with a reload.
  }
}

export function removeStored(key: string) {
  try {
    sessionStorage.removeItem(key);
  } catch {
    // Nothing could have been stored.
  }
}
