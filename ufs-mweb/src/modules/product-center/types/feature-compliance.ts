// ============================================================
// modules/product-center/types/feature-compliance.ts · 合规特性集
// 来源：DATABASE_SPEC v1.0.2 §5（41 字段）
// 变更（v2.0.0）：补 8 合规扩展字段
// ============================================================

export interface ComplianceFeature {
  id: string
  productId: string
  // 分类
  isCashManagement: 'TRUE' | 'FALSE'
  isNavBased: 'TRUE' | 'FALSE'
  // 风险
  riskAssessDate: string
  principalLossDesc: string
  qualifiedInvestorScope: string
  isPrivateBankOnly: 'TRUE' | 'FALSE'
  // 会计
  accountingCategoryCode: string
  glSlMappingRule: string
  isOnBalanceSheet: 'TRUE' | 'FALSE'
  currencyAccountingMode: string
  // 监管
  disclosureFrequency: string
  amlRiskLevel: string
  isDepositInsurance: 'TRUE' | 'FALSE'
  isWealthRegistration: 'TRUE' | 'FALSE'
  productActiveFlag: 'TRUE' | 'FALSE'
  // 投资
  investmentDirection: string
  investmentScope: string
  investmentRatioLimit: string
  assetLiquidity: string
  leverageInfo: string
  structureComplexity: string
  // 发行人/业绩/模型
  issuerCreditStatus: string
  peerPerformance: string
  historicalVolatility: string
  riskRatingModelVersion: string
  // v1.0.2 新增 8 合规字段
  complianceOfficerId: string
  complianceOfficerName: string
  riskLevelBiz: string
  requireDoubleReview: 'TRUE' | 'FALSE'
  regulatoryReportType: string
  needSuitabilityAssessment: 'TRUE' | 'FALSE'
  riskStatement: string
  specialNote: string
  // 审计
  createdBy: string
  createdAt: string
  updatedBy: string
  updatedAt: string
  deletedFlag: '0' | '1'
  version: number
}
