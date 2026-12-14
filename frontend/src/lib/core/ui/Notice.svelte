<script lang="ts">
  import type { Snippet } from 'svelte';
  import { focusOnMount } from '../utils/focus';

  type Tone = 'error' | 'success' | 'info';
  let {
    tone = 'info',
    focus = false,
    class: className = '',
    children
  }: {
    tone?: Tone;
    /** Move focus here when shown; use for the outcome of something the user just did. */
    focus?: boolean;
    class?: string;
    children: Snippet;
  } = $props();

  const styles: Record<Tone, string> = {
    error: 'border-danger-line bg-danger text-danger-fg',
    success: 'border-line bg-success text-success-fg',
    info: 'border-line bg-panel text-panel-fg'
  };
  const icons: Record<Tone, string> = { error: '!', success: '✓', info: 'i' };
</script>

<div
  role={tone === 'error' ? 'alert' : 'status'}
  use:focusOnMount={focus}
  class={[
    'outline-none',
    'my-4 flex items-start gap-3 rounded-xl border p-4 text-sm leading-relaxed',
    styles[tone],
    className
  ]}
>
  <span
    aria-hidden="true"
    class="grid size-5 shrink-0 place-items-center rounded-full border border-current text-xs font-bold"
  >
    {icons[tone]}
  </span>
  <div class="min-w-0 flex-1">{@render children()}</div>
</div>
