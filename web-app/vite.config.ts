import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

const proxyTarget = process.env.VITE_PROXY_TARGET || 'http://localhost';
const proxyRewrite = process.env.VITE_PROXY_TARGET
  ? (path: string) => path.replace(/^\/api/, '')
  : (path: string) => path.replace(/^\/api/, '/MindBridge_backend');

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    open: false,
    proxy: {
      '/api': {
        target: proxyTarget,
        changeOrigin: true,
        rewrite: proxyRewrite,
      },
    },
  },
  preview: {
    port: 5173,
    proxy: {
      '/api': {
        target: proxyTarget,
        changeOrigin: true,
        rewrite: proxyRewrite,
      },
    },
  },
});
