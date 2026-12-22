// ============================================================
// feature-issuer.ts · 机构特性集
// 来源：DATABASE_SPEC.md §4
// ============================================================

export interface IssuerFeature {
  id: string
  productId: string
  issuerCreditCode: string
  issuerFinCode: string
  issuerNameCn: string
  issuerNameEn: string
  issuerLeiCode: string
  issuerContactPhone: string
  issuerWebUrl: string
  issuerContactEmail: string
  createdBy: string
  createdAt: string
  updatedBy: string
  updatedAt: string
  deletedFlag: '0' | '1'
  version: number
}

// TODO 联调时验证字段完整性
