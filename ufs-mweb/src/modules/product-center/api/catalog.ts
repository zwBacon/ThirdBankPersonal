// ============================================================
// api/catalog.ts · 产品目录（全行统一分类树）
// 来源：specs/04_API_CONTRACT.md §4
// ============================================================

import { createService } from '@/api/request'
import type { Result, PageResult } from '@/types/api'
import type {
  Catalog,
  CatalogNode,
  CatalogPageQuery,
  CatalogSaveReq,
} from '@/modules/product-center/types/catalog'

const http = createService('/api/product-center')
const { get, post, put, deleteApi } = http

export const catalogApi = {
  // ✅ tree 新增可选参数；不传等价于旧行为，向后兼容
  tree: (q?: { productType?: string }) => get<Result<CatalogNode[]>>('/product-catalogs/tree', q),
  page: (params: CatalogPageQuery) => get<PageResult<Catalog>>('/product-catalogs/page', params),
  detail: (id: string) => get<Result<Catalog>>(`/product-catalogs/${id}`),
  create: (data: CatalogSaveReq) => post<Result<{ id: string }>>('/product-catalogs', data),
  update: (id: string, data: Partial<Catalog>) =>
    put<Result<boolean>>(`/product-catalogs/${id}`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/product-catalogs/${id}`),
}
