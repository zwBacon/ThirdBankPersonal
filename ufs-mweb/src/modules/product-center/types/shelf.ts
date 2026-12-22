// ============================================================
// shelf.ts · 上下架 + 操作记录
// 来源：API_CONTRACT.md §3.12
// ============================================================

export interface ShelfTask {
  id: string
  productId: string
  productCode: string
  productName: string
  actionType: 'ON_SHELF' | 'OFF_SHELF' | 'ROLLBACK'
  unshelfReason: string
  channels: string
  effectiveDate: string
  needApproval: 'TRUE' | 'FALSE'
  approvalStatus: string
  executeStatus: 'PENDING' | 'EXECUTED' | 'FAILED'
  createdAt: string
}

export interface ShelfLog {
  id: string
  productId: string
  shelfId: string
  productName: string
  productCode: string
  actionType: 'ON_SHELF' | 'OFF_SHELF' | 'ROLLBACK'
  reason: string
  channels: string
  operatorId: string
  operatorName: string
  operatorRole: string
  status: string
  ipAddress: string
  executedAt: string
}

export interface ShelfPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  productId?: string
  actionType?: string
  executeStatus?: string
}

export interface ShelfLogPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  productId?: string
  actionType?: string
}

export interface ShelfCreateReq {
  productId: string
  actionType: 'ON_SHELF' | 'OFF_SHELF'
  unshelfReason?: string
  channels: string
  effectiveDate: string
  needApproval: 'TRUE' | 'FALSE'
}

// TODO 联调时验证字段完整性
