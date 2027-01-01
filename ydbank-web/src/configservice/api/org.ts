/**
 * 机构管理接口（《配置中心 · 组织结构》8.1）。
 * 契约来源：config-service SysOrgController，前缀 /config/org。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from './client'

/** 机构视图 */
export interface SysOrgVO {
  /** 雪花 ID 由后端以字符串返回 */
  id: string
  orgCode: string
  orgName: string
  /** INTERNAL-内部 / EXTERNAL-外部 */
  orgType: string
  parentId: string | null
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
  rootId?: string | null
  parentId?: string | null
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
  parentId?: string | null
  sortNo?: number | null
  contactName?: string
  contactPhone?: string
  remark?: string
  version?: number
}

/** 引用条目 */
export interface SysOrgReferenceItem {
  refId: string
  refCode: string
  refName: string
  status: string
}

/** 机构引用关系 */
export interface SysOrgReference {
  orgId: string
  depts: SysOrgReferenceItem[]
  users: SysOrgReferenceItem[]
  products: SysOrgReferenceItem[]
}

export const orgApi = {
  /** 新增机构，返回机构 ID（后端 Result<Long>，JSON 为字符串） */
  add: (payload: SysOrgSave) => configApi.post<string>('/org', payload),
  /** 修改机构，机构代码与机构类型不可修改 */
  update: (orgId: string, payload: SysOrgSave) => configApi.put<void>(`/org/${orgId}`, payload),
  /** 删除机构，被引用时仅可停用 */
  remove: (orgId: string) => configApi.delete<void>(`/org/${orgId}`),
  /** 启用机构 */
  enable: (orgId: string) => configApi.post<void>(`/org/${orgId}/enable`),
  /** 停用机构 */
  disable: (orgId: string) => configApi.post<void>(`/org/${orgId}/disable`),
  /** 机构详情 */
  get: (orgId: string) => configApi.get<SysOrgVO>(`/org/${orgId}`),
  /** 内部机构树 */
  tree: (query: SysOrgQuery) => configApi.get<SysOrgVO[]>('/org/tree', query),
  /** 外部机构分页列表 */
  external: (query: SysOrgQuery) => configApi.get<PageResult<SysOrgVO>>('/org/external', query),
  /** 机构引用关系：部门、用户与产品 */
  references: (orgId: string) => configApi.get<SysOrgReference>(`/org/${orgId}/references`),
}

export type OrgApi = typeof orgApi

/** 组织选项：审批节点四级联动只读取数 */
export interface OrgOptionVO {
  id: string
  name: string
  parentId: string | null
  /** 完整路径，如「云盾银行总行 / 产品管理部 / 产品经理岗 / 张伟」 */
  path: string
}

/**
 * 组织选项接口（配置中心只读契约，前缀 /config/org/option）。
 * 审批节点「机构 → 部门 → 岗位 → 用户」四级联动取数，仅返回启用数据。
 */
export const orgOptionApi = {
  /** 内部机构选项 */
  orgs: () => configApi.get<OrgOptionVO[]>('/org/option/orgs'),
  /** 机构下的部门选项 */
  depts: (orgId: string) => configApi.get<OrgOptionVO[]>('/org/option/depts', { orgId }),
  /** 部门下的岗位选项 */
  positions: (deptId: string) => configApi.get<OrgOptionVO[]>('/org/option/positions', { deptId }),
  /** 岗位下的用户选项；不传岗位时返回全部启用用户（抄送人下拉） */
  users: (positionId?: string | null) =>
    configApi.get<OrgOptionVO[]>('/org/option/users', { positionId }),
}

export type OrgOptionApi = typeof orgOptionApi
