import { beforeNavigate, goto } from '$app/navigation';
import { page } from '$app/state';
import { m } from '$lib/paraglide/messages';

/** Asks before leaving a page with unsaved changes. Call while a component initialises. */
export function guardUnsaved(isDirty: () => boolean) {
  beforeNavigate((navigation) => {
    if (!isDirty()) return;
    // Closing the tab shows the browser's own dialog.
    if (navigation.type === 'leave') navigation.cancel();
    else if (!window.confirm(m.ui_discard_confirm())) navigation.cancel();
  });
}

/** Keeps view state such as the open tab in the URL, so the back button restores it. */
export async function setSearchParam(name: string, value: string): Promise<void> {
  const url = new URL(page.url);
  url.searchParams.set(name, value);
  await goto(url, { replaceState: true, keepFocus: true, noScroll: true }).catch(() => {});
}
