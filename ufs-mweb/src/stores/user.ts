import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { TOKEN_KEY } from '@/utils/constants'
import type { IamMenu, IamModule } from '@/types/aurum'

export interface UserInfo {
  userId: number
  username: string
  realName: string
  appCode: string
  orgId: number | null
  deptId: number | null
  orgName: string | null
  deptName: string | null
  superAdmin: boolean
}

/**
 * 登录态 Store。
 * 菜单 / 业务中心 / 权限全部来自后端，前端不做本地兜底。
 */
export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '')
  const userInfo = ref<UserInfo | null>(null)
  const permissions = ref<string[]>([])
  const roles = ref<string[]>([])
  const modules = ref<IamModule[]>([])
  const menus = ref<IamMenu[]>([])

  const isLoggedIn = computed(() => !!token.value)

  function setToken(t: string) {
    token.value = t
    if (t) localStorage.setItem(TOKEN_KEY, t)
    else localStorage.removeItem(TOKEN_KEY)
  }

  function setUserInfo(info: UserInfo) {
    userInfo.value = info
  }

  function setPermissions(perms: string[]) {
    permissions.value = perms
  }

  function setRoles(rs: string[]) {
    roles.value = rs
  }

  function setModules(list: IamModule[]) {
    modules.value = list
  }

  function setMenus(list: IamMenu[]) {
    menus.value = list
  }

  function applyLogin(data: {
    token: string
    userInfo: UserInfo
    permissions: string[]
    roles: string[]
    modules: IamModule[]
    menus: IamMenu[]
  }) {
    setToken(data.token)
    setUserInfo(data.userInfo)
    setPermissions(data.permissions)
    setRoles(data.roles)
    setModules(data.modules)
    setMenus(data.menus)
  }

  function hasPermission(code: string): boolean {
    if (!code) return true
    if (permissions.value.includes('*')) return true
    return permissions.value.includes(code)
  }

  function hasRole(role: string): boolean {
    return roles.value.includes(role)
  }

  function clearToken() {
    token.value = ''
    userInfo.value = null
    permissions.value = []
    roles.value = []
    modules.value = []
    menus.value = []
    localStorage.removeItem(TOKEN_KEY)
  }

  return {
    token,
    userInfo,
    permissions,
    roles,
    modules,
    menus,
    isLoggedIn,
    setToken,
    setUserInfo,
    setPermissions,
    setRoles,
    setModules,
    setMenus,
    applyLogin,
    hasPermission,
    hasRole,
    clearToken,
  }
})
