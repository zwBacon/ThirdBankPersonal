import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

/** 网关默认地址（《技术选型》3.1：gateway-service 端口 4080） */
const DEFAULT_GATEWAY_TARGET = 'http://localhost:4080'

/** 网关对外暴露的服务路径前缀（与 gateway-service 路由 predicates 一致） */
const SERVICE_PREFIXES = ['/iam', '/config', '/product', '/deposit', '/marketing', '/report', '/batch']

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd())
  const target = env.VITE_GATEWAY_PROXY_TARGET || DEFAULT_GATEWAY_TARGET

  return {
    plugins: [vue()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      port: 5173,
      proxy: Object.fromEntries(
        SERVICE_PREFIXES.map((prefix) => [prefix, { target, changeOrigin: true }]),
      ),
    },
  }
})
