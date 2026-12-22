import { computed } from 'vue'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'

/**
 * 权限校验钩子（供组件内使用）
 * - authEnabled 为 false 时 hasPermission 恒为 true（与路由守卫保持一致）
 */
export function useAuth() {
  const user = useUserStore()
  const app = useAppStore()

  const authEnabled = computed(() => app.authEnabled)

  function hasPermission(code: string): boolean {
    if (!authEnabled.value) return true
    return user.hasPermission(code)
  }

  function hasRole(role: string): boolean {
    if (!authEnabled.value) return true
    return user.hasRole(role)
  }

  return { authEnabled, hasPermission, hasRole, user }
}
