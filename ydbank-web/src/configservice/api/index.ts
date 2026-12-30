/**
 * 配置中心接口出口：客户端与各业务接口统一从此处引用。
 */
export { configApi } from './client'
export { orgApi, type SysOrgVO, type SysOrgQuery, type SysOrgSave, type SysOrgReference } from './org'
export { deptApi, type SysDeptVO, type SysDeptQuery, type SysDeptSave } from './dept'
export { positionApi, type SysPositionVO, type SysPositionQuery, type SysPositionSave } from './position'
export {
  roleApi,
  type SysRoleVO,
  type SysRoleDetail,
  type SysRoleQuery,
  type SysRoleSave,
  type SysRoleGrant,
  type SysPermissionGroup,
  type SysPermissionOption,
} from './role'
export { userApi, type SysUserVO, type SysUserQuery, type SysUserSave } from './user'
export { menuApi, type SysMenuVO, type SysMenuQuery, type SysMenuSave } from './menu'
export {
  permissionApi,
  type SysPermissionVO,
  type SysPermissionQuery,
  type SysPermissionSave,
  type SysPermissionRole,
} from './permission'
export { dictApi, type DictTypeVO, type DictItemVO, type DictTypeQuery, type DictTypeSave, type DictItemSave } from './dict'
export { paramApi, type ParamVO } from './param'
export { calendarApi, type CalendarVO, type CalendarSave } from './calendar'
