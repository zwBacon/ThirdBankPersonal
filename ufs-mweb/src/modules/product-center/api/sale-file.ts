// ============================================================
// api/sale-file.ts · 销售文件与附件（1+9 完整性）
// 来源：specs/04_API_CONTRACT.md §8
// ============================================================

import { createService } from '@/api/request'
import type { Result, PageResult } from '@/types/api'
import type {
  SaleFile,
  SaleFilePageQuery,
  SaleFileGenerateReq,
  SaleFileUploadReq,
  CompletenessResult,
  UploadedFile,
} from '@/modules/product-center/types/sale-file'

const http = createService('/api/product-center')
const { get, post, deleteApi } = http

export const saleFileApi = {
  page: (params: SaleFilePageQuery) => get<PageResult<SaleFile>>('/sale-files/page', params),
  listByProduct: (productId: string) =>
    get<Result<SaleFile[]>>(`/sale-files/product/${productId}`),
  generate: (data: SaleFileGenerateReq) =>
    post<Result<{ fileId: string; fileName: string; fileUrl: string }>>('/sale-files/generate', data),
  upload: (data: SaleFileUploadReq) => post<Result<{ id: string }>>('/sale-files/upload', data),
  regenerate: (id: string, data: { templateId?: string }) =>
    post<Result<{ fileUrl: string }>>(`/sale-files/${id}/regenerate`, data),
  remove: (id: string) => deleteApi<Result<boolean>>(`/sale-files/${id}`),
  checkCompleteness: (productId: string) =>
    post<Result<CompletenessResult>>(`/sale-files/product/${productId}/check-completeness`),
}

/** 文件上传（multipart/form-data），返回后端存储地址 */
export const fileApi = {
  upload: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return http.post<Result<UploadedFile>>('/files/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
}
