// ============================================================
// api/disclosure.ts · 存续期信息披露台账
// 来源：specs/04_API_CONTRACT.md §15
// ============================================================

import { createService } from '@/api/request'
import type { Result, PageResult } from '@/types/api'
import type {
  Disclosure,
  DisclosurePageQuery,
  DisclosureSaveReq,
} from '@/modules/product-center/types/disclosure'

const http = createService('/api/product-center')
const { get, post, put, deleteApi } = http

export const disclosureApi = {
  page: (params: DisclosurePageQuery) => get<PageResult<Disclosure>>('/disclosures/page', params),
  listByProduct: (productId: string) =>
    get<Result<Disclosure[]>>(`/disclosures/product/${productId}`),
  detail: (id: string) => get<Result<Disclosure>>(`/disclosures/${id}`),
  create: (data: DisclosureSaveReq) => post<Result<{ id: string }>>('/disclosures', data),
  update: (id: string, data: Partial<Disclosure>) =>
    put<Result<boolean>>(`/disclosures/${id}`, data),
  complete: (id: string, data: { actualDiscloseDate: string; fileUrl: string; fileName: string }) =>
    post<Result<boolean>>(`/disclosures/${id}/complete`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/disclosures/${id}`),
}
