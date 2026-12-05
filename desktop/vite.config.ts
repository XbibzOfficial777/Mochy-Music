import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'node:path';

// Run: npx vite build from desktop/
// Entry: renderer/index.html → output: dist/renderer/
export default defineConfig({
  plugins: [react()],
  root: path.resolve(process.cwd(), 'renderer'),
  outDir: path.resolve(process.cwd(), 'renderer/dist'),
  base: './',
  build: {
    emptyOutDir: true,
    rollupOptions: {
      input: path.resolve(process.cwd(), 'renderer/index.html'),
      output: {
        entryFileNames: '[name].[hash].js',
        chunkFileNames: 'chunks/[name].[hash].js',
        assetFileNames: 'assets/[name].[hash].[ext]',
      },
    },
  },
  css: { modules: false },
});
