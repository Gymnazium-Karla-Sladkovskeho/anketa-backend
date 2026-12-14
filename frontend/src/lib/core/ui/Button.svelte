<script lang="ts">
  import type { Snippet } from 'svelte';
  import type { HTMLButtonAttributes } from 'svelte/elements';

  type Variant = 'primary' | 'secondary' | 'danger' | 'text' | 'ink';
  type Props = HTMLButtonAttributes & {
    variant?: Variant;
    /** Renders a link styled as a button. */
    href?: string;
    children: Snippet;
  };

  let {
    variant = 'secondary',
    href,
    type = 'button',
    class: className = '',
    children,
    ...rest
  }: Props = $props();

  // Each variant sets its own colours so that no two utilities compete for one property.
  const variants: Record<Variant, string> = {
    primary: 'border-transparent bg-action text-action-fg',
    secondary: 'border-line bg-row text-panel-fg',
    danger: 'border-danger-line bg-danger text-danger-fg',
    text: 'border-transparent bg-transparent text-inherit underline underline-offset-3',
    ink: 'border-transparent bg-ink text-white'
  };

  const classes = $derived([
    'inline-flex min-h-11 min-w-11 items-center justify-center gap-2 rounded-xl border',
    'px-4 py-2.5 text-center text-sm leading-snug font-semibold no-underline transition-[filter]',
    'hover:brightness-110 disabled:cursor-not-allowed disabled:opacity-50 motion-reduce:transition-none',
    variants[variant],
    className
  ]);
</script>

{#if href}
  <a {href} class={classes}>{@render children()}</a>
{:else}
  <button {type} class={classes} {...rest}>{@render children()}</button>
{/if}
