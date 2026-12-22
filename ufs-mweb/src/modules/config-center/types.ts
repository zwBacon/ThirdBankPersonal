export interface AppVO {
  id: string
  appCode: string
  appName: string
  appType: string
  icon: string | null
  homeRoute: string | null
  visible: number
  sortNo: number
  status: string
  remark: string | null
}

export interface OrgVO {
  id: string
  orgCode: string
  orgName: string
  shortName: string | null
  appCode: string
  orgType: string
  orgLevel: number
  parentId: string
  parentOrgId: string | null
  orgPath: string | null
  approvalEnabled: number
  leaderName: string | null
  contactPhone: string | null
  address: string | null
  status: string
  sortNo: number
  remark: string | null
}

export interface DeptVO {
  id: string
  deptCode: string
  deptName: string
  appCode: string
  orgId: string
  parentId: string
  deptType: string
  leaderUserId: string | null
  leaderName: string | null
  approvalEnabled: number
  status: string
  sortNo: number
  remark: string | null
}

export interface PositionVO {
  id: string
  positionCode: string
  positionName: string
  deptId: string
  deptName: string | null
  orgId: string | null
  orgName: string | null
  positionLevel: string | null
  approvalEnabled: number
  status: string
  sortNo: number
  description: string | null
  roleIds: string[]
  userCount: number | null
}

export interface RoleVO {
  id: string
  roleCode: string
  roleName: string
  roleCategory: string
  roleType: string
  appCode: string
  dataScope: string
  approvalEnabled: number
  status: string
  description: string | null
  sortNo: number
}

export interface UserVO {
  id: string
  userCode: string
  username: string
  realName: string
  appCode: string
  status: string
  superAdmin: boolean
  mainOrgId: string | null
  mainDeptId: string | null
  mainPositionId: string | null
  orgName: string | null
  deptName: string | null
  positionName: string | null
  approvalEnabled: number
  userType: string
  employeeNo: string | null
  mobile: string | null
  email: string | null
  effectiveStart: string | null
  effectiveEnd: string | null
  mfaFlag: number
  exceptionScope: string | null
  lastLoginTime: string | null
  roleIds: string[]
  roleNames: string[]
  positionIds: string[]
  deptIds: string[]
}

export interface MenuVO {
  id: string
  menuCode: string
  menuName: string
  menuType: string
  appCode: string
  parentCode: string | null
  routeName: string | null
  routePath: string | null
  component: string | null
  icon: string | null
  permissionCode: string | null
  sortNo: number
  visible: number
  status: string
}

export interface PermissionVO {
  id: string
  permissionCode: string
  permissionName: string
  permissionType: string
  appCode: string
  moduleCode: string | null
  parentCode: string | null
  routePath: string | null
  componentPath: string | null
  httpMethod: string | null
  apiPath: string | null
  source: string
  status: string
  sortNo: number
  description: string | null
}

export interface DictTypeVO {
  id: string
  dictTypeCode: string
  dictTypeName: string
  appCode: string
  storageType: string
  status: string
  remark: string | null
}

export interface DictItemVO {
  id: string
  dictTypeCode: string
  itemCode: string
  itemLabel: string
  itemValue: string
  sortNo: number
  status: string
  remark: string | null
}

export interface ApproverUserVO {
  id: string
  username: string
  realName: string
  employeeNo: string | null
  positionId: string
}

export interface ApproverPositionVO {
  id: string
  positionCode: string
  positionName: string
  users: ApproverUserVO[]
}

export interface ApproverDeptVO {
  id: string
  deptCode: string
  deptName: string
  positions: ApproverPositionVO[]
}

export interface ApproverOrgVO {
  id: string
  orgCode: string
  orgName: string
  orgType: string
  depts: ApproverDeptVO[]
}

export interface ApproverValidateVO {
  qualified: boolean
  messages: string[]
}
