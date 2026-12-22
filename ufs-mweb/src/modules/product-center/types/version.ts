// ============================================================
// version.ts · 产品版本
// 来源：DATABASE_SPEC.md §7.3
// ============================================================

export interface ProductVersion {
  id: string
  productId: string
  versionNo: string
  versionDesc: string
  changeId: string
  snapshotData: string
  createdBy: string
  createdAt: string
  updatedBy: string
  updatedAt: string
  deletedFlag: '0' | '1'
  version: number
}

// TODO 联调时验证字段完整性
