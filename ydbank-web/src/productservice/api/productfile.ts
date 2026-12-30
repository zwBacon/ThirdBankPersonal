/**
 * 产品文件管理接口（《产品中心》11.7、R-028、R-031、R-032）。
 * 契约来源：product-service ProductFileController，前缀 /product/file。
 */
import type { PageResult } from '@/common/api/types'
import { productApi } from './client'

/** 文件生成批次明细 */
export interface GenDetailVO {
  id: number
  attachCode: string | null
  /** PENDING/RUNNING/SUCCESS/FAILED/SKIPPED */
  status: string
  fileId: number | null
  failReason: string | null
  retryCount: number | null
  startTime: string | null
  endTime: string | null
}

/** 文件生成批次：页面按批次号轮询进度 */
export interface GenBatchVO {
  id: number
  batchNo: string
  /** PENDING/RUNNING/SUCCESS/PARTIAL/FAILED */
  status: string
  totalCount: number
  successCount: number
  failCount: number
  startTime: string | null
  endTime: string | null
  details: GenDetailVO[] | null
}

/** 产品文件视图 */
export interface ProductFileVO {
  id: number
  productId: number
  fileCode: string
  fileName: string
  /** APPROVAL-审批单 / ATTACHMENT-产品附件 */
  fileType: string
  attachCode: string | null
  /** GENERATED-生成 / UPLOADED-上传 */
  sourceType: string
  fileId: number | null
  versionNo: number
  /** 1-已引用 / 0-未引用 */
  refFlag: number
  /** ENABLED-当前版本 / HISTORY-历史版本 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
}

/** 产品文件查询条件 */
export interface ProductFileQuery {
  productId: number
  fileType?: string
  fileCode?: string
  status?: string
  pageNum?: number
  pageSize?: number
}

/** 附件上传登记请求 */
export interface AttachmentUpload {
  attachCode: string
  fileName: string
  storageBucket: string
  storagePath: string
  sizeBytes: number
  mimeType?: string
}

export const productFileApi = {
  /** 产品文件分页查询 */
  page: (query: ProductFileQuery) => productApi.get<PageResult<ProductFileVO>>('/file', query),
  /** 单附件生成 */
  generate: (productId: number, attachCode: string) =>
    productApi.post<GenBatchVO>(`/file/${productId}/attachments/generate`, { attachCode }),
  /** 一键生成全部附件：异步批次 */
  generateAll: (productId: number) => productApi.post<GenBatchVO>(`/file/${productId}/attachments/generate-all`),
  /** 上传附件登记 */
  upload: (productId: number, payload: AttachmentUpload) =>
    productApi.post<number>(`/file/${productId}/upload`, payload),
  /** 生成批次查询 */
  batch: (productId: number, batchId: number) =>
    productApi.get<GenBatchVO>(`/file/${productId}/batches/${batchId}`),
  /** 批次续生成 */
  retryBatch: (productId: number, batchId: number) =>
    productApi.post<GenBatchVO>(`/file/${productId}/batches/${batchId}/retry`),
  /** 删除文件：被审批引用时不可删除 */
  remove: (productId: number, fileRecordId: number) =>
    productApi.delete<void>(`/file/${productId}/${fileRecordId}`),
  /** 重新生成附件：同名文件生成新版本 */
  regenerate: (productId: number, fileRecordId: number) =>
    productApi.post<number>(`/file/${productId}/${fileRecordId}/regenerate`),
  /** 预览文件：返回预签名地址 */
  preview: (productId: number, fileRecordId: number) =>
    productApi.get<string>(`/file/${productId}/${fileRecordId}/preview`),
  /** 下载文件：返回预签名地址 */
  download: (productId: number, fileRecordId: number) =>
    productApi.get<string>(`/file/${productId}/${fileRecordId}/download`),
}

export type ProductFileApi = typeof productFileApi
