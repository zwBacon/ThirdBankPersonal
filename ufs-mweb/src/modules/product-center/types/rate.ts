// ============================================================
// rate.ts · 利率定价
// 来源：API_CONTRACT.md §3.7
// ============================================================

export interface RateConfig {
  id: string
  productId: string
  rateType: 'FIXED' | 'FLOAT' | 'TIER'
  baseRate: string
  floatBase: string
  floatValue: string
  interestCalcMode: string
  interestBaseDays: string
  assetYieldRate: string
  approvalStatus: string
  effectiveDate: string
}

export interface RateTier {
  id: string
  productId: string
  rateConfigId: string
  termKey: string
  amountKey: string
  termLabel: string
  amountMin: string
  amountMax: string
  rate: string
  sortOrder: string
}

export interface RateStrategy {
  id: string
  productId: string
  rateConfigId: string
  strategyCode: string
  strategyName: string
  strategyDesc: string
  adjustType: 'ADD' | 'SUB'
  adjustValue: string
  enabledFlag: 'TRUE' | 'FALSE'
}

export interface ProductRateDetail {
  productId: string
  rateConfig: RateConfig | null
  tiers: RateTier[]
  strategies: RateStrategy[]
}

export interface RateSaveReq {
  productId: string
  rateType: string
  baseRate: string
  floatBase?: string
  floatValue?: string
  interestCalcMode: string
  interestBaseDays: string
  assetYieldRate?: string
  tiers?: unknown[]
  strategies?: unknown[]
}

export interface RateSimulateReq {
  amount: string
  termKey: string
  amountKey: string
  customerType: string
  channelCode: string
}

export interface RateChangeLog {
  id: string
  productId: string
  changeType: string
  changeField: string
  changeDesc: string
  oldValue: string
  newValue: string
  approvalStatus: string
  createdBy: string
  createdAt: string
}

// TODO 联调时验证字段完整性
