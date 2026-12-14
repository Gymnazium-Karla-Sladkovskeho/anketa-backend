/**
 * Svelte action: moves keyboard focus to the element when it appears. Used for the result of
 * an action (saved, failed, new credentials), so keyboard and screen-reader users land on it
 * instead of on <body> after the submitting button was disabled.
 */
export function focusOnMount(node: HTMLElement, enabled = true) {
  if (!enabled) return;
  if (!node.hasAttribute('tabindex')) node.tabIndex = -1;
  node.focus();
}
