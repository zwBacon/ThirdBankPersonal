/**
 * 角色管理接口（《配置中心 · 组织结构》8.4）。
 * 契约来源：config-service SysRoleController，前缀 /config/org/role。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from './client'

/** 角色视图 */
export interface SysRoleVO {
  id: string
  roleCode: string
  roleName: string
  /** SYSTEM-内置角色 / BUSINESS-业务角色 */
  roleType: string
  /** 1-超级管理员角色 / 0-否 */
  superAdminFlag: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
  /** 乐观锁版本号：当前 VO 未返回，修改接口要求必填（见 docs/progress.md 待确认项） */
  version?: number
}

/** 角色详情：基本信息与三部分授权 */
export interface SysRoleDetail extends SysRoleVO {
  /** 页面可见：已授权菜单 ID */
  menuIds: string[]
  /** 接口权限：已授权权限码 */
  permissionCodes: string[]
  /** 模块范围：可管理模块编码 */
  moduleCodes: string[]
}

/** 角色查询条件 */
export interface SysRoleQuery {
  roleCode?: string
  roleName?: string
  status?: string
  pageNum?: number
  pageSize?: number
}

/** 角色新增 / 修改请求 */
export interface SysRoleSave {
  roleCode: string
  roleName: string
  remark?: string
  version?: number
}

/** 角色授权请求：三部分整体提交 */
export interface SysRoleGrant {
  menuIds: string[]
  permissionCodes: string[]
  moduleCodes: string[]
}

/** 权限码选项 */
export interface SysPermissionOption {
  permCode: string
  permName: string
  permType: string
  menuId: string | null
  menuName: string | null
  status: string
}

/** 按页面分组的权限码清单 */
export interface SysPermissionGroup {
  menuId: string | null
  menuName: string
  permissions: SysPermissionOption[]
}

export const roleApi = {
  /** 新增角色，返回角色 ID（后端 Result<Long>，JSON 为字符串） */
  add: (payload: SysRoleSave) => configApi.post<string>('/org/role', payload),
  /** 修改角色，角色编码不可修改 */
  update: (roleId: string, payload: SysRoleSave) => configApi.put<void>(`/org/role/${roleId}`, payload),
  /** 删除角色，被引用时仅可停用 */
  remove: (roleId: string) => configApi.delete<void>(`/org/role/${roleId}`),
  /** 启用角色 */
  enable: (roleId: string) => configApi.post<void>(`/org/role/${roleId}/enable`),
  /** 停用角色 */
  disable: (roleId: string) => configApi.post<void>(`/org/role/${roleId}/disable`),
  /** 授权：页面可见、接口权限、模块范围整体提交 */
  grant: (roleId: string, payload: SysRoleGrant) => configApi.put<void>(`/org/role/${roleId}/grant`, payload),
  /** 角色详情（含三部分授权） */
  detail: (roleId: string) => configApi.get<SysRoleDetail>(`/org/role/${roleId}`),
  /** 分页查询角色 */
  page: (query: SysRoleQuery) => configApi.get<PageResult<SysRoleVO>>('/org/role', query),
  /** 权限码清单，按所属页面分组 */
  permissionOptions: (moduleCode?: string) =>
    configApi.get<SysPermissionGroup[]>('/org/role/permission-options', { moduleCode }),
}

export type RoleApi = typeof roleApi
