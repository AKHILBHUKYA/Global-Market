import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const identity = process.env.VITE_IDENTITY_API_TARGET || env.VITE_IDENTITY_API_TARGET || 'http://localhost:8080';
  const catalog = process.env.VITE_CATALOG_API_TARGET || env.VITE_CATALOG_API_TARGET || 'http://localhost:8081';
  const orders = process.env.VITE_ORDER_API_TARGET || env.VITE_ORDER_API_TARGET || 'http://localhost:8082';
  return {
    plugins: [react()],
    server: {
      port: Number(process.env.VITE_PORT || 5173),
      proxy: {
        '/api/v1/auth': { target: identity, changeOrigin: true },
        '/api/v1/catalog': { target: catalog, changeOrigin: true },
        '/api/v1/orders': { target: orders, changeOrigin: true },
        '/api/v1/cart': { target: orders, changeOrigin: true },
        '/api/v1/wishlist': { target: orders, changeOrigin: true },
      },
    },
  };
});
