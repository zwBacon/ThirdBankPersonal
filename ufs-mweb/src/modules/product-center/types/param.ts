// ============================================================
// param.ts · 产品参数（键值对扩展）
// 来源：API_CONTRACT.md §3.6
// ============================================================

export interface ProductParam {
  id: string
  productId: string
  paramScope: 'INHERITED' | 'CUSTOM'
  paramGroup: string
  paramKey: string
  paramLabel: string
  paramValue: string
  paramType: string
  sortOrder: string
  requiredFlag: 'TRUE' | 'FALSE'
}

export interface ProductParams {
  productId: string
  inherited: ProductParam[]
  custom: ProductParam[]
}

// ============ 参数版本快照（v2.0.0） ============
export type ParamSnapshotType = 'CURRENT' | 'APPROVAL_LOCKED' | 'CHANGE' | 'ROLLBACK'

export interface ParamVersion {
  id: string
  productId?: string
  versionNo: string
  versionLabel: string
  snapshotType: ParamSnapshotType
  publishedFlag: 'TRUE' | 'FALSE'
  publishedAt?: string
  referenceInstanceId?: string
  createdAt?: string
  createdBy?: string
}


// TODO 联调时验证字段完整性
