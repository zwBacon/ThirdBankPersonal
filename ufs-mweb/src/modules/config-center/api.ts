import { createService } from '@/api/request'
import type { PageResult, Result } from '@/types/api'
import type {
  AppVO,
  ApproverOrgVO,
  ApproverUserVO,
  ApproverValidateVO,
  DeptVO,
  DictItemVO,
  DictTypeVO,
  MenuVO,
  OrgVO,
  PermissionVO,
  PositionVO,
  RoleVO,
  UserVO,
} from './types'

/**
 * 配置中心接口（网关 /api/iam）。
 * 后端统一 Result，分页接口返回 Result<PageResult>，此处统一解包为 PageResult。
 */
const http = createService('/api/iam')
const { get, post, put, deleteApi } = http

async function pageData<T>(url: string, params?: object): Promise<PageResult<T>> {
  const body = await get<Result<PageResult<T>>>(url, params)
  return body.data
}

export const configApi = {
  /* ==================== 业务中心 ==================== */
  apps: async (): Promise<AppVO[]> => {
    const body = await get<Result<AppVO[]>>('/apps')
    return body.data
  },
  updateApp: async (id: string, data: Partial<AppVO>): Promise<AppVO> => {
    const body = await put<Result<AppVO>>(`/apps/${id}`, data)
    return body.data
  },

  /* ==================== 机构 ==================== */
  orgs: async (params?: Record<string, unknown>): Promise<OrgVO[]> => {
    const body = await get<Result<OrgVO[]>>('/orgs', params)
    return body.data
  },
  orgPage: (params: Record<string, unknown>) => pageData<OrgVO>('/orgs/page', params),
  createOrg: async (data: Record<string, unknown>): Promise<OrgVO> => {
    const body = await post<Result<OrgVO>>('/orgs', data)
    return body.data
  },
  updateOrg: async (id: string, data: Record<string, unknown>): Promise<OrgVO> => {
    const body = await put<Result<OrgVO>>(`/orgs/${id}`, data)
    return body.data
  },
  updateOrgStatus: async (id: string, status: string): Promise<void> => {
    await put<Result<boolean>>(`/orgs/${id}/status?status=${status}`)
  },
  deleteOrg: async (id: string): Promise<void> => {
    await deleteApi<Result<boolean>>(`/orgs/${id}`)
  },

  /* ==================== 部门 ==================== */
  depts: async (params?: Record<string, unknown>): Promise<DeptVO[]> => {
    const body = await get<Result<DeptVO[]>>('/depts', params)
    return body.data
  },
  deptPage: (params: Record<string, unknown>) => pageData<DeptVO>('/depts/page', params),
  createDept: async (data: Record<string, unknown>): Promise<DeptVO> => {
    const body = await post<Result<DeptVO>>('/depts', data)
    return body.data
  },
  updateDept: async (id: string, data: Record<string, unknown>): Promise<DeptVO> => {
    const body = await put<Result<DeptVO>>(`/depts/${id}`, data)
    return body.data
  },
  updateDeptStatus: async (id: string, status: string): Promise<void> => {
    await put<Result<boolean>>(`/depts/${id}/status?status=${status}`)
  },
  deleteDept: async (id: string): Promise<void> => {
    await deleteApi<Result<boolean>>(`/depts/${id}`)
  },

  /* ==================== 岗位 ==================== */
  positions: async (params?: Record<string, unknown>): Promise<PositionVO[]> => {
    const body = await get<Result<PositionVO[]>>('/positions', params)
    return body.data
  },
  positionPage: (params: Record<string, unknown>) => pageData<PositionVO>('/positions/page', params),
  createPosition: async (data: Record<string, unknown>): Promise<PositionVO> => {
    const body = await post<Result<PositionVO>>('/positions', data)
    return body.data
  },
  updatePosition: async (id: string, data: Record<string, unknown>): Promise<PositionVO> => {
    const body = await put<Result<PositionVO>>(`/positions/${id}`, data)
    return body.data
  },
  updatePositionStatus: async (id: string, status: string): Promise<void> => {
    await put<Result<boolean>>(`/positions/${id}/status?status=${status}`)
  },
  deletePosition: async (id: string): Promise<void> => {
    await deleteApi<Result<boolean>>(`/positions/${id}`)
  },

  /* ==================== 角色 ==================== */
  roles: async (params?: Record<string, unknown>): Promise<RoleVO[]> => {
    const body = await get<Result<RoleVO[]>>('/roles', params)
    return body.data
  },
  rolePage: (params: Record<string, unknown>) => pageData<RoleVO>('/roles/page', params),
  createRole: async (data: Record<string, unknown>): Promise<RoleVO> => {
    const body = await post<Result<RoleVO>>('/roles', data)
    return body.data
  },
  updateRole: async (id: string, data: Record<string, unknown>): Promise<RoleVO> => {
    const body = await put<Result<RoleVO>>(`/roles/${id}`, data)
    return body.data
  },
  updateRoleStatus: async (id: string, status: string): Promise<void> => {
    await put<Result<boolean>>(`/roles/${id}/status?status=${status}`)
  },
  deleteRole: async (id: string): Promise<void> => {
    await deleteApi<Result<boolean>>(`/roles/${id}`)
  },
  rolePermissions: async (id: string): Promise<string[]> => {
    const body = await get<Result<string[]>>(`/roles/${id}/permissions`)
    return body.data
  },
  saveRolePermissions: async (id: string, permissionIds: string[]): Promise<void> => {
    await put<Result<boolean>>(`/roles/${id}/permissions`, { permissionIds })
  },

  /* ==================== 用户 ==================== */
  userPage: (params: Record<string, unknown>) => pageData<UserVO>('/users/page', params),
  createUser: async (data: Record<string, unknown>): Promise<UserVO> => {
    const body = await post<Result<UserVO>>('/users', data)
    return body.data
  },
  updateUser: async (id: string, data: Record<string, unknown>): Promise<UserVO> => {
    const body = await put<Result<UserVO>>(`/users/${id}`, data)
    return body.data
  },
  deleteUser: async (id: string): Promise<void> => {
    await deleteApi<Result<boolean>>(`/users/${id}`)
  },
  updateUserStatus: async (id: string, status: string, reason?: string): Promise<void> => {
    await put<Result<boolean>>(`/users/${id}/status`, { status, reason })
  },
  resetUserPassword: async (id: string, password: string): Promise<void> => {
    await put<Result<boolean>>(`/users/${id}/password`, { password })
  },

  /* ==================== 审批人候选 ==================== */
  approverTree: async (): Promise<ApproverOrgVO[]> => {
    const body = await get<Result<ApproverOrgVO[]>>('/approvers/tree')
    return body.data
  },
  approverUsers: async (positionId: string): Promise<ApproverUserVO[]> => {
    const body = await get<Result<ApproverUserVO[]>>('/approvers/users', { positionId })
    return body.data
  },
  validateApprover: async (params: Record<string, unknown>): Promise<ApproverValidateVO> => {
    const body = await get<Result<ApproverValidateVO>>('/approvers/validate', params)
    return body.data
  },

  /* ==================== 菜单 ==================== */
  menuPage: (params: Record<string, unknown>) => pageData<MenuVO>('/menus/page', params),
  updateMenu: async (id: string, data: Record<string, unknown>): Promise<MenuVO> => {
    const body = await put<Result<MenuVO>>(`/menus/${id}`, data)
    return body.data
  },

  /* ==================== 权限 ==================== */
  permissionPage: (params: Record<string, unknown>) => pageData<PermissionVO>('/permissions/page', params),
  permissions: async (appCode?: string, permissionType?: string): Promise<PermissionVO[]> => {
    const body = await get<Result<PermissionVO[]>>('/permissions', { appCode, permissionType })
    return body.data
  },
  updatePermission: async (id: string, data: Record<string, unknown>): Promise<PermissionVO> => {
    const body = await put<Result<PermissionVO>>(`/permissions/${id}`, data)
    return body.data
  },
  deletePermission: async (id: string): Promise<void> => {
    await deleteApi<Result<boolean>>(`/permissions/${id}`)
  },

  /* ==================== 字典 ==================== */
  dictTypes: async (appCode?: string): Promise<DictTypeVO[]> => {
    const body = await get<Result<DictTypeVO[]>>('/dicts/types', { appCode })
    return body.data
  },
  dictTypePage: (params: Record<string, unknown>) => pageData<DictTypeVO>('/dicts/types/page', params),
  createDictType: async (data: Record<string, unknown>): Promise<DictTypeVO> => {
    const body = await post<Result<DictTypeVO>>('/dicts/types', data)
    return body.data
  },
  updateDictType: async (id: string, data: Record<string, unknown>): Promise<DictTypeVO> => {
    const body = await put<Result<DictTypeVO>>(`/dicts/types/${id}`, data)
    return body.data
  },
  deleteDictType: async (id: string): Promise<void> => {
    await deleteApi<Result<boolean>>(`/dicts/types/${id}`)
  },
  dictItems: async (typeCode: string): Promise<DictItemVO[]> => {
    const body = await get<Result<DictItemVO[]>>(`/dicts/types/${typeCode}/items`)
    return body.data
  },
  createDictItem: async (typeCode: string, data: Record<string, unknown>): Promise<DictItemVO> => {
    const body = await post<Result<DictItemVO>>(`/dicts/types/${typeCode}/items`, data)
    return body.data
  },
  updateDictItem: async (id: string, data: Record<string, unknown>): Promise<DictItemVO> => {
    const body = await put<Result<DictItemVO>>(`/dicts/items/${id}`, data)
    return body.data
  },
  deleteDictItem: async (id: string): Promise<void> => {
    await deleteApi<Result<boolean>>(`/dicts/items/${id}`)
  },
}
