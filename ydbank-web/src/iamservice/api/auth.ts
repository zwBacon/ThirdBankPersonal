/**
 * 身份认证接口（网关 /iam 前缀）。
 * 契约来源：iam-service AuthController、PasswordController。
 */
import { createApiClient } from '@/common/api/http'
import { SERVICE_PATH } from '@/common/api/service'
import type {
  CaptchaResult,
  ChangePasswordRequest,
  LoginRequest,
  LoginResult,
  TokenResult,
} from '@/common/api/types'

const client = createApiClient(SERVICE_PATH.IAM)

export const authApi = {
  /** 图形验证码：4 位字母数字，5 分钟有效 */
  captcha: () => client.get<CaptchaResult>('/captcha'),
  /** 登录：超级管理员免验证码，仍走本接口 */
  login: (payload: LoginRequest) => client.post<LoginResult>('/login', payload),
  /** 刷新令牌：旧 refreshToken 立即失效 */
  refresh: (payload: { refreshToken: string }) => client.post<TokenResult>('/refresh', payload),
  /** 登出：refreshToken 失效，accessToken 进入黑名单 */
  logout: (payload: { refreshToken: string }) => client.post<void>('/logout', payload),
  /** 首登改密 / 自助改密 */
  changePassword: (payload: ChangePasswordRequest) => client.post<void>('/change-password', payload),
}

export type AuthApi = typeof authApi
