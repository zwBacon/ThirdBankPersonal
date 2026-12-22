// ============================================================
// api/doc-template.ts · 文档模板（说明书 + 九大附件模板）
// 来源：specs/04_API_CONTRACT.md §7
// ============================================================

import { createService } from '@/api/request'
import type { Result, PageResult } from '@/types/api'
import type { DictItem } from '@/modules/product-center/types/dict'
import type {
  DocTemplate,
  DocTemplatePageQuery,
  DocTemplateSaveReq,
} from '@/modules/product-center/types/doc-template'

const http = createService('/api/product-center')
const { get, post, put, deleteApi } = http

export const docTemplateApi = {
  page: (params: DocTemplatePageQuery) =>
    get<PageResult<DocTemplate>>('/doc-templates/page', params),
  detail: (id: string) => get<Result<DocTemplate>>(`/doc-templates/${id}`),
  types: () => get<Result<DictItem[]>>('/doc-templates/types'),
  create: (data: DocTemplateSaveReq) => post<Result<{ id: string }>>('/doc-templates', data),
  update: (id: string, data: Partial<DocTemplate>) =>
    put<Result<boolean>>(`/doc-templates/${id}`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/doc-templates/${id}`),
  publish: (id: string) => post<Result<boolean>>(`/doc-templates/${id}/publish`),
  deprecate: (id: string) => post<Result<boolean>>(`/doc-templates/${id}/deprecate`),
  applicable: (params: { productId?: string; productType?: string; businessLine?: string }) =>
    get<Result<DocTemplate[]>>('/doc-templates/applicable', params),
}
