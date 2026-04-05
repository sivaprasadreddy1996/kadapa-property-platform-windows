import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

const routeTargets = [
  ['/api/v1/auth', 'http://localhost:8081'],
  ['/api/v1/users', 'http://localhost:8081'],
  ['/api/v1/properties', 'http://localhost:8082'],
  ['/api/v1/media', 'http://localhost:8083'],
  ['/api/v1/search', 'http://localhost:8084'],
  ['/api/v1/enquiries', 'http://localhost:8085'],
  ['/api/v1/notifications', 'http://localhost:8086'],
  ['/api/v1/visits', 'http://localhost:8087'],
  ['/api/v1/payments', 'http://localhost:8088'],
  ['/api/v1/alerts', 'http://localhost:8089'],
  ['/api/v1/wishlist', 'http://localhost:8089'],
  ['/api/v1/analytics', 'http://localhost:8090'],
  ['/api/v1/reviews', 'http://localhost:8091'],
  ['/api/v1/audit', 'http://localhost:8092'],
];

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const gatewayTarget = env.VITE_API_URL;
  const proxy = gatewayTarget
    ? {
        '/api': {
          target: gatewayTarget,
          changeOrigin: true,
          secure: false,
        },
      }
    : Object.fromEntries(
        routeTargets.map(([context, target]) => [
          context,
          {
            target,
            changeOrigin: true,
            secure: false,
          },
        ])
      );

  return {
    plugins: [react()],
    server: {
      host: true,
      port: 5173,
      proxy,
    },
    preview: {
      host: true,
      port: 4173,
    },
  };
});
