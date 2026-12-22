// ============================================================
// approval.ts · 审批中心（模板 / 实例 / 任务）
// ============================================================

export interface FlowNode {
  code?: string
  name: string
  role: string
}

export interface ApprovalNode {
  id?: string
  flowId?: string
  nodeCode?: string
  nodeName: string
  approverOrgId?: string | null
  approverOrgName?: string | null
  approverDeptId?: string | null
  approverDeptName?: string | null
  approverPositionId?: string | null
  approverPositionName?: string | null
  approverUserId?: string | null
  approverUserName?: string | null
  rejectStrategy?: string
  rejectTargetNodeId?: string | null
  allowCc?: number
  ccUserIds?: string | null
  timeoutHours?: number | null
  timeoutAction?: string | null
  timeoutTargetUserId?: string | null
  autoPassRule?: string | null
  commentRequired?: number
  status?: string
  sortNo?: number
  description?: string | null
}

export interface ApprovalFlow {
  id: string
  flowCode: string
  flowName: string
  bizType: string
  nodeConfig: string
  enabledFlag: 'TRUE' | 'FALSE'
  status: 'DRAFT' | 'ACTIVE' | 'DISABLED'
  allowCc: number
  allowSelfApprove: number
  instanceTitleTemplate: string | null
  description: string | null
  nodes?: ApprovalNode[]
  createdAt?: string
  updatedAt?: string
}

export interface ApprovalInstance {
  id: string
  instanceCode: string
  flowId: string
  bizType: string
  bizId: string
  bizTitle: string
  bizCode?: string
  productId?: string
  approvalType?: string
  urgency?: string
  status: 'DRAFT' | 'PENDING' | 'APPROVED' | 'REJECTED' | 'WITHDRAWN' | 'CANCELLED'
  submitterId: string
  submitterName: string
  submittedAt: string
  completedAt?: string
}

export interface ApprovalTask {
  id: string
  instanceId: string
  instanceCode?: string
  instanceStatus?: string
  nodeCode: string
  nodeName: string
  nodeOrder: string
  approverId: string | null
  approverName: string | null
  approverRole: string
  taskStatus: 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED' | 'SKIPPED'
  commentText: string | null
  handledAt: string | null
  bizType?: string
  bizId?: string
  bizTitle?: string
  bizCode?: string
  approvalType?: string
  productId?: string
  productName?: string
  productCode?: string
  lifecycleStage?: string
  approvalStatus?: string
  urgency?: string
  submitterId?: string
  submitterName?: string
  submittedAt?: string
  completedAt?: string
  createdAt?: string
}

export interface ApprovalInstanceDetail {
  instance: ApprovalInstance
  tasks: ApprovalTask[]
}

export interface ApprovalFlowPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  keyword?: string
  bizType?: string
  enabledFlag?: string
}

export interface ApprovalFlowSaveReq {
  flowCode: string
  flowName: string
  bizType: string
  nodeConfig: string
  enabledFlag: 'TRUE' | 'FALSE'
}

export interface ApprovalInstancePageQuery {
  pageNum?: string | number
  pageSize?: string | number
  status?: string
  bizType?: string
}

export interface ApprovalHandleReq {
  taskId: string
  action: 'APPROVE' | 'REJECT' | 'TRANSFER'
  approverId?: string
  approverName?: string
  approverRole?: string
  commentText?: string
}

export interface ApprovalSubmitReq {
  bizType: string
  bizId: string
  flowId: string
  extraData?: Record<string, string>
}
