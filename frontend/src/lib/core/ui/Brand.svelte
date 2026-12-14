<script lang="ts">
  import bell from '$lib/assets/bell.svg';
  import wordmark from '$lib/assets/text.svg';

  /** compact: bell only (headers); default: bell and wordmark; hero: large login variant. */
  let { size = 'default' }: { size?: 'compact' | 'default' | 'hero' } = $props();

  // The SVGs are used as masks so that they take the current text colour.
  const mask = '[mask-position:center] [mask-repeat:no-repeat] [mask-size:contain] bg-current';
</script>

<span
  class={['inline-flex gap-4', size === 'hero' ? 'items-start' : 'items-center']}
  role="img"
  aria-label={size === 'compact' ? 'GYKAS' : 'Anketa GYKAS'}
>
  <span
    class={[
      mask,
      'block shrink-0 sm:order-2',
      size === 'compact' && 'h-8 w-6.5',
      size === 'default' && 'h-16 w-11',
      size === 'hero' && 'h-22 w-18'
    ]}
    style:mask-image={`url("${bell}")`}
    aria-hidden="true"
  ></span>
  {#if size !== 'compact'}
    <span
      class={['flex', size === 'hero' ? 'flex-col-reverse gap-2' : 'flex-col']}
      aria-hidden="true"
    >
      <span
        class={[
          'leading-tight tracking-wide',
          size === 'hero' ? 'font-sans text-[1.8rem]' : 'font-serif text-[1.3rem]'
        ]}
      >
        Anketa
      </span>
      <span
        class={[
          mask,
          'block aspect-[4.6] w-[3.2em]',
          size === 'hero' ? 'text-[clamp(4rem,7vw,7rem)]' : 'text-[3.8rem]'
        ]}
        style:mask-image={`url("${wordmark}")`}
      ></span>
    </span>
  {/if}
</span>
