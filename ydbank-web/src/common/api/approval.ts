/**
 * 平台审批能力接口（《平台能力》10.1-10.4）。
 * 契约来源：config-service 审批中心 Controller，前缀 /config/platform/approval。
 * 产品中心审批中心页面复用之，调用时携带 moduleCode=PRODUCT。
 *
 * ID 说明：后端 long/Long 统一以 JSON 字符串返回，本文件 ID 字段一律按 string 处理，
 * 禁止再做数值转换（全局统一，不再使用 json-bigint 之类的局部方案）。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from '@/configservice/api/client'

/** 审批节点 */
export interface NodeVO {
  id: string
  nodeCode: string
  nodeName: string
  nodeSeq: number
  resolverType: string
  orgId: string | null
  deptId: string | null
  positionId: string | null
  approverId: string | null
  delegateUserId: string | null
  delegateOrgId: string | null
  delegateDeptId: string | null
  delegatePositionId: string | null
  backTargetNodeCode: string | null
  backStrategy: string | null
  opinionRequired: number | null
  timeoutStrategy: string | null
  timeoutWorkdays: number | null
  status: string
  remark: string | null
}

/** 审批流模板 */
export interface FlowVO {
  id: string
  moduleCode: string
  flowCode: string
  flowName: string
  bizType: string
  titlePrefix: string | null
  titleSuffix: string | null
  flowDesc: string | null
  ccUserIds: string | null
  status: string
  remark: string | null
  version: number
}

/** 审批流模板详情 */
export interface FlowDetailVO extends FlowVO {
  nodes: NodeVO[]
}

/** 审批流查询条件 */
export interface FlowQuery {
  flowName?: string
  bizType?: string
  status?: string
  moduleCode?: string
}

/** 审批任务 */
export interface TaskVO {
  id: string
  moduleCode: string
  instanceId: string
  instanceNo: string
  title: string
  bizType: string
  bizNo: string | null
  nodeId: string | null
  nodeName: string
  nodeSeq: number | null
  approverId: string | null
  approverName: string | null
  urgency: string | null
  status: string
  startTime: string | null
  endTime: string | null
  deadline: string | null
  stayMinutes: number | null
  opinion: string | null
  version: number
}

/** 审批实例 */
export interface InstanceVO {
  id: string
  moduleCode: string
  instanceNo: string
  flowId: string
  flowName: string
  bizType: string
  bizId: string
  bizNo: string | null
  title: string
  urgency: string | null
  submitUserId: string | null
  submitUserName: string | null
  submitTime: string | null
  currentNodeId: string | null
  currentNodeName: string | null
  status: string
  timeoutCount: number | null
  deadline: string | null
  finishTime: string | null
  version: number
}

/** 审批实例详情 */
export interface InstanceDetailVO extends InstanceVO {
  tasks: TaskVO[]
  histories: HistoryVO[]
}

/** 审批历史 */
export interface HistoryVO {
  id: string
  instanceId: string
  taskId: string | null
  nodeId: string | null
  nodeName: string | null
  action: string
  operatorId: string | null
  operatorName: string | null
  opinion: string | null
  actionTime: string
  stayMinutes: number | null
}

/** 审批委托 */
export interface DelegateVO {
  id: string
  moduleCode: string
  delegatorId: string | null
  delegatorName: string | null
  delegateeId: string | null
  delegateeName: string | null
  bizType: string | null
  startDate: string
  endDate: string
  status: string
  remark: string | null
  version: number
}

/** 委托新增请求 */
export interface DelegateAdd {
  delegatorId?: string | null
  delegateeId: string
  bizType?: string
  startDate: string
  endDate: string
  remark?: string
}

/** 委托修改请求 */
export interface DelegateUpdate {
  bizType?: string
  startDate: string
  endDate: string
  remark?: string
  version: number
}

/** 待审批任务查询条件 */
export interface TaskQuery {
  status?: string
  urgency?: string
  moduleCode?: string
  pageNum?: number
  pageSize?: number
}

/** 我提交的实例查询条件 */
export interface InstanceQuery {
  status?: string
  bizType?: string
  moduleCode?: string
  pageNum?: number
  pageSize?: number
}

/** 超时统计 */
export interface TimeoutStatVO {
  /** 超时总量：后端 Long 统一字符串化 */
  total: string
  items: { approverId: string; approverName: string | null; total: string }[]
}

