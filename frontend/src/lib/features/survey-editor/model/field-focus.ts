import { tick } from 'svelte';

/**
 * Component-scoped registry for focusable fields in the survey editor.
 *
 * The editor validates its own dynamic questions instead of relying on native form validation.
 * Validation returns keys such as `title-q1` or `choice-q2`, and the editor needs to focus the
 * first invalid one. Those inputs live inside dynamic QuestionEditor children, so the parent
 * cannot bind each one with `bind:this`.
 *
 * Register a node with `use:registerField={key}`:
 * - on mount, the action stores the node in the Map;
 * - on destroy, it removes only its own entry (keys can be reused after a question is removed);
 * - `focus(key)` waits for the DOM update with `tick()`, finds the registered node, resolves a
 *   focusable child when the key points to a wrapper around a Button, then focuses and scrolls
 *   it into view.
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
