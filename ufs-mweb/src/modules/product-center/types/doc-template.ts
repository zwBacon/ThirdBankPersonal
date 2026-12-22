// ============================================================
// doc-template.ts · 文档模板（说明书 + 九大附件模板）
// 来源：specs/04_API_CONTRACT.md §7
// ============================================================

export type DocTemplateStatus = 'DRAFT' | 'PUBLISHED' | 'DEPRECATED'

export interface DocTemplate {
  id: string
  templateCode: string
  templateName: string
  docType: string
  docTypeLabel: string
  templateVersion: string
  businessLine: string
  productType: string
  content: string
  variableMapping?: string
  status: DocTemplateStatus
  publishedAt?: string
  deprecatedAt?: string
  createdAt?: string
  updatedAt?: string
}

export interface DocTemplatePageQuery {
  pageNum?: string | number
  pageSize?: string | number
  docType?: string
  businessLine?: string
  status?: string
  keyword?: string
}

export interface DocTemplateSaveReq {
  templateCode: string
  templateName: string
  docType: string
  content: string
  businessLine: string
  productType?: string
  variableMapping?: string
}
