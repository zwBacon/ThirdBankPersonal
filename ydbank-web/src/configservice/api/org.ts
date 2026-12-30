/**
 * 机构管理接口（《配置中心 · 组织结构》8.1）。
 * 契约来源：config-service SysOrgController，前缀 /config/org。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from './client'

/** 机构视图 */
export interface SysOrgVO {
  id: number
  orgCode: string
  orgName: string
  /** INTERNAL-内部 / EXTERNAL-外部 */
  orgType: string
  parentId: number | null
  parentName: string | null
  orgPath: string
  orgLevel: number
  sortNo: number
  contactName: string | null
  contactPhone: string | null
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
  /** 乐观锁版本号：当前 VO 未返回，修改接口要求必填（见 docs/progress.md 待确认项） */
  version?: number
  /** 下级机构，仅树形查询填充 */
  children?: SysOrgVO[]
}

/** 机构查询条件 */
export interface SysOrgQuery {
  rootId?: number | null
  parentId?: number | null
  orgCode?: string
  orgName?: string
  orgType?: string
  status?: string
  pageNum?: number
  pageSize?: number
}

/** 机构新增 / 修改请求 */
export interface SysOrgSave {
  orgCode: string
  orgName: string
  orgType: string
  parentId?: number | null
  sortNo?: number | null
  contactName?: string
  contactPhone?: string
  remark?: string
  version?: number
}

/** 引用条目 */
export interface SysOrgReferenceItem {
  refId: number
  refCode: string
  refName: string
  status: string
}

/** 机构引用关系 */
export interface SysOrgReference {
  orgId: number
  depts: SysOrgReferenceItem[]
  users: SysOrgReferenceItem[]
  products: SysOrgReferenceItem[]
}

export const orgApi = {
  /** 新增机构，返回机构 ID */
  add: (payload: SysOrgSave) => configApi.post<number>('/org', payload),
  /** 修改机构，机构代码与机构类型不可修改 */
  update: (orgId: number, payload: SysOrgSave) => configApi.put<void>(`/org/${orgId}`, payload),
  /** 删除机构，被引用时仅可停用 */
  remove: (orgId: number) => configApi.delete<void>(`/org/${orgId}`),
  /** 启用机构 */
  enable: (orgId: number) => configApi.post<void>(`/org/${orgId}/enable`),
  /** 停用机构 */
  disable: (orgId: number) => configApi.post<void>(`/org/${orgId}/disable`),
  /** 机构详情 */
  get: (orgId: number) => configApi.get<SysOrgVO>(`/org/${orgId}`),
  /** 内部机构树 */
  tree: (query: SysOrgQuery) => configApi.get<SysOrgVO[]>('/org/tree', query),
  /** 外部机构分页列表 */
  external: (query: SysOrgQuery) => configApi.get<PageResult<SysOrgVO>>('/org/external', query),
  /** 机构引用关系：部门、用户与产品 */
  references: (orgId: number) => configApi.get<SysOrgReference>(`/org/${orgId}/references`),
}

export type OrgApi = typeof orgApi
