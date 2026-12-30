/**
 * 请求封装。
 *
 * 统一处理：
 * 1. 统一响应体 `Result`：code=200 解包 data，非 200 抛 AppError 并提示；
 * 2. 错误码映射：业务码按段解析，HTTP 401/403/404/423/409/429 按《全局规约》6.2 语义处理；
 * 3. traceId 透传：网关生成 X-Trace-Id 并写入响应体与响应头，前端读取后附带在错误提示中；
 * 4. 幂等键：写操作自动注入 `Idempotent-Key`，同一次提交复用同一个键；
 * 5. 认证失效：401 清理本地令牌并跳转登录页。
 */
import axios, { type AxiosRequestConfig, type AxiosResponse, type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { HTTP_ERROR_MAP, resolveBusinessError } from './error-code'
import { GATEWAY_BASE_URL } from './service'
import type { AppError, Result } from './types'
import {
  HTTP_TIMEOUT_MS,
  IDEMPOTENT_KEY_HEADER,
  REFRESH_TOKEN_KEY,
  TOKEN_KEY,
  TRACE_ID_HEADER,
} from '@/common/utils/constants'
import { message } from '@/common/utils/message'
import { uuid } from '@/common/utils/trace'

/** 单次请求选项 */
export interface RequestOptions extends AxiosRequestConfig {
  /** 关闭统一错误提示，由调用方自行处理异常 */
  silent?: boolean
}

/** 服务客户端：返回值已解包为 Result.data */
export interface ApiClient {
  get<T>(url: string, params?: object, options?: RequestOptions): Promise<T>
  post<T>(url: string, data?: unknown, options?: RequestOptions): Promise<T>
  put<T>(url: string, data?: unknown, options?: RequestOptions): Promise<T>
  patch<T>(url: string, data?: unknown, options?: RequestOptions): Promise<T>
  delete<T>(url: string, options?: RequestOptions): Promise<T>
  upload<T>(url: string, form: FormData, options?: RequestOptions): Promise<T>
}

/** 需要幂等键的写操作方法 */
const WRITE_METHODS = new Set(['post', 'put', 'patch', 'delete'])

/** 防止并发 401 触发多次跳转 */
let redirecting = false

function createAppError(kind: AppError['kind'], msg: string, extra?: Partial<AppError>): AppError {
  const error = new Error(msg) as AppError
  error.kind = kind
  if (extra) {
    error.code = extra.code
    error.traceId = extra.traceId
    error.data = extra.data
  }
  return error
}

function notify(error: AppError, options?: RequestOptions): void {
  if (options?.silent) return
  const suffix = error.traceId ? `（TraceId: ${error.traceId}）` : ''
  message.error(`${error.message}${suffix}`)
}

/** 401：清理本地会话并跳转登录页，保留原始地址便于登录后回跳 */
function handleUnauthorized(): void {
  if (redirecting) return
  redirecting = true
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(REFRESH_TOKEN_KEY)
  const redirect = encodeURIComponent(window.location.pathname + window.location.search)
  window.location.replace(`/login?redirect=${redirect}`)
}

function readTraceId(headers: unknown): string | undefined {
  if (!headers || typeof headers !== 'object') return undefined
  const value = (headers as Record<string, unknown>)[TRACE_ID_HEADER.toLowerCase()]
  return typeof value === 'string' ? value : undefined
}

/**
 * 创建某服务前缀下的请求客户端。
 * @param prefix 网关路由前缀，如 `/iam`、`/config`、`/product`
 */
export function createApiClient(prefix: string): ApiClient {
  const instance = axios.create({
    baseURL: `${GATEWAY_BASE_URL}${prefix}`,
    timeout: HTTP_TIMEOUT_MS,
    headers: { 'Content-Type': 'application/json;charset=UTF-8' },
  })

  instance.interceptors.request.use((config: InternalAxiosRequestConfig) => {
    const token = localStorage.getItem(TOKEN_KEY)
    if (token) {
      config.headers.set('Authorization', `Bearer ${token}`)
    }

    const method = (config.method ?? 'get').toLowerCase()
    if (WRITE_METHODS.has(method) && !config.headers.has(IDEMPOTENT_KEY_HEADER)) {
      config.headers.set(IDEMPOTENT_KEY_HEADER, uuid())
    }

    if (typeof FormData !== 'undefined' && config.data instanceof FormData) {
      config.headers.delete('Content-Type')
    }

    return config
  })

  instance.interceptors.response.use(
    (response: AxiosResponse<Result<unknown>>) => {
      const body = response.data
      const options = response.config as RequestOptions

      if (body.code !== 200) {
        const describe = resolveBusinessError(body.code)
        const error = createAppError(describe.kind, body.msg || describe.msg, {
          code: body.code,
          traceId: body.traceId || readTraceId(response.headers),
          data: body.data,
        })
        notify(error, options)
        return Promise.reject(error)
      }

      // 解包 Result.data，交由各方法统一返回业务数据
      const raw = response as AxiosResponse<unknown>
      raw.data = body.data
      return raw
    },
    (error: AxiosError<Result<unknown>>) => {
      if (axios.isCancel(error)) {
        return Promise.reject(error)
      }

      const options = error.config as RequestOptions | undefined
      const status = error.response?.status
      const body = error.response?.data
      const traceId = body?.traceId || readTraceId(error.response?.headers)

      if (status === 401) {
        handleUnauthorized()
      }

      const describe = status ? HTTP_ERROR_MAP[status] : undefined
      const kind: AppError['kind'] =
        describe?.kind ??
        (error.code === 'ECONNABORTED' || /timeout/i.test(error.message) ? 'timeout' : 'network')
      const msg =
        body?.msg && typeof body.msg === 'string'
          ? body.msg
          : describe?.msg ?? (kind === 'timeout' ? '请求超时，请稍后重试' : '网络异常，请检查网络连接')

      const appError = createAppError(kind, msg, {
        code: body?.code ?? status,
        traceId,
        data: body?.data,
      })
      notify(appError, options)
      return Promise.reject(appError)
    },
  )

  return {
    get: <T>(url: string, params?: object, options?: RequestOptions) =>
      instance.get<unknown>(url, { params, ...options }).then((response) => response.data as T),
    post: <T>(url: string, data?: unknown, options?: RequestOptions) =>
      instance.post<unknown>(url, data, options).then((response) => response.data as T),
    put: <T>(url: string, data?: unknown, options?: RequestOptions) =>
      instance.put<unknown>(url, data, options).then((response) => response.data as T),
    patch: <T>(url: string, data?: unknown, options?: RequestOptions) =>
      instance.patch<unknown>(url, data, options).then((response) => response.data as T),
    delete: <T>(url: string, options?: RequestOptions) =>
      instance.delete<unknown>(url, options).then((response) => response.data as T),
    upload: <T>(url: string, form: FormData, options?: RequestOptions) =>
      instance.post<unknown>(url, form, options).then((response) => response.data as T),
  }
}
