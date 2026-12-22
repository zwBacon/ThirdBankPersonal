// ============================================================
// modules/product-center/types/product.ts · 产品主表 + 请求/响应
// 来源：DATABASE_SPEC v1.0.2 §2（38 字段）+ API_CONTRACT v1.0.3 §5
// 变更（v2.0.0）：
//   ① 补 8 营销/流程字段（DATABASE_SPEC v1.0.2 新增）
//   ② BatchResult / StatusCountResult / ExportResult 统一从 @/types/api re-export
// ============================================================

import type { PageReq, BatchResult, StatusCountResult, ExportResult } from '@/types/api'

export type { BatchResult, StatusCountResult, ExportResult }

// ============ 三维状态（v2.0.0） ============
// 铁律：生命周期阶段 / 审批状态 / 渠道状态 独立存储、独立展示、独立筛选。
// 中文文案一律来自字典（LIFECYCLE_STAGE / APPROVAL_STATUS / CHANNEL_STATUS）。
export const LIFECYCLE_STAGE = {
  RESEARCH_PENDING: 'RESEARCH_PENDING',
  ISSUE_PREPARING: 'ISSUE_PREPARING',
  ON_SALE: 'ON_SALE',
  IN_FORCE: 'IN_FORCE',
  TERMINATED: 'TERMINATED',
} as const
export type LifecycleStage = (typeof LIFECYCLE_STAGE)[keyof typeof LIFECYCLE_STAGE]

export const APPROVAL_STATUS = {
  PENDING: 'PENDING',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
} as const
export type ApprovalStatus = (typeof APPROVAL_STATUS)[keyof typeof APPROVAL_STATUS]

export const CHANNEL_STATUS = {
  NOT_LISTED: 'NOT_LISTED',
  LISTED: 'LISTED',
  UNLISTED: 'UNLISTED',
} as const
export type ChannelStatus = (typeof CHANNEL_STATUS)[keyof typeof CHANNEL_STATUS]

export const PRODUCT_TYPE = {
  FIXED_DEPOSIT: 'FIXED_DEPOSIT',
  CURRENT_DEPOSIT: 'CURRENT_DEPOSIT',
  LARGE_CERTIFICATE: 'LARGE_CERTIFICATE',
  STRUCTURED_DEPOSIT: 'STRUCTURED_DEPOSIT',
  CALL_DEPOSIT: 'CALL_DEPOSIT',
  AGREEMENT_DEPOSIT: 'AGREEMENT_DEPOSIT',
} as const
export type ProductType = (typeof PRODUCT_TYPE)[keyof typeof PRODUCT_TYPE]

export const RISK_LEVEL = { R1: 'R1', R2: 'R2', R3: 'R3', R4: 'R4', R5: 'R5' } as const
export type RiskLevel = (typeof RISK_LEVEL)[keyof typeof RISK_LEVEL]

export const PRODUCT_CATEGORY = {
  DEPOSIT: 'DEPOSIT',
  LOAN: 'LOAN',
  WEALTH: 'WEALTH',
} as const
export type ProductCategory = (typeof PRODUCT_CATEGORY)[keyof typeof PRODUCT_CATEGORY]

// ============ 产品主表（38 字段，DATABASE_SPEC v1.0.2 §2） ============
export interface Product {
  id: string
  productCode: string
  productName: string
  productShortName: string
  productNameEn: string
  // ★ 三维状态（替代原 productStatus 单字段）
  lifecycleStage: LifecycleStage
  approvalStatus: ApprovalStatus
  channelStatus: ChannelStatus
  /** 兼容旧单字段状态（草稿箱 / 台账状态筛选） */
  productStatus?: string
  // 产品目录（统一分类树节点）
  productCatalogId?: string
  productCatalogName?: string
  // 台账展示：当前阻塞环节 / 最近操作时间（后端计算）
  blockingNode?: string
  lastOperatedAt?: string
  productCategory: ProductCategory
  productType: ProductType
  establishDate: string
  valueDate: string
  maturityDate: string
  termValue: string
  termUnit: string
  currencyCode: string
  minAmount: string
  incrementAmount: string
  maxAmount: string
  salesRegion: string
  riskLevel: RiskLevel
  isCapitalGuaranteed: 'TRUE' | 'FALSE'
  minRiskAssessLevel: string
  customerSegment: string
  // v1.0.2 新增 8 字段
  summary: string
  detailText: string
  heroImageUrl: string
  isHot: 'TRUE' | 'FALSE'
  isRecommended: 'TRUE' | 'FALSE'
  templateId: string
  templateName: string
  approvalFlowCode: string
  // 数据权限 + 审计
  ownerOrgCode: string
  ownerDeptCode: string
  createdBy: string
  createdAt: string
  updatedBy: string
  updatedAt: string
  deletedFlag: '0' | '1'
  version: number
}

