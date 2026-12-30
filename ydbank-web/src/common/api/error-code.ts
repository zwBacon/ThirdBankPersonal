/**
 * 错误码映射。
 *
 * 依据《全局规约》6.2：
 * - code = 200 成功，非 200 为业务错误码；
 * - HTTP 语义：401 未认证、403 越权、404 接口不存在、423 接口已停用、409 状态冲突、429 请求过频；
 * - 业务码分段：1xxxx 通用、2xxxx 认证/网关、3xxxx 组织与平台能力、4xxxx 产品……
 */
import type { AppErrorKind } from './types'

export interface ErrorDescribe {
  kind: AppErrorKind
  msg: string
}

/** HTTP 状态码映射，网关以 Result 结构返回 */
export const HTTP_ERROR_MAP: Record<number, ErrorDescribe> = {
  400: { kind: 'http', msg: '请求参数错误' },
  401: { kind: 'unauthorized', msg: '未登录或登录已失效，请重新登录' },
  403: { kind: 'forbidden', msg: '无操作权限，请联系管理员授权' },
  404: { kind: 'notFound', msg: '接口不存在，请联系管理员确认服务版本' },
  409: { kind: 'conflict', msg: '数据已被他人修改，请刷新后重试' },
  423: { kind: 'apiDisabled', msg: '接口已停用，请联系管理员' },
  429: { kind: 'gateway', msg: '请求过于频繁，请稍后再试' },
  500: { kind: 'http', msg: '服务内部错误，请稍后重试' },
  503: { kind: 'gateway', msg: '服务暂不可用，请稍后重试' },
}

/** 业务错误码映射（与 iam-core ErrorCode 保持一致） */
export const ERROR_CODE_MAP: Record<number, string> = {
  // 10000–19999 通用与参数校验
  10000: '参数校验失败',
  10001: '必填参数缺失',
  10002: '参数类型不匹配',
  10003: '请求体格式错误',
  10004: '请求重复提交',
  10005: '数据已被他人修改，请刷新后重试',
  10006: '数据不存在',
  10007: '操作失败',
  10999: '系统内部错误',

  // 20000–29999 认证与会话
  20000: '未认证',
  20001: '令牌无效',
  20002: '令牌已过期',
  20003: '会话已过期',
  20004: '用户名或密码错误',
  20005: '账号已锁定',
  20006: '账号已停用',
  20007: '图形验证码错误或已失效',
  20008: '密码不符合安全策略',
  20009: '两次输入的新密码不一致',
  20010: '首次登录须先修改密码',
  20011: '刷新令牌无效或已失效',

  // 21000–21999 网关与权限
  21000: '越权访问',
  21001: '无操作权限',
  21002: '接口不存在',
  21003: '接口已停用',
  21004: '请求过于频繁',

  // 30000–30999 组织权限
  30000: '机构不存在',
  30001: '部门不存在',
  30002: '岗位不存在',
  30003: '角色不存在',
  30004: '用户不存在',
  30005: '菜单不存在',
  30006: '授权范围非法',
  30007: '机构代码已存在',
  30008: '机构已被引用，不可删除，仅可停用',
  30009: '机构下部门或岗位未全部停用，不可停用',
  30010: '上级机构不合法',

  // 31000–39999 平台能力
  31000: '模块上下文缺失',
  31001: '无权访问该模块数据',
  31002: '审批实例不存在',
  31003: '审批状态冲突',
  31004: '文件不存在',
  31005: '字典项不存在',
  31006: '参数不存在',
  31007: '工作日未配置',
  31014: '文件大小超过上限',
  31015: '文件已被业务引用，不可删除',
  31017: '文件存储操作失败',

  // 40000–49999 产品中心
  40000: '产品不存在',
  40001: '产品状态冲突',
  40002: '产品编码已存在',
  40014: '产品已提交，仅草稿状态可修改',
  40017: '无可用审批模板，无法提交审批',
  40041: '仅发行审批通过的产品可上架',
}

/** 按业务码区段给出兜底文案与错误分类 */
function describeSegment(code: number): ErrorDescribe {
  if (code >= 10000 && code <= 19999) return { kind: 'business', msg: '请求参数校验未通过' }
  if (code >= 20000 && code <= 20099) return { kind: 'business', msg: '认证或会话校验未通过' }
  if (code >= 20100 && code <= 21999) return { kind: 'forbidden', msg: '无操作权限' }
  if (code >= 30000 && code <= 39999) return { kind: 'business', msg: '组织权限或平台能力校验未通过' }
  if (code >= 40000 && code <= 49999) return { kind: 'business', msg: '产品中心业务处理失败' }
  if (code >= 50000 && code <= 59999) return { kind: 'business', msg: '存款中心业务处理失败' }
  if (code >= 60000 && code <= 69999) return { kind: 'business', msg: '营销中心业务处理失败' }
  if (code >= 70000 && code <= 79999) return { kind: 'business', msg: '监管报送业务处理失败' }
  if (code >= 80000 && code <= 89999) return { kind: 'business', msg: '批量调度业务处理失败' }
  return { kind: 'business', msg: '业务处理失败' }
}

/** 将业务码解析为错误分类与文案 */
export function resolveBusinessError(code: number): ErrorDescribe {
  const mapped = ERROR_CODE_MAP[code]
  const segment = describeSegment(code)
  return { kind: segment.kind, msg: mapped ?? segment.msg }
}
