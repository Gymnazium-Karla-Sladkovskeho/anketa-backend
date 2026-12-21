<script lang="ts">
  import { toggleLocale } from '$lib/core/i18n/index.svelte';
  import { m } from '$lib/paraglide/messages';
  import { getLocale } from '$lib/paraglide/runtime';
  import { Button } from './button';

  let { class: className }: { class?: string } = $props();
</script>

<Button
  variant="ghost"
  size="icon"
  class={className}
  aria-label={m.nav_language()}
  title={m.nav_language()}
  onclick={toggleLocale}
>
  {getLocale() === 'cs' ? 'EN' : 'CS'}
</Button>
