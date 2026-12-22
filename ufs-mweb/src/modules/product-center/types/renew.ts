// ============================================================
// renew.ts · 自动转存 + 续作记录
// 来源：API_CONTRACT.md §3.15
// ============================================================

export interface RenewConfig {
  id: string
  productId: string
  autoRenewFlag: 'TRUE' | 'FALSE'
  renewTermValue: string
  renewTermUnit: string
  renewRateType: 'SAME' | 'CURRENT' | 'CUSTOM'
  renewCustomRate: string
  notifyBeforeDays: string
  enabledFlag: 'TRUE' | 'FALSE'
}

export interface RenewRecord {
  id: string
  renewCode: string
  productId: string
  productName: string
  customerId: string
  customerName: string
  customerType: 'INDIVIDUAL' | 'CORPORATE'
  originalAmount: string
  renewAmount: string
  renewRate: string
  renewType: 'MANUAL' | 'AUTO'
  renewDate: string
  renewStatus: 'SUCCESS' | 'FAILED' | 'CANCELLED'
  failReason: string
}

export interface RenewConfigSaveReq {
  productId: string
  autoRenewFlag: 'TRUE' | 'FALSE'
  renewTermValue: string
  renewTermUnit: string
  renewRateType: 'SAME' | 'CURRENT' | 'CUSTOM'
  renewCustomRate?: string
  notifyBeforeDays: string
  enabledFlag: 'TRUE' | 'FALSE'
  version?: number
}

export interface RenewRecordPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  productId?: string
  renewStatus?: string
  renewType?: string
  renewDate?: string
}

export interface RenewExecuteReq {
  holdingId: string
  renewAmount: string
  renewRate: string
  renewType: 'MANUAL' | 'AUTO'
  renewDate: string
}

// TODO 联调时验证字段完整性
