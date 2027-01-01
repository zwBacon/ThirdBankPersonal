/**
 * 前后端契约类型。
 *
 * 说明：
 * 1. 前端完全信任后端返回结构，不做过字段兜底与默认值兼容；
 * 2. 分页结构对齐 MyBatis-Plus `Page<T>` 序列化结果；
 * 3. 金额、利率使用 string 承载，禁止用 number 参与金额运算。
 */

/** 统一响应体（《全局规约》6.1） */
export interface Result<T = unknown> {
  code: number
  msg: string
  data: T
  traceId: string
}

/** 分页请求参数 */
export interface PageQuery {
  pageNum: number
  pageSize: number
}

/** 分页响应（MyBatis-Plus Page 序列化） */
export interface PageResult<T> {
  records: T[]
  /** 以下计数由后端 long 序列化而来，统一为字符串（见《全局规约》ID 序列化） */
  total: string
  size: string
  current: string
  pages: string
}

/** 错误分类 */
export type AppErrorKind =
  | 'network'
  | 'timeout'
  | 'http'
  | 'business'
  | 'unauthorized'
  | 'forbidden'
  | 'notFound'
  | 'apiDisabled'
  | 'conflict'
  | 'gateway'

/** 统一请求错误 */
export interface AppError extends Error {
  kind: AppErrorKind
  /** 业务错误码或 HTTP 状态码 */
  code?: number
  /** 全链路 traceId，便于与后端日志对齐 */
  traceId?: string
  /** 后端返回的 data，部分业务错误需要页面渲染 */
  data?: unknown
}

/** 登录用户信息（禁止包含密码） */
export interface UserInfo {
  /** 雪花 ID 由后端以字符串返回，全链路按字符串处理 */
  userId: string
  username: string
  realName: string
  orgId: string
  deptId: string
  positionId: string
  mobile: string
  email: string
  avatar: string
}

/** 菜单节点：登录响应中按授权裁剪后的可见菜单树 */
export interface MenuNode {
  id: string
  moduleCode: string
  menuCode: string
  menuName: string
  /** CATALOG-目录 / PAGE-页面 / BUTTON-按钮 */
  menuType: string
  routePath: string
  component: string
  icon: string
  /** 1-显示 / 0-隐藏 */
  visible: number
  /** ENABLED-已建成 / BUILDING-建设中 */
  buildStatus: string
  sortNo: number
  children: MenuNode[]
}

/** 登录请求 */
export interface LoginRequest {
  username: string
  password: string
  captchaKey?: string
  captchaCode?: string
  deviceType?: string
}

/** 图形验证码响应 */
export interface CaptchaResult {
  captchaKey: string
  captchaImage: string
  expireSeconds: number
}

/** 令牌响应 */
export interface TokenResult {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  refreshExpiresIn: number
}

/** 登录响应 */
export interface LoginResult {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  refreshExpiresIn: number
  firstLogin: boolean
  /** 受限令牌：仅可访问 /iam/change-password */
  restricted: boolean
  user: UserInfo
  roleCodes: string[]
  menus: MenuNode[]
  permissions: string[]
  moduleScopes: string[]
}

/** 首登改密 / 自助改密请求 */
export interface ChangePasswordRequest {
  username: string
  oldPassword: string
  newPassword: string
  confirmPassword: string
}
