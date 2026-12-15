import { tick } from 'svelte';

/** Moves keyboard focus to the element when enabled; adds tabindex only when needed. */
export function focusOnMount(node: HTMLElement, enabled = true) {
  const focus = (value: boolean) => {
    if (!value) return;
    if (!node.matches('input, select, textarea, button, a[href], [tabindex]')) {
      node.tabIndex = -1;
    }
    node.focus();
  };
  focus(enabled);
  return { update: focus };
}

/** Synchronises a native <dialog> in modal mode and focuses its [data-autofocus] child. */
export function modal(node: HTMLDialogElement, open: boolean) {
  const autofocus = () => {
    if (node.open) node.querySelector<HTMLElement>('[data-autofocus]')?.focus();
  };
  const sync = (value: boolean) => {
    if (value && !node.open) {
      node.showModal();
      autofocus();
      // The action can run before the dialog's children are mounted.
      queueMicrotask(autofocus);
    } else if (!value && node.open) {
      node.close();
    }
  };
  sync(open);
  return { update: sync };
}

/** Focuses the safe action in a confirmation box and returns focus to its opener. */
export function confirmFocus(node: HTMLElement) {
  const opener = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  const focusCancel = () => {
    if (node.isConnected) node.querySelector<HTMLElement>('[data-cancel]')?.focus();
  };
  focusCancel();
  // The action can run before the confirmation buttons are mounted.
  queueMicrotask(focusCancel);
  return {
    destroy() {
      setTimeout(() => {
        if (document.activeElement === document.body && opener?.isConnected) opener.focus();
      });
    }
  };
}

/**
 * Component-scoped registry for focusable fields, replacing document.getElementById.
 * Register fields with `use:registerField={id}` and focus them with `focus(id)`.
 */
export function createFieldFocus() {
  const fields = new Map<string, HTMLElement>();
  return {
    register(node: HTMLElement, key: string) {
      fields.set(key, node);
      return {
        destroy() {
          if (fields.get(key) === node) fields.delete(key);
        }
      };
    },
    async focus(key: string) {
      await tick();
      const node = fields.get(key);
      if (!node) return;
      const target = node.matches('input, select, textarea, button, a[href], [tabindex]')
        ? node
        : node.querySelector<HTMLElement>('input, select, textarea, button, a[href], [tabindex]');
      target?.focus({ preventScroll: true });
      target?.scrollIntoView({ block: 'center' });
    }
  };
}
