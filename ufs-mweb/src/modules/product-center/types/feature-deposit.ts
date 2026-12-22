// ============================================================
// modules/product-center/types/feature-deposit.ts · 存款特性集
// 来源：DATABASE_SPEC v1.0.2 §6（55 字段）
// 变更（v2.0.0）：删除 extJson（DDL 无此列，DATABASE_SPEC v1.0.2 修正 Step 3 矛盾 #5）
// ============================================================

export interface DepositFeature {
  id: string
  productId: string
  // 通用流动性（合并通用 59-62, 68, 103）
  isStructured: 'TRUE' | 'FALSE'
  isEarlyWithdraw: 'TRUE' | 'FALSE'
  earlyWithdrawPenalty: string
  isTransferable: 'TRUE' | 'FALSE'
  isPledgeable: 'TRUE' | 'FALSE'
  isAutoRenew: 'TRUE' | 'FALSE'
  derivativeTradePurpose: string
  // 存款特有
  depositType: string
  depositTermVariety: string
  rateType: string
  execRate: string
  rateFloatRatio: string
  interestCalcMode: string
  interestCalcFreq: string
  interestPayMode: string
  interestPayCycle: string
  earlyWithdrawRule: string
  earlyWithdrawPenaltyRatio: string
  isPartialWithdraw: 'TRUE' | 'FALSE'
  minRemainingAmount: string
  renewTerm: string
  renewRateType: string
  noticePeriodDays: string
  canIssueCertificate: 'TRUE' | 'FALSE'
  cashWithdrawScope: string
  isRegistered: 'TRUE' | 'FALSE'
  certificateType: string
  isReportable: 'TRUE' | 'FALSE'
  dormantAccountRule: string
  isLargeCertificate: 'TRUE' | 'FALSE'
  largeCertTransferRule: string
  structuredGuaranteeType: string
  fxAccountType: string
  // 结构性存款
  underlyingType: string
  underlyingCode: string
  derivativeType: string
  optionStructure: string
  strikePrice: string
  profitStructureDesc: string
  guaranteedReturnRate: string
  maxReturnRate: string
  observationPeriod: string
  hasNonExecutableCondition: 'TRUE' | 'FALSE'
  derivativeNotional: string
  derivativeCounterparty: string
  hasKnockInOut: 'TRUE' | 'FALSE'
  knockInOutConfig: string
  // 审计
  createdBy: string
  createdAt: string
  updatedBy: string
  updatedAt: string
  deletedFlag: '0' | '1'
  version: number
}
