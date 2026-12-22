// ============================================================
// fee.ts · 费用配置
// 来源：API_CONTRACT.md §3.8
// ============================================================

export interface FeeItem {
  id: string
  productId: string
  feeCategory: string
  feeCode: string
  feeName: string
  feeDesc: string
  feeMode: 'FIXED' | 'PERCENT'
  feeValue: string
  enabledFlag: 'TRUE' | 'FALSE'
  effectiveDate: string
}

export interface FeeWaiver {
  id: string
  productId: string
  waiverCode: string
  waiverName: string
  waiverDesc: string
  applyScope: string
  discountRatio: string
  enabledFlag: 'TRUE' | 'FALSE'
}

export interface FeeCap {
  id: string
  productId: string
  singleMax: string
  singleMaxEnabled: 'TRUE' | 'FALSE'
  yearMax: string
  yearMaxEnabled: 'TRUE' | 'FALSE'
  customerMax: string
  customerMaxEnabled: 'TRUE' | 'FALSE'
}

export interface ProductFeeConfig {
  productId: string
  items: FeeItem[]
  waivers: FeeWaiver[]
  cap: FeeCap | null
}

export interface FeeSaveReq {
  productId: string
  items: unknown[]
  waivers: unknown[]
  cap: Record<string, string> | null
}

export interface FeeSimulateReq {
  scene: string
  amount: string
  isVip: 'TRUE' | 'FALSE'
  isNewCustomer: 'TRUE' | 'FALSE'
}

// TODO 联调时验证字段完整性
