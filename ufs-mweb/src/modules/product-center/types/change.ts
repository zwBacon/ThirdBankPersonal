// ============================================================
// change.ts · 产品变更
// 来源：API_CONTRACT.md §3.18
// ============================================================

import type { ProductVersion } from './version'

export interface ProductChange {
  id: string
  changeCode: string
  productId: string
  productName: string
  productCode: string
  changeType: 'RATE_CHANGE' | 'PARAM_CHANGE' | 'STATUS_CHANGE' | 'FEE_CHANGE'
  changeLevel: 'NORMAL' | 'IMPORTANT' | 'URGENT'
  changeField: string
  oldValue: string
  newValue: string
  reason: string
  status: 'PENDING' | 'APPROVED' | 'REJECTED'
  applyStatus: 'NOT_APPLIED' | 'APPLIED'
  createdAt: string
}

export interface ChangeDetail {
  change: ProductChange
  items: Array<{
    id: string
    changeId: string
    fieldName: string
    fieldLabel: string
    oldValue: string
    newValue: string
    sortOrder: string
  }>
  impact: {
    id: string
    changeId: string
    affectedCustomers: string
    affectedAmount: string
    impactDesc: string
    estimatedCompleteDate: string
  } | null
}

export interface ChangePageQuery {
  pageNum?: string | number
  pageSize?: string | number
  status?: string
  changeType?: string
}

export interface ProductChangeSaveReq {
  productId: string
  changeType: 'RATE_CHANGE' | 'PARAM_CHANGE' | 'STATUS_CHANGE' | 'FEE_CHANGE'
  changeLevel: 'NORMAL' | 'IMPORTANT' | 'URGENT'
  changeField: string
  oldValue: string
  newValue: string
  reason: string
  version?: number
}

export interface VersionCompare {
  baseVersion: ProductVersion | null
  targetVersion: ProductVersion
  diffs: Array<{ field: string; fieldLabel: string; oldValue: string; newValue: string }>
}

// TODO 联调时验证字段完整性
