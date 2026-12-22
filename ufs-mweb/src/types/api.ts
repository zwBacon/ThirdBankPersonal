/* ==================== 通用 API 类型（跨中心共享） ==================== */

/**
 * 后端统一响应体（经网关 /api/** 出口）
 *
 * ★ 契约（FRONTEND_SPEC v1.2.3 §0.2 / §4.5.1）：
 *   - 成功 ⇔ code='200' ⇔ success=true
 *   - 失败 ⇔ code='500' ⇔ success=false
 *   - code 字段值域只有 '200' / '500'
 *   - 业务错误码（P 前缀）/ 网关错误码（G 前缀）只出现在 errorCode 字段
 */
export interface Result<T = unknown> {
  code: string
  success: boolean
  /** @deprecated 仅历史兜底，禁止新代码读取 */
  message?: string
  errorCode?: string
  errorMessage?: string
  traceId?: string
  data: T
}

/** 分页响应（对齐后端 PageResult，分页字段均为 string） */
export interface PageResult<T = unknown> {
  code: string
  success: boolean
  pageNum: string
  pageSize: string
  total: string
  pages: string
  records: T[]
}

/** 分页请求基础 */
export interface PageReq {
  pageNum?: string | number
  pageSize?: string | number
}

/**
 * 批量操作结果（跨中心共享）
 * 契约：API_CONTRACT v1.0.3 §5（failItems 元素 = {id, code, message}）
 */
export interface BatchResult {
  successCount: string
  failCount: string
  failItems: Array<{ id: string; code: string; message: string }>
}

/** 状态计数（键为状态码，值为字符串数字） */
export interface StatusCountResult {
  counts: Record<string, string>
}

/** 导出结果 */
export interface ExportResult {
  fileUrl: string
  fileName: string
  fileSize: string
}

/** HTTP 状态码常量（避免硬编码字面量） */
export const HttpStatus = {
  OK: 200,
  CREATED: 201,
  NO_CONTENT: 204,
  BAD_REQUEST: 400,
  UNAUTHORIZED: 401,
  FORBIDDEN: 403,
  NOT_FOUND: 404,
  METHOD_NOT_ALLOWED: 405,
  CONFLICT: 409,
  UNPROCESSABLE: 422,
  TOO_MANY_REQUESTS: 429,
  INTERNAL_SERVER_ERROR: 500,
  BAD_GATEWAY: 502,
  SERVICE_UNAVAILABLE: 503,
  GATEWAY_TIMEOUT: 504,
} as const
export type HttpStatusValue = (typeof HttpStatus)[keyof typeof HttpStatus]

/** 错误分类（供 request 拦截器抛出，UI 层据此渲染） */
export type ErrorKind =
  | 'network'
  | 'timeout'
  | 'http'
  | 'business'
  | 'unauthorized'
  | 'forbidden'
  | 'gateway'

export interface AppError extends Error {
  kind: ErrorKind
  code?: string
  traceId?: string
  /** 失败响应体中的 data（P01100 的 guardErrors / P01004 的最新 state） */
  data?: unknown
  raw?: unknown
}

// [废弃] BizCode 常量已删除（v2.0.0）：
//   其 '400'/'401'/'403' 违反 code 仅 '200'/'500' 契约；
//   业务错误码（P0Xxxx / P4xxx / P4010 / P4030 / P5xxx）只出现在 errorCode 字段。
//   业务码 → 中文映射见 modules/product-center/utils/statusCodes.ts
