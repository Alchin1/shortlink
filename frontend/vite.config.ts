/// <reference types="vitest/config" />
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

const backend = process.env.BACKEND_URL ?? 'http://localhost:8080';

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    // In development the Spring Boot API runs separately; the production build is served by Spring Boot itself.
    proxy: {
      '/api': backend,
      '/actuator': backend,
      '/robots.txt': backend,
      '/sitemap.xml': backend,
      '^/[A-Za-z0-9_-]{3,32}$': {
        target: backend,
        bypass: (req) =>
          /^\/(login|register|dashboard|settings|about|privacy|terms|forgot-password|reset-password|verify-email)(\?.*)?$/.test(req.url ?? '') ? req.url : undefined,
      },
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
    chunkSizeWarningLimit: 700,
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    include: ['src/**/*.test.{ts,tsx}'],
    css: false,
  },
});
