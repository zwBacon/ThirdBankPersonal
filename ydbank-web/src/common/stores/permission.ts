/**
 * 菜单与权限状态。
 *
 * 以登录响应中的菜单树生成动态路由（《前端架构》5.4），
 * 按钮级权限通过权限码指令控制显隐；前端控制仅为体验优化，后端独立校验。
 */
import { ref } from 'vue'
import { defineStore } from 'pinia'
import type { MenuNode } from '@/common/api/types'
import { useUserStore } from './user'

function collectPaths(nodes: MenuNode[]): string[] {
  return nodes
    .flatMap((node) => [node.routePath, ...collectPaths(node.children ?? [])])
    .filter((path) => Boolean(path))
}

export const usePermissionStore = defineStore('permission', () => {
  const menus = ref<MenuNode[]>([])
  const routePaths = ref<string[]>([])
  /** 动态路由是否已注册 */
  const registered = ref(false)
  /** 已注册的顶层路由名，退出登录时用于移除 */
  const registeredNames = ref<string[]>([])

  function setMenus(nodes: MenuNode[]) {
    menus.value = nodes
    routePaths.value = collectPaths(nodes)
  }

  /** 当前用户是否被授权访问该路径（依据后端返回的菜单树） */
  function hasRoute(path: string): boolean {
    return routePaths.value.includes(path)
  }

  /** 按钮级权限判定：传入多个权限码时满足任一即可 */
  function hasPermission(code: string | string[]): boolean {
    const codes = Array.isArray(code) ? code : [code]
    const userStore = useUserStore()
    return codes.some((item) => userStore.permissions.includes(item))
  }

  function markRegistered(names: string[]) {
    registered.value = true
    registeredNames.value = names
  }

  function reset() {
    menus.value = []
    routePaths.value = []
    registered.value = false
    registeredNames.value = []
  }

  return {
    menus,
    routePaths,
    registered,
    registeredNames,
    setMenus,
    hasRoute,
    hasPermission,
    markRegistered,
    reset,
  }
})
