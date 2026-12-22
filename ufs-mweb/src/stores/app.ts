import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

/**
 * 应用级 Store
 * - authEnabled：从 .env 读取的路由守卫开关（只读）
 * - pendingCount：全局加载中计数（多个请求并发时用）
 */
export const useAppStore = defineStore('app', () => {
  const authEnabled = import.meta.env.VITE_AUTH_ENABLED === 'true'
  const pendingCount = ref(0)

  const globalLoading = computed(() => pendingCount.value > 0)

  function incLoading() {
    pendingCount.value++
  }

  function decLoading() {
    pendingCount.value = Math.max(0, pendingCount.value - 1)
  }

  return {
    authEnabled,
    pendingCount,
    globalLoading,
    incLoading,
    decLoading,
  }
})
