// ============================================================
// feature-biz.ts · 业务特性集
// 来源：DATABASE_SPEC.md §3
// ============================================================

export interface BizFeature {
  id: string
  productId: string
  // 标识/层级
  productShortNameEn: string
  productAlias: string
  productLevel: string
  productSerialNo: string
  devDepartment: string
  // 期限/募集
  minHoldingPeriod: string
  raiseStartDate: string
  raiseEndDate: string
  statusEffectiveDate: string
  earlyTerminationParty: string
  // 币种/限额
  supportedCurrencies: string
  maxPerCustomer: string
  // 渠道/区域/签约
  saleChannels: string
  serviceChannels: string
  serviceRegion: string
  saleTimeRule: string
  onlineSignSupported: 'TRUE' | 'FALSE'
  isAgencySale: 'TRUE' | 'FALSE'
  // 定价
  pricingMode: string
  baseRateType: string
  managementFeeRate: string
  custodyFeeRate: string
  salesServiceFeeRate: string
  subscriptionFeeRate: string
  redemptionFeeRate: string
  excessPerformanceFee: string
  feeCalcBase: string
  feeChargeTiming: string
  hasEarlyTerminationFee: 'TRUE' | 'FALSE'
  otherOneTimeFee: string
  // 流动性（postApproval 只读）
  openFrequency: string
  subscriptionConfirmTtl: string
  redemptionArrivalTtl: string
  largeRedemptionRule: string
  supportSip: 'TRUE' | 'FALSE'
  // 运营
  trailReferralRule: string
  statementGenerationFlag: 'TRUE' | 'FALSE'
  notificationTemplateId: string
  contractTemplateId: string
  prospectusVersion: string
  maturityLimit: string
  subscriptionRedemptionArrangement: string
  raiseMode: string
  salesRegionExtended: string
  // 审计
  createdBy: string
  createdAt: string
  updatedBy: string
  updatedAt: string
  deletedFlag: '0' | '1'
  version: number
}

// TODO 联调时验证字段完整性
