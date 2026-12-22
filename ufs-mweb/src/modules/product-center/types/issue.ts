// ============================================================
// issue.ts · 发行管理
// 来源：API_CONTRACT.md §3.9
// ============================================================

export interface ProductIssue {
  id: string
  issueCode: string
  issueName: string
  productId: string
  productName: string
  productCode: string
  issueMode: string
  targetType: string
  issueAmount: string
  subscribedAmount: string
  frozenAmount: string
  rate: string
  raiseStartDate: string
  raiseEndDate: string
  maturityDate: string
  complianceStatus: 'PENDING' | 'PASS' | 'FAIL'
  complianceCheckedAt: string | null
  issueStatus: 'PENDING' | 'ISSUING' | 'COMPLETED' | 'CANCELLED'
  approverId: string | null
  approverName: string | null
  approvedAt: string | null
  createdBy: string
  createdAt: string
}

export interface IssueChannel {
  id: string
  issueId: string
  channelCode: string
  channelName: string
}

export interface IssueDetail {
  issue: ProductIssue
  channels: IssueChannel[]
}

export interface IssuePageQuery {
  pageNum?: string | number
  pageSize?: string | number
  issueName?: string
  productId?: string
  issueStatus?: string
}

export interface ProductIssueSaveReq {
  issueCode?: string
  issueName: string
  productId: string
  issueMode: string
  targetType: string
  issueAmount: string
  rate: string
  raiseStartDate: string
  raiseEndDate: string
  maturityDate: string
  channelCodes?: string[]
  version?: number
}

export interface ComplianceCheckResp {
  result: 'PASS' | 'FAIL'
  checkedAt: string
  message: string
  failedItems: Array<{ field: string; reason: string }>
}

// TODO 联调时验证字段完整性
