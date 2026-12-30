import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// 页面入口和生产 Nginx 的 URI 保持一致: /internal/ 管理端, /external/ 员工手机页
function pageRoutes() {
  return {
    name: 'page-routes',
    configureServer(server) {
      server.middlewares.use((req, _res, next) => {
        const path = req.url.split('?')[0];
        if (path === '/' || path === '/internal' || path === '/internal/') {
          req.url = '/index.html';
        } else if (path === '/external' || path === '/external/') {
          req.url = '/mobile.html';
        }
        next();
      });
    }
  };
}

export default defineConfig(({ command }) => {
  const isExternal = process.env.BUILD_APP === 'external';
  return {
    base: command === 'serve' ? '/' : (isExternal ? '/external/' : '/internal/'),
    plugins: [react(), pageRoutes()],
    server: {
      port: 5173,
      strictPort: true,
      proxy: {
        // 在容器里开发时用 VITE_API_PROXY 指向后端容器
        '/api': process.env.VITE_API_PROXY || 'http://localhost:8080'
      }
    },
    build: {
      outDir: isExternal ? 'dist/external' : 'dist/internal',
      emptyOutDir: true,
      chunkSizeWarningLimit: 1200,
      rollupOptions: {
        // 管理端和员工手机页分开构建, 静态资源也按入口分开目录
        input: isExternal ? { mobile: 'mobile.html' } : { main: 'index.html' },
        output: {
          manualChunks(id) {
            if (!id.includes('node_modules')) return;
            if (id.includes('/antd/') || id.includes('@ant-design')) return 'antd';
            if (id.includes('/react-dom/') || id.includes('/react/')) return 'react';
            if (id.includes('/axios/')) return 'axios';
          }
        }
      }
    },
    test: {
      environment: 'node',
      include: ['src/**/*.test.js']
    }
  };
});
