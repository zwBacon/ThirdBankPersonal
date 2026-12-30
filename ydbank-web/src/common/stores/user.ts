/**
 * 登录会话状态。
 *
 * 登录响应（LoginVO）中的用户信息、角色、权限码、菜单树、模块范围原样保存，
 * 前端不二次加工，作为动态路由与按钮权限的唯一依据。
 */
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi } from '@/iamservice/api/auth'
import type { LoginRequest, LoginResult, MenuNode, TokenResult, UserInfo } from '@/common/api/types'
import {
  MENU_KEY,
  MODULE_SCOPE_KEY,
  PERMISSION_KEY,
  REFRESH_TOKEN_KEY,
  ROLE_KEY,
  TOKEN_KEY,
  USER_KEY,
} from '@/common/utils/constants'

function readJson<T>(key: string, fallback: T): T {
  const raw = localStorage.getItem(key)
  if (!raw) return fallback
  try {
    return JSON.parse(raw) as T
  } catch {
    return fallback
  }
}

export const useUserStore = defineStore('user', () => {
  const accessToken = ref(localStorage.getItem(TOKEN_KEY) ?? '')
  const refreshToken = ref(localStorage.getItem(REFRESH_TOKEN_KEY) ?? '')
  const user = ref<UserInfo | null>(readJson<UserInfo | null>(USER_KEY, null))
  const roleCodes = ref<string[]>(readJson<string[]>(ROLE_KEY, []))
  const permissions = ref<string[]>(readJson<string[]>(PERMISSION_KEY, []))
  const moduleScopes = ref<string[]>(readJson<string[]>(MODULE_SCOPE_KEY, []))
  const menus = ref<MenuNode[]>(readJson<MenuNode[]>(MENU_KEY, []))
  const firstLogin = ref(false)
  const restricted = ref(false)

  const isLogin = computed(() => accessToken.value !== '')
  const displayName = computed(() => user.value?.realName || user.value?.username || '')

  function applyLogin(result: LoginResult) {
    accessToken.value = result.accessToken
    refreshToken.value = result.refreshToken
    user.value = result.user
    roleCodes.value = result.roleCodes
    permissions.value = result.permissions
    moduleScopes.value = result.moduleScopes
    menus.value = result.menus
    firstLogin.value = result.firstLogin
    restricted.value = result.restricted

    localStorage.setItem(TOKEN_KEY, result.accessToken)
    localStorage.setItem(REFRESH_TOKEN_KEY, result.refreshToken)
    localStorage.setItem(USER_KEY, JSON.stringify(result.user))
    localStorage.setItem(ROLE_KEY, JSON.stringify(result.roleCodes))
    localStorage.setItem(PERMISSION_KEY, JSON.stringify(result.permissions))
    localStorage.setItem(MODULE_SCOPE_KEY, JSON.stringify(result.moduleScopes))
    localStorage.setItem(MENU_KEY, JSON.stringify(result.menus))
  }

  async function login(payload: LoginRequest): Promise<LoginResult> {
    const result = await authApi.login(payload)
    applyLogin(result)
    return result
  }

  /** 刷新令牌：旧 refreshToken 立即失效 */
  async function refreshTokenPair(): Promise<TokenResult> {
    const result = await authApi.refresh({ refreshToken: refreshToken.value })
    accessToken.value = result.accessToken
    refreshToken.value = result.refreshToken
    localStorage.setItem(TOKEN_KEY, result.accessToken)
    localStorage.setItem(REFRESH_TOKEN_KEY, result.refreshToken)
    return result
  }

  async function logout(): Promise<void> {
    try {
      await authApi.logout({ refreshToken: refreshToken.value })
    } finally {
      reset()
    }
  }

  function reset() {
    accessToken.value = ''
    refreshToken.value = ''
    user.value = null
    roleCodes.value = []
    permissions.value = []
    moduleScopes.value = []
    menus.value = []
    firstLogin.value = false
    restricted.value = false
    ;[TOKEN_KEY, REFRESH_TOKEN_KEY, USER_KEY, ROLE_KEY, PERMISSION_KEY, MODULE_SCOPE_KEY, MENU_KEY].forEach(
      (key) => localStorage.removeItem(key),
    )
  }

  return {
    accessToken,
    refreshToken,
    user,
    roleCodes,
    permissions,
    moduleScopes,
    menus,
    firstLogin,
    restricted,
    isLogin,
    displayName,
    applyLogin,
    login,
    refreshTokenPair,
    logout,
    reset,
  }
})