// ============ 分页查询 ============
export interface ProductPageQuery extends PageReq {
  productCode?: string
  productName?: string
  /** 兼容旧单字段状态筛选（台账「草稿」等场景） */
  productStatus?: string
  // ★ 三维筛选
  lifecycleStage?: LifecycleStage | ''
  approvalStatus?: ApprovalStatus | ''
  channelStatus?: ChannelStatus | ''
  productCatalogId?: string
  productType?: ProductType | ''
  riskLevel?: RiskLevel | ''
  termUnit?: string
  minAmountMin?: string
  minAmountMax?: string
  salesRegion?: string
  customerSegment?: string
  currencyCode?: string
  crossOrg?: boolean
}

// ============ 新增/修改 ============
// 草稿保存允许只传部分模块，故基础字段均为可选；正式提交由后端全量校验兜底
export interface ProductCreateReq {
  productCode?: string
  productName?: string
  productShortName?: string
  productNameEn?: string
  productCategory?: ProductCategory
  productType?: ProductType
  productCatalogId?: string
  currencyCode?: string
  minAmount?: string
  incrementAmount?: string
  maxAmount?: string
  salesRegion?: string
  riskLevel?: RiskLevel
  isCapitalGuaranteed?: 'TRUE' | 'FALSE'
  minRiskAssessLevel?: string
  customerSegment?: string
  termValue?: string
  termUnit?: string
  establishDate?: string
  valueDate?: string
  maturityDate?: string
  summary?: string
  detailText?: string
  heroImageUrl?: string
  isHot?: 'TRUE' | 'FALSE'
  isRecommended?: 'TRUE' | 'FALSE'
  templateId?: string
  templateName?: string
  approvalFlowCode?: string
  [key: string]: unknown
}

export interface ProductUpdateReq extends Partial<ProductCreateReq> {
  version: number
}

// ============ 提交审批 ============
export interface ProductSubmitReq {
  flowId: string
}

// ============ 批量操作 ============
export interface BatchShelfReq {
  productIds: string[]
  actionType: 'ON_SHELF' | 'OFF_SHELF'
  unshelfReason?: string
  channels?: string
  effectiveDate?: string
  needApproval?: 'TRUE' | 'FALSE'
}

// ============ 允许动作（状态机） ============
export interface AllowedActionsResp {
  actions: string[]
}

export interface BatchAllowedActionsResp {
  id: string
  actions: string[]
}

// ============ 三维状态统计（v2.0.0） ============
export interface ProductStatusCount {
  lifecycleCount: Record<string, string>
  approvalCount: Record<string, string>
  channelCount: Record<string, string>
}

// ============ 预占编码 ============
export interface NextCodeResp {
  code: string
  reserved: boolean
  expireAt?: string
  aliveTimes?: number
}

// ============ 审批预检 ============
export interface CheckApprovalReq {
  fields: string[]
}
export interface CheckApprovalResp {
  required: boolean
  flowCode?: string
  reasons?: string[]
}

// ============ 完整详情（9 段） ============
import type { BizFeature } from './feature-biz'
import type { IssuerFeature } from './feature-issuer'
import type { ComplianceFeature } from './feature-compliance'
import type { DepositFeature } from './feature-deposit'
import type { ProductParams } from './param'
import type { ProductPricing } from './pricing'
import type { ProductIssue } from './issue'
import type { ShelfLog } from './shelf'
import type { LifecycleNode } from './lifecycle'
import type { ProductVersion } from './version'

export interface ProductFullDetail {
  basic: Product
  biz: BizFeature | null
  issuer: IssuerFeature | null
  compliance: ComplianceFeature | null
  deposit: DepositFeature | null
  params: ProductParams
  pricing: ProductPricing
  issueAndShelf: {
    issues: ProductIssue[]
    shelfLogs: ShelfLog[]
  }
  lifecycle: LifecycleNode[]
  versions: ProductVersion[]
}

// ============ 特性集读写 ============
export interface FeatureSets {
  biz: BizFeature | null
  issuer: IssuerFeature | null
  compliance: ComplianceFeature | null
  deposit: DepositFeature | null
}

export interface FeatureSetsUpdateReq {
  setCode: 'biz' | 'issuer' | 'compliance' | 'deposit'
  fields: Record<string, string | null>
  version: number
}
