import { createService } from './request'
import type { Result } from '@/types/api'
import type { IamMenu, IamModule } from '@/types/aurum'
import { useUserStore, type UserInfo } from '@/stores/user'

/**
 * 配置中心认证接口（网关 /api/iam → iam-service）。
 */
const iamHttp = createService('/api/iam')
const { get, post } = iamHttp

export interface LoginReq {
  username: string
  password: string
}

export interface LoginResp {
  token: string
  userInfo: UserInfo
  permissions: string[]
  roles: string[]
  modules: IamModule[]
  menus: IamMenu[]
}

function applyLogin(data: LoginResp): LoginResp {
  useUserStore().applyLogin(data)
  return data
}

export const authApi = {
  /** 直接登录：获取初始化超级管理员（联调按钮，后续删除） */
  directLogin: async (): Promise<LoginResp> => {
    const body = await post<Result<LoginResp>>('/auth/direct-login')
    return applyLogin(body.data)
  },

  /** 账号密码登录 */
  login: async (req: LoginReq): Promise<LoginResp> => {
    const body = await post<Result<LoginResp>>('/auth/login', req)
    return applyLogin(body.data)
  },

  /** 刷新页面后拉取当前登录态 */
  me: async (): Promise<LoginResp> => {
    const body = await get<Result<LoginResp>>('/auth/me')
    return body.data
  },

  logout: async (): Promise<void> => {
    await post<Result<boolean>>('/auth/logout')
  },
}
