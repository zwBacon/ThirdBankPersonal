import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    // 如果网关允许 3000，您也可以把 port 改为 3000，但用 proxy 更推荐
    port: 5173,
    proxy: {
      // 拦截所有 /api 开头的请求，转发到网关
      '/api': {
        target: 'http://localhost:9001', // ⚠️ 请确认您网关的实际端口
        changeOrigin: true,
        // 如果网关的路由规则不需要 /api 前缀，请取消下面这行的注释
        // rewrite: (path) => path.replace(/^\/api/, '')
      },
    },
  },
})
