// ============================================================
// audit.ts · 审计日志
// 来源：API_CONTRACT.md §3.20
// ============================================================

export interface AuditLog {
  id: string
  logCode: string
  bizModule: string
  bizType: string
  bizId: string
  productId: string
  productCode: string
  productName: string
  httpMethod: string
  operationType: string
  operationDesc: string
  requestUri: string
  resultFlag: 'SUCCESS' | 'FAILED'
  errorMsg: string
  operatorId: string
  operatorName: string
  operatorRole: string
  ipAddress: string
  sourceChannel: 'PC' | 'APP' | 'SYSTEM'
  requestId: string
  createdAt: string
}

export interface AuditLogPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  operationType?: string
  resultFlag?: string
  keyword?: string
}

// TODO 联调时验证字段完整性
