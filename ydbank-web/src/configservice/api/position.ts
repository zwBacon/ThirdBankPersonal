/**
 * 岗位管理接口（《配置中心 · 组织结构》8.3）。
 * 契约来源：config-service SysPositionController，前缀 /config/org/position。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from './client'

/** 岗位视图 */
export interface SysPositionVO {
  id: string
  positionCode: string
  positionName: string
  orgId: string
  orgName: string
  deptId: string
  deptName: string
  /** 岗位角色 ID，岗位必须绑定一个角色 */
  roleId: string
  roleCode: string
  roleName: string
  sortNo: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
  /** 乐观锁版本号：当前 VO 未返回，修改接口要求必填（见 docs/progress.md 待确认项） */
  version?: number
}

/** 岗位查询条件：支持机构与部门组合筛选 */
export interface SysPositionQuery {
  orgId?: string | null
  deptId?: string | null
  positionCode?: string
  positionName?: string
  status?: string
  pageNum?: number
  pageSize?: number
}

/** 岗位新增 / 修改请求 */
export interface SysPositionSave {
  positionCode: string
  positionName: string
  /** 所属机构仅用于回显，服务端按部门带出 */
  orgId?: string | null
  deptId: string | null
  roleId: string | null
  sortNo?: number | null
  remark?: string
  version?: number
}

export const positionApi = {
  /** 新增岗位，返回岗位 ID（后端 Result<Long>，JSON 为字符串） */
  add: (payload: SysPositionSave) => configApi.post<string>('/org/position', payload),
  /** 修改岗位 */
  update: (positionId: string, payload: SysPositionSave) =>
    configApi.put<void>(`/org/position/${positionId}`, payload),
  /** 删除岗位，被用户引用时仅可停用 */
  remove: (positionId: string) => configApi.delete<void>(`/org/position/${positionId}`),
  /** 启用岗位 */
  enable: (positionId: string) => configApi.post<void>(`/org/position/${positionId}/enable`),
  /** 停用岗位 */
  disable: (positionId: string) => configApi.post<void>(`/org/position/${positionId}/disable`),
  /** 岗位详情 */
  get: (positionId: string) => configApi.get<SysPositionVO>(`/org/position/${positionId}`),
  /** 按机构与部门组合筛选分页查询岗位 */
  page: (query: SysPositionQuery) => configApi.get<PageResult<SysPositionVO>>('/org/position', query),
}

export type PositionApi = typeof positionApi
