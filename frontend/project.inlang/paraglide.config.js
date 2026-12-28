import { defineConfig } from '@inlang/paraglide-js';

// Shared by the Vite plugin and `npm run i18n`.
export default defineConfig({
  outdir: './src/lib/paraglide',
  strategy: ['localStorage', 'baseLocale'],
  // These defaults differ between dev, build and the CLI. They write to the same folder,
  // so a build would break a running dev server.
  outputStructure: 'locale-modules',
  emitTsDeclarations: true
});
