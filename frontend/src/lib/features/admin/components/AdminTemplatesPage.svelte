<script lang="ts">
  import { onMount } from 'svelte';
  import { t } from '$lib/core/i18n/index.svelte';
  import { templatesApi } from '$lib/features/templates';
  import type { TemplateSummary } from '$lib/core/api/contracts';
  let query = $state('');
  const normalize = (s: string) => s.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
  let templates = $state<TemplateSummary[]>([]);
  const visibleTemplates = $derived(
    templates.filter((template) => normalize(template.name).includes(normalize(query)))
  );
  let loading = $state(true),
    failed = $state(false),
    busy = $state(false),
    error = $state(false);
  let confirming = $state<number | null>(null);
  async function load() {
    loading = true;
    failed = false;
    try {
      templates = await templatesApi.listGlobal();
    } catch {
      failed = true;
    } finally {
      loading = false;
    }
  }
  onMount(load);
  async function remove(id: number) {
    if (busy) return;
    busy = true;
    error = false;
    try {
      await templatesApi.remove(id, true);
      templates = templates.filter((item) => item.id !== id);
      confirming = null;
    } catch {
      error = true;
    } finally {
      busy = false;
    }
  }
</script>

<svelte:head><title>{t('templates.global')} · Anketa GYKAS</title></svelte:head>
<main class="admin-page">
  <h1>{t('templates.global')}</h1>
  <p class="hint">{t('admin.globalHint')}</p>
  <div class="toolbar">
    <a class="button primary ui-action ui-action--primary" href="/admin/templates/create">
      ＋ {t('editor.newTemplate')}
    </a>
  </div>
  {#if error}<p class="feedback" role="alert">{t('templates.deleteFailed')}</p>{/if}
  <label>{t('ui.searchTemplates')}<input type="search" bind:value={query} /></label>
  <section class="panel" aria-busy={loading}>
    {#if loading}<p role="status">{t('admin.busy')}</p>
    {:else if failed}<p role="alert">{t('admin.loadFailed')}</p>
      <button class="ui-action ui-action--secondary" onclick={load}>
        {t('admin.retry')}
      </button>
    {:else}{#each visibleTemplates as template (template.id)}<article class="item">
          <h3>{template.name}</h3>
          <div class="actions">
            <a
              class="button ui-action ui-action--secondary"
              href={`/admin/templates/${template.id}/edit`}
            >
              {t('admin.edit')}
            </a><button
              class="ui-action ui-action--danger"
              disabled={busy}
              onclick={() => (confirming = template.id)}
            >
              {t('admin.delete')}
            </button>
          </div>
          {#if confirming === template.id}<p>{t('templates.deleteConfirm')}</p>
            <div class="actions">
              <button
                disabled={busy}
                class="danger ui-action ui-action--danger"
                onclick={() => remove(template.id)}
              >
                {t('admin.confirm')}
              </button><button
                class="ui-action ui-action--secondary"
                disabled={busy}
                onclick={() => (confirming = null)}
              >
                {t('admin.cancel')}
              </button>
            </div>{/if}
        </article>{:else}<p class="empty">
          {t(query ? 'admin.empty' : 'templates.empty')}
        </p>{/each}{/if}
  </section>
</main>
