import { paraglideVitePlugin } from '@inlang/paraglide-js';
import tailwindcss from '@tailwindcss/vite';
import adapter from '@sveltejs/adapter-auto';
import { sveltekit } from '@sveltejs/kit/vite';
import { defineConfig, loadEnv } from 'vite';

export default defineConfig(({ mode }) => {
  // The backend serves every route under /api (ADR-0003), so the dev proxy forwards paths unchanged.
  const { API_PROXY_TARGET = 'http://localhost:8080' } = loadEnv(mode, '.', 'API_PROXY_TARGET');
  return {
    server: {
      proxy: { '/api': { target: API_PROXY_TARGET, changeOrigin: true } }
    },
    plugins: [
      tailwindcss(),
      paraglideVitePlugin({ project: './project.inlang' }),
      sveltekit({
        compilerOptions: {
          // Force runes mode for the project, except for libraries. Can be removed in svelte 6.
          runes: ({ filename }) =>
            filename.split(/[/\\]/).includes('node_modules') ? undefined : true
        },

        // adapter-auto only supports some environments, see https://svelte.dev/docs/kit/adapter-auto for a list.
        // If your environment is not supported, or you settled on a specific environment, switch out the adapter.
        // See https://svelte.dev/docs/kit/adapters for more information about adapters.
        adapter: adapter()
      })
    ]
  };
});
