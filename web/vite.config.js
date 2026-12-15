import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: {
      // 在容器里开发时用 VITE_API_PROXY 指向后端容器
      '/api': process.env.VITE_API_PROXY || 'http://localhost:8080'
    }
  },
  build: {
    outDir: 'dist',
    emptyOutDir: true,
    chunkSizeWarningLimit: 1200,
    rollupOptions: {
      // 两个页面入口: 管理端 (index.html) 和企业微信里打开的手机页 (mobile.html)
      input: { main: 'index.html', mobile: 'mobile.html' },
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
});
