<script lang="ts">
  import MoonIcon from '@lucide/svelte/icons/moon';
  import SunIcon from '@lucide/svelte/icons/sun';
  import { mode, toggleMode } from 'mode-watcher';
  import { m } from '$lib/paraglide/messages';
  import { Button } from './button';

  let { class: className }: { class?: string } = $props();
</script>

<Button
  variant="ghost"
  size="icon"
  class={className}
  aria-label={m.nav_theme()}
  title={m.nav_theme()}
  onclick={toggleMode}
>
  {#if mode.current === 'dark'}<SunIcon />{:else}<MoonIcon />{/if}
</Button>
