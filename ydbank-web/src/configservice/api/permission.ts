/**
 * 权限管理接口（《菜单与权限》9.2）。
 * 契约来源：config-service SysPermissionController，前缀 /config/permission。
 * 权限资源只能由启动扫描注册，不提供手工新增接口（R-012）。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from './client'

/** 权限资源视图 */
export interface SysPermissionVO {
  id: string
  moduleCode: string
  menuId: string | null
  menuName: string | null
  permCode: string
  permName: string
  /** CREATE/DELETE/UPDATE/QUERY/TRADE/FILE/OTHER */
  permType: string
  /** 权限分组，空值表示未分组待归类 */
  groupName: string | null
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
  /** 乐观锁版本号：当前 VO 未返回，修改接口要求必填（见 docs/progress.md 待确认项） */
  version?: number
}

/** 权限资源查询条件 */
export interface SysPermissionQuery {
  moduleCode?: string
  permCode?: string
  permName?: string
  permType?: string
  groupName?: string
  status?: string
  pageNum?: number
  pageSize?: number
}

/** 权限资源修改请求：仅可编辑名称与分组 */
export interface SysPermissionSave {
  permName: string
  groupName?: string
  remark?: string
  version?: number
}

/** 引用该权限资源的角色 */
export interface SysPermissionRole {
  roleId: string
  roleCode: string
  roleName: string
  status: string
}

export const permissionApi = {
  /** 分页查询权限资源 */
  page: (query: SysPermissionQuery) => configApi.get<PageResult<SysPermissionVO>>('/permission', query),
  /** 编辑权限名称与分组 */
  update: (permissionId: string, payload: SysPermissionSave) =>
    configApi.put<void>(`/permission/${permissionId}`, payload),
  /** 启用权限资源 */
  enable: (permissionId: string) => configApi.post<void>(`/permission/${permissionId}/enable`),
  /** 停用权限资源：网关拦截该权限码并返回 423 */
  disable: (permissionId: string) => configApi.post<void>(`/permission/${permissionId}/disable`),
  /** 查看引用该权限资源的角色 */
  references: (permissionId: string) =>
    configApi.get<SysPermissionRole[]>(`/permission/${permissionId}/roles`),
}

export type PermissionApi = typeof permissionApi
