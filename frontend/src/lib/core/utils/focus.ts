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
