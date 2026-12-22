import axios, {
  type AxiosInstance,
  type AxiosRequestConfig,
  type InternalAxiosRequestConfig,
} from 'axios'
import { message } from '@/composables/useMessage'
import { TOKEN_KEY, TRACE_ID_HEADER, HTTP_TIMEOUT_MS } from '@/utils/constants'
import { uuid } from '@/utils/trace'
import type { AppError, Result } from '@/types/api'

const BASE_URL = '/api'

/**
 * 创建带统一拦截器的 axios 实例
 * - baseURL 统一挂 /api（网关）
 * - 请求拦截：注入 X-Trace-Id、预留 token
 * - 响应拦截：success !== true 即失败；成功解包 Result.data
 * - 错误分类：network / timeout / http / business / unauthorized / forbidden / gateway
 *
 * 契约（对齐网关 v1.1.0 附录 D）：
 * - code 字段值域只有 '200' / '500'
 * - P 前缀业务码 / G 前缀网关码只出现在 errorCode
 * - 成功判定：success === true（等价于 !(success !== true)）
 */
export function createService(baseURL: string = BASE_URL) {
  const service: AxiosInstance = axios.create({
    baseURL,
    timeout: HTTP_TIMEOUT_MS,
    headers: { 'Content-Type': 'application/json;charset=UTF-8' },
  })

  /* ==================== 请求拦截 ==================== */
  service.interceptors.request.use(
    (config: InternalAxiosRequestConfig) => {
      config.headers.set(TRACE_ID_HEADER, uuid())
      const token = localStorage.getItem(TOKEN_KEY)
      if (token) config.headers.set('Authorization', `Bearer ${token}`)
      return config
    },
    (error) => Promise.reject(toAppError(error, 'network')),
  )

  /* ==================== 响应拦截 ==================== */
  service.interceptors.response.use(
    (response) => {
      const body = response.data as Result

      // ★ B1：统一 success !== true 判定（不再第二段 code 判定）
      if (body && body.success !== true) {
        // C1：errorMessage 为主；message 仅历史兜底，禁止新代码读取
        const err = toAppError(
          new Error(body.errorMessage || body.message || '请求失败'),
          'business',
        )
        // B2：errorCode 优先（P/G 前缀）；code 兜底（'200'/'500'）
        err.code = body.errorCode || body.code
        err.traceId = body.traceId
        // 保留 data：P01100 的 guardErrors / P01004 的最新 state 需要由页面渲染
        err.data = body.data
        // B2 / 4.5.3：kind 基于 errorCode 判定
        if (err.code?.startsWith('G')) err.kind = 'gateway'
        if (err.code === 'P4010' || err.code === 'G4010') err.kind = 'unauthorized'
        if (err.code === 'P4030' || err.code === 'G4030') err.kind = 'forbidden'
        message.error(formatError(err))
        return Promise.reject(err)
      }

      // 成功：解包 data
      return body as unknown as never
    },
    (error) => {
      const status = error?.response?.status as number | undefined
      const traceId = error?.response?.headers?.['x-trace-id'] as string | undefined
      let kind: AppError['kind'] = 'network'
      if (error?.code === 'ECONNABORTED' || /timeout/i.test(error?.message || '')) kind = 'timeout'
      else if (status === 401) kind = 'unauthorized'
      else if (status === 403) kind = 'forbidden'
      else if (status) kind = 'http'
      const err = toAppError(error, kind)
      err.traceId = traceId
      message.error(formatError(err))
      return Promise.reject(err)
    },
  )

  /* ==================== 对外暴露 ==================== */
  return {
    get: <T = unknown>(url: string, params?: object, config?: AxiosRequestConfig) =>
      service.get<unknown, T>(url, { params, ...config }),
    post: <T = unknown>(url: string, data?: unknown, config?: AxiosRequestConfig) =>
      service.post<unknown, T>(url, data, config),
    put: <T = unknown>(url: string, data?: unknown, config?: AxiosRequestConfig) =>
      service.put<unknown, T>(url, data, config),
    deleteApi: <T = unknown>(url: string, config?: AxiosRequestConfig) =>
      service.delete<unknown, T>(url, config),
  }
}

/** 包装未知错误为 AppError */
function toAppError(error: unknown, kind: AppError['kind']): AppError {
  const e = (error instanceof Error ? error : new Error(String(error))) as AppError
  e.kind = kind
  e.raw = error
  return e
}

/** 错误分类转可读文案（含 traceId 便于排查） */
export function formatError(err: AppError): string {
  const map: Record<AppError['kind'], string> = {
    network: '网络异常，请检查网络连接',
    timeout: '请求超时，请稍后重试',
    http: '服务异常，请稍后重试',
    business: err.message || '业务处理失败',
    unauthorized: '登录已过期，请重新登录',
    forbidden: '无权限访问该操作',
    gateway: `[网关] ${err.message}`,
  }
  const base = map[err.kind]
  return err.traceId ? `${base}（TraceId: ${err.traceId}）` : base
}
