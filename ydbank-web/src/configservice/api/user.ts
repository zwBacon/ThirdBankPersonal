/**
 * 用户管理接口（《配置中心 · 组织结构》8.5）。
 * 契约来源：config-service SysUserController，前缀 /config/org/user。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from './client'

/** 用户视图：不含密码，密码任何接口均不可回显 */
export interface SysUserVO {
  id: string
  username: string
  realName: string
  orgId: string
  orgName: string
  deptId: string
  deptName: string
  positionId: string
  positionName: string
  roleId: string
  roleName: string
  /** 附加角色 ID，可多选 */
  extraRoleIds: string[]
  extraRoleNames: string[]
  mobile: string | null
  email: string | null
  phone: string | null
  address: string | null
  avatar: string | null
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  /** 1-须先改密 / 0-已完成首登 */
  firstLoginFlag: number
  /** 1-具备审批资格 / 0-不具备 */
  approvalEnabled: number
  superAdminFlag: number
  lastLoginTime: string | null
  remark: string | null
  createTime: string
  updateTime: string
  /** 乐观锁版本号：当前 VO 未返回，修改接口要求必填（见 docs/progress.md 待确认项） */
  version?: number
}

/** 用户查询条件 */
export interface SysUserQuery {
  orgId?: string | null
  deptId?: string | null
  positionId?: string | null
  username?: string
  realName?: string
  status?: string
  pageNum?: number
  pageSize?: number
}

/** 用户新增请求 */
export interface SysUserSave {
  username: string
  realName: string
  orgId: string | null
  deptId: string | null
  positionId: string | null
  extraRoleIds: string[]
  mobile?: string
  email?: string
  phone?: string
  address?: string
  avatar?: string
  /** 1-具备审批资格 / 0-不具备 */
  approvalEnabled?: number
  remark?: string
  version?: number
}

export const userApi = {
  /** 新增用户，返回用户 ID（后端 Result<Long>，JSON 为字符串） */
  add: (payload: SysUserSave) => configApi.post<string>('/org/user', payload),
  /** 修改用户：基本信息、所属岗位与附加角色 */
  update: (userId: string, payload: SysUserSave) => configApi.put<void>(`/org/user/${userId}`, payload),
  /** 启用用户 */
  enable: (userId: string) => configApi.post<void>(`/org/user/${userId}/enable`),
  /** 停用用户：存在在途审批任务时拒绝停用 */
  disable: (userId: string) => configApi.post<void>(`/org/user/${userId}/disable`),
  /** 重置密码：重置为初始口令并置首登标志 */
  resetPassword: (userId: string) => configApi.post<void>(`/org/user/${userId}/reset-password`),
  /** 用户详情 */
  get: (userId: string) => configApi.get<SysUserVO>(`/org/user/${userId}`),
  /** 分页查询用户 */
  page: (query: SysUserQuery) => configApi.get<PageResult<SysUserVO>>('/org/user', query),
  /** 离岗交接检查：在途审批任务数（后端 Result<Long>，JSON 为字符串） */
  pendingApprovals: (userId: string) => configApi.get<string>(`/org/user/${userId}/pending-approvals`),
}

export type UserApi = typeof userApi
