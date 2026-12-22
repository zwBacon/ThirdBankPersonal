// ============================================================
// sale-file.ts · 销售文件与附件（1 份说明书 + 9 大附件）
// 来源：specs/04_API_CONTRACT.md §8
// ============================================================

export type SaleFileSource = 'GENERATED' | 'UPLOADED'

export interface SaleFile {
  id: string
  productId: string
  productVersionId?: string
  fileType: string
  fileTypeLabel?: string
  source: SaleFileSource
  fileName: string
  fileUrl: string
  fileSize: string
  templateId?: string
  templateVersion?: string
  completenessFlag: 'TRUE' | 'FALSE'
  completenessCheckedAt?: string
  generatedAt: string
  generatedBy: string
}

export interface SaleFilePageQuery {
  pageNum?: string | number
  pageSize?: string | number
  productId?: string
  fileType?: string
  source?: string
  completenessFlag?: string
}

export interface SaleFileGenerateReq {
  productId: string
  docType?: string
  templateId?: string
}

export interface SaleFileUploadReq {
  productId: string
  fileType: string
  fileUrl: string
  fileName: string
  fileSize: string
}

export interface CompletenessResult {
  complete: boolean
  missingFiles: string[]
}

export interface UploadedFile {
  fileUrl: string
  fileName: string
  fileSize: string
}
