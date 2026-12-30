/** 全局常量：存储键、请求头、分页默认值。 */

/** 访问令牌存储键 */
export const TOKEN_KEY = 'ydbank_access_token'

/** 刷新令牌存储键 */
export const REFRESH_TOKEN_KEY = 'ydbank_refresh_token'

/** 登录用户信息存储键 */
export const USER_KEY = 'ydbank_user'

/** 权限码存储键 */
export const PERMISSION_KEY = 'ydbank_permissions'

/** 角色编码存储键 */
export const ROLE_KEY = 'ydbank_roles'

/** 可管理模块范围存储键 */
export const MODULE_SCOPE_KEY = 'ydbank_module_scopes'

/** 菜单树存储键 */
export const MENU_KEY = 'ydbank_menus'

/** 全链路 traceId 请求头（网关生成并回写，前端仅读取用于提示） */
export const TRACE_ID_HEADER = 'X-Trace-Id'

/** 写操作幂等键请求头（《全局规约》6.5） */
export const IDEMPOTENT_KEY_HEADER = 'Idempotent-Key'

/** 请求超时时间（毫秒） */
export const HTTP_TIMEOUT_MS = 30000

/** 分页页码可选值 */
export const PAGE_SIZE_OPTIONS = [10, 20, 50, 100]

/** 默认页码 */
export const DEFAULT_PAGE_NUM = 1

/** 默认每页条数 */
export const DEFAULT_PAGE_SIZE = 10
