// ============================================================
// template.ts · 产品模板
// 来源：API_CONTRACT.md §3.4
// ============================================================

import type { ProductType } from './product'

export interface ProductTemplate {
  id: string
  templateCode: string
  templateName: string
  productType: ProductType
  description: string
  tags: string
  templateConfig: string
  usageCount: string
  systemFlag: 'TRUE' | 'FALSE'
  createdBy: string
  createdAt: string
  updatedAt: string
}

export interface ProductTemplateSaveReq {
  templateCode: string
  templateName: string
  productType: ProductType
  description?: string
  tags?: string
  templateConfig?: string
  version?: number
}

// TODO 联调时验证字段完整性
