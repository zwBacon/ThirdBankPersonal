/**
 * 部门管理接口（《配置中心 · 组织结构》8.2）。
 * 契约来源：config-service SysDeptController，前缀 /config/org/dept。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from './client'

/** 部门视图 */
export interface SysDeptVO {
  id: string
  deptCode: string
  deptName: string
  orgId: string
  orgName: string
  sortNo: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
  /** 乐观锁版本号：当前 VO 未返回，修改接口要求必填（见 docs/progress.md 待确认项） */
  version?: number
}

/** 部门查询条件 */
export interface SysDeptQuery {
  orgId?: string | null
  deptCode?: string
  deptName?: string
  status?: string
  pageNum?: number
  pageSize?: number
}

/** 部门新增 / 修改请求 */
export interface SysDeptSave {
  deptCode: string
  deptName: string
  orgId: string | null
  sortNo?: number | null
  remark?: string
  version?: number
}

export const deptApi = {
  /** 新增部门，返回部门 ID（后端 Result<Long>，JSON 为字符串） */
  add: (payload: SysDeptSave) => configApi.post<string>('/org/dept', payload),
  /** 修改部门 */
  update: (deptId: string, payload: SysDeptSave) => configApi.put<void>(`/org/dept/${deptId}`, payload),
  /** 删除部门，被岗位或用户引用时仅可停用 */
  remove: (deptId: string) => configApi.delete<void>(`/org/dept/${deptId}`),
  /** 启用部门 */
  enable: (deptId: string) => configApi.post<void>(`/org/dept/${deptId}/enable`),
  /** 停用部门 */
  disable: (deptId: string) => configApi.post<void>(`/org/dept/${deptId}/disable`),
  /** 部门详情 */
  get: (deptId: string) => configApi.get<SysDeptVO>(`/org/dept/${deptId}`),
  /** 按机构筛选分页查询部门 */
  page: (query: SysDeptQuery) => configApi.get<PageResult<SysDeptVO>>('/org/dept', query),
}

export type DeptApi = typeof deptApi