/** 审批流新增 / 修改请求 */
export interface FlowAdd {
  /** 目标模块编码：产品中心固定传 PRODUCT */
  moduleCode?: string
  flowName: string
  bizType: string
  titleSuffix?: string | null
  flowDesc?: string | null
  ccUserIds?: string | null
  remark?: string | null
}

/** 节点编排请求项 */
export interface FlowNodeSave {
  nodeCode?: string
  nodeName: string
  resolverType: string
  orgId?: string | null
  deptId?: string | null
  positionId?: string | null
  approverId?: string | null
  delegateUserId?: string | null
  delegateOrgId?: string | null
  delegateDeptId?: string | null
  delegatePositionId?: string | null
  backTargetNodeCode?: string | null
  backStrategy?: string | null
  opinionRequired?: number | null
  timeoutStrategy?: string | null
  timeoutWorkdays?: number | null
  remark?: string | null
}

export const approvalFlowApi = {
  list: (query: FlowQuery) => configApi.get<FlowVO[]>('/platform/approval/flow', query),

  detail: (flowId: string, moduleCode?: string) =>
    configApi.get<FlowDetailVO>(`/platform/approval/flow/${flowId}`, { moduleCode }),

  add: (payload: FlowAdd) => configApi.post<string>('/platform/approval/flow', payload),

  update: (flowId: string, payload: FlowAdd) =>
    configApi.put<void>(`/platform/approval/flow/${flowId}`, payload),

  saveNodes: (flowId: string, nodes: FlowNodeSave[], moduleCode?: string) =>
    configApi.put<void>(`/platform/approval/flow/${flowId}/nodes`, { moduleCode, nodes }),

  enable: (flowId: string, moduleCode?: string) =>
    configApi.post<void>(`/platform/approval/flow/${flowId}/enable`, null, {
      params: { moduleCode },
    }),

  disable: (flowId: string, moduleCode?: string) =>
    configApi.post<void>(`/platform/approval/flow/${flowId}/disable`, null, {
      params: { moduleCode },
    }),

  copy: (flowId: string, moduleCode?: string) =>
    configApi.post<string>(`/platform/approval/flow/${flowId}/copy`, null, {
      params: { moduleCode },
    }),

  remove: (flowId: string, moduleCode?: string) =>
    configApi.delete<void>(`/platform/approval/flow/${flowId}`, { params: { moduleCode } }),
}

export const approvalTaskApi = {
  page: (query: TaskQuery) =>
    configApi.get<PageResult<TaskVO>>('/platform/approval/task', query),
  submitted: (query: InstanceQuery) =>
    configApi.get<PageResult<InstanceVO>>('/platform/approval/task/submitted', query),
  /** 待审批数量：后端 long 统一字符串化 */
  pendingCount: (moduleCode?: string) =>
    configApi.get<string>('/platform/approval/task/pending-count', { moduleCode }),
  instance: (instanceId: string) =>
    configApi.get<InstanceDetailVO>(`/platform/approval/task/instances/${instanceId}`),
  history: (instanceId: string) =>
    configApi.get<HistoryVO[]>(`/platform/approval/task/instances/${instanceId}/history`),
  approve: (taskId: string, opinion?: string) =>
    configApi.post<void>(`/platform/approval/task/${taskId}/approve`, { opinion }),
  reject: (taskId: string, opinion: string) =>
    configApi.post<void>(`/platform/approval/task/${taskId}/reject`, { opinion }),
  returnBack: (taskId: string, opinion?: string) =>
    configApi.post<void>(`/platform/approval/task/${taskId}/return`, { opinion }),
  transfer: (taskId: string, targetUserId: string, opinion?: string) =>
    configApi.post<void>(`/platform/approval/task/${taskId}/transfer`, { targetUserId, opinion }),
  terminate: (instanceId: string) =>
    configApi.post<void>(`/platform/approval/task/instances/${instanceId}/terminate`),
  timeoutStatistics: (moduleCode?: string) =>
    configApi.get<TimeoutStatVO>('/platform/approval/task/timeout-statistics', { moduleCode }),
}

export const approvalDelegateApi = {
  list: (moduleCode?: string) =>
    configApi.get<DelegateVO[]>('/platform/approval/delegate', { moduleCode }),
  add: (payload: DelegateAdd) =>
    configApi.post<string>('/platform/approval/delegate', payload),
  update: (delegateId: string, payload: DelegateUpdate) =>
    configApi.put<void>(`/platform/approval/delegate/${delegateId}`, payload),
  revoke: (delegateId: string) =>
    configApi.post<void>(`/platform/approval/delegate/${delegateId}/revoke`),
}