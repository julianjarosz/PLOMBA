import react from '@vitejs/plugin-react';
import { loadEnv } from 'vite';
import { defineConfig } from 'vitest/config';

export default defineConfig(({ mode }) => ({
  plugins: [react()],
  server: {
    // Google accepts only the origins registered in Google Cloud, so the port must not change.
    port: 5173,
    strictPort: true,
    // Same origin as in production, where the Ingress sends /api to the backend. No CORS needed.
    proxy: {
      '/api': loadEnv(mode, process.cwd(), '').API_PROXY_TARGET || 'http://localhost:8080',
    },
  },
  test: {
    environment: 'jsdom',
    unstubGlobals: true,
  },
}));
