import { m } from '$lib/paraglide/messages';

/** Message for a failed template save, shared by both editors. */
export function templateSaveError(status: number): () => string {
  if (status === 401) return m.editor_expired;
  // Empty fields are caught before sending, so a 400 usually means that the name is taken.
  if (status === 400) return m.editor_template_rejected;
  return m.editor_template_save_failed;
}
