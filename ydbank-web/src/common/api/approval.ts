/**
 * 平台审批能力接口（《平台能力》10.1-10.4）。
 * 契约来源：config-service 审批中心 Controller，前缀 /config/platform/approval。
 * 产品中心审批中心页面复用之，调用时携带 moduleCode=PRODUCT。
 */
import type { PageResult } from '@/common/api/types'
import { configApi } from '@/configservice/api/client'

/** 审批节点 */
export interface NodeVO {
  id: number
  nodeCode: string
  nodeName: string
  nodeSeq: number
  /** POSITION-按岗位解析 / SPECIFIED-指定人 */
  resolverType: string
  orgId: number | null
  deptId: number | null
  positionId: number | null
  approverId: number | null
  delegateUserId: number | null
  backStrategy: string | null
  opinionRequired: number | null
  timeoutStrategy: string | null
  timeoutWorkdays: number | null
  status: string
  remark: string | null
}

/** 审批流模板 */
export interface FlowVO {
  id: number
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
  id: number
  moduleCode: string
  instanceId: number
  instanceNo: string
  title: string
  bizType: string
  bizNo: string | null
  nodeId: number | null
  nodeName: string
  nodeSeq: number | null
  approverId: number | null
  approverName: string | null
  /** NORMAL/IMPORTANT/URGENT */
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
  id: number
  moduleCode: string
  instanceNo: string
  flowId: number
  flowName: string
  bizType: string
  bizId: string
  bizNo: string | null
  title: string
  urgency: string | null
  submitUserId: number | null
  submitUserName: string | null
  submitTime: string | null
  currentNodeId: number | null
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
  id: number
  instanceId: number
  taskId: number | null
  nodeId: number | null
  nodeName: string | null
  action: string
  operatorId: number | null
  operatorName: string | null
  opinion: string | null
  actionTime: string
  stayMinutes: number | null
}

/** 审批委托 */
export interface DelegateVO {
  id: number
  moduleCode: string
  delegatorId: number | null
  delegatorName: string | null
  delegateeId: number | null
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
  delegatorId?: number | null
  delegateeId: number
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
  total: number
  items: { approverId: number; approverName: string | null; total: number }[]
}

/** 审批流新增 / 修改请求 */
export interface FlowAdd {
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
  orgId?: number | null
  deptId?: number | null
  positionId?: number | null
  approverId?: number | null
  delegateUserId?: number | null
  backStrategy?: string | null
  opinionRequired?: number | null
  timeoutStrategy?: string | null
  timeoutWorkdays?: number | null
  remark?: string | null
}

export const approvalFlowApi = {
  /** 审批流模板清单 */
  list: (query: FlowQuery) => configApi.get<FlowVO[]>('/platform/approval/flow', query),
  /** 模板详情与节点 */
  detail: (flowId: number) => configApi.get<FlowDetailVO>(`/platform/approval/flow/${flowId}`),
  /** 新增模板：自动创建固定三节点 */
  add: (payload: FlowAdd) => configApi.post<number>('/platform/approval/flow', payload),
  /** 修改模板基础信息 */
  update: (flowId: number, payload: FlowAdd) =>
    configApi.put<void>(`/platform/approval/flow/${flowId}`, payload),
  /** 节点编排：整体提交节点列表 */
  saveNodes: (flowId: number, nodes: FlowNodeSave[]) =>
    configApi.put<void>(`/platform/approval/flow/${flowId}/nodes`, { nodes }),
  /** 启用模板 */
  enable: (flowId: number) => configApi.post<void>(`/platform/approval/flow/${flowId}/enable`),
  /** 停用模板 */
  disable: (flowId: number) => configApi.post<void>(`/platform/approval/flow/${flowId}/disable`),
  /** 复制模板 */
  copy: (flowId: number) => configApi.post<number>(`/platform/approval/flow/${flowId}/copy`),
  /** 删除模板 */
  remove: (flowId: number) => configApi.delete<void>(`/platform/approval/flow/${flowId}`),
}

export const approvalTaskApi = {
  /** 待我审批任务分页 */
  page: (query: TaskQuery) => configApi.get<PageResult<TaskVO>>('/platform/approval/task', query),
  /** 我提交的实例分页 */
  submitted: (query: InstanceQuery) =>
    configApi.get<PageResult<InstanceVO>>('/platform/approval/task/submitted', query),
  /** 菜单角标：当前用户待审批任务数（契约未声明模块入参，按需随查询参数携带） */
  pendingCount: (moduleCode?: string) =>
    configApi.get<number>('/platform/approval/task/pending-count', { moduleCode }),
  /** 实例详情：含任务与审批历史 */
  instance: (instanceId: number) =>
    configApi.get<InstanceDetailVO>(`/platform/approval/task/instances/${instanceId}`),
  /** 审批历史 */
  history: (instanceId: number) =>
    configApi.get<HistoryVO[]>(`/platform/approval/task/instances/${instanceId}/history`),
  /** 审批通过 */
  approve: (taskId: number, opinion?: string) =>
    configApi.post<void>(`/platform/approval/task/${taskId}/approve`, { opinion }),
  /** 审批拒绝 */
  reject: (taskId: number, opinion: string) =>
    configApi.post<void>(`/platform/approval/task/${taskId}/reject`, { opinion }),
  /** 审批退回 */
  returnBack: (taskId: number, opinion?: string) =>
    configApi.post<void>(`/platform/approval/task/${taskId}/return`, { opinion }),
  /** 加签转办 */
  transfer: (taskId: number, targetUserId: number, opinion?: string) =>
    configApi.post<void>(`/platform/approval/task/${taskId}/transfer`, { targetUserId, opinion }),
  /** 终止流程 */
  terminate: (instanceId: number) =>
    configApi.post<void>(`/platform/approval/task/instances/${instanceId}/terminate`),
  /** 超时统计 */
  timeoutStatistics: (moduleCode?: string) =>
    configApi.get<TimeoutStatVO>('/platform/approval/task/timeout-statistics', { moduleCode }),
}

export const approvalDelegateApi = {
  /** 委托清单 */
  list: (moduleCode?: string) =>
    configApi.get<DelegateVO[]>('/platform/approval/delegate', { moduleCode }),
  /** 新增委托 */
  add: (payload: DelegateAdd) => configApi.post<number>('/platform/approval/delegate', payload),
  /** 修改委托期限与业务类型 */
  update: (delegateId: number, payload: DelegateUpdate) =>
    configApi.put<void>(`/platform/approval/delegate/${delegateId}`, payload),
  /** 撤销委托 */
  revoke: (delegateId: number) => configApi.post<void>(`/platform/approval/delegate/${delegateId}/revoke`),
}
