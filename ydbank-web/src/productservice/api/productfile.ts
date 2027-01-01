/**
 * 产品文件管理接口（《产品中心》11.7、R-028、R-031、R-032）。
 * 契约来源：product-service ProductFileController，前缀 /product/file。
 */
import type { PageResult } from '@/common/api/types'
import { productApi } from './client'

/** 文件生成批次明细 */
export interface GenDetailVO {
  id: string
  attachCode: string | null
  /** PENDING/RUNNING/SUCCESS/FAILED/SKIPPED */
  status: string
  fileId: string | null
  failReason: string | null
  retryCount: number | null
  startTime: string | null
  endTime: string | null
}

/** 文件生成批次：页面按批次号轮询进度 */
export interface GenBatchVO {
  id: string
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
  id: string
  productId: string
  fileCode: string
  fileName: string
  /** APPROVAL-审批单 / ATTACHMENT-产品附件 */
  fileType: string
  attachCode: string | null
  /** GENERATED-生成 / UPLOADED-上传 */
  sourceType: string
  fileId: string | null
  versionNo: number
  /** 1-已引用 / 0-未引用 */
  refFlag: number
  /** ENABLED-当前版本 / HISTORY-历史版本 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
}

/** 产品文件清单行：状态与可执行操作由后端按 R-026、R-032 判定 */
export interface ProductFileCatalogItem {
  /** 行标识：文件业务编码 */
  rowKey: string
  /** APPROVAL-审批单 / ATTACHMENT-产品附件 */
  fileType: string
  fileCode: string
  /** 文件名：未生成时为系统生成时使用的名称 */
  fileName: string
  attachCode: string | null
  attachName: string | null
  /** 1-必需 / 0-可选 */
  requiredFlag: number
  /** 1-可生成 / 0-仅可上传 */
  generableFlag: number
  /** NOT_GENERATED-未生成 / GENERATED-已生成 / UPLOADED-已上传 */
  status: string
  /** GENERATED-生成 / UPLOADED-上传 */
  sourceType: string | null
  fileRecordId: string | null
  fileId: string | null
  versionNo: number
  versionCount: number
  /** 1-已引用 / 0-未引用 */
  refFlag: number
  updateTime: string | null
  canGenerate: boolean
  canUpload: boolean
  canPreview: boolean
  canDownload: boolean
  canRegenerate: boolean
  canDelete: boolean
  /** 生成 / 上传 / 重新生成受限原因 */
  blockedReason: string | null
}

/** 产品文件清单：按产品列示全部应有文件，含尚未生成的行 */
export interface ProductFileCatalog {
  productId: string
  prodCode: string
  prodName: string
  prodStatus: string
  /** 1-完整 / 0-未完整：附件生成与上传的前置条件（R-026） */
  issueCompleteFlag: number
  items: ProductFileCatalogItem[]
}

/** 产品文件查询条件 */
export interface ProductFileQuery {
  productId: string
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
  /** 文件大小：后端 Long，按字符串提交 */
  sizeBytes: string
  mimeType?: string
}

export const productFileApi = {
  /** 产品文件清单：含未生成行与行内可执行操作 */
  catalog: (productId: string) => productApi.get<ProductFileCatalog>(`/file/${productId}/catalog`),
  /** 产品文件分页查询 */
  page: (query: ProductFileQuery) => productApi.get<PageResult<ProductFileVO>>('/file', query),
  /** 单附件生成 */
  generate: (productId: string, attachCode: string) =>
    productApi.post<GenBatchVO>(`/file/${productId}/attachments/generate`, { attachCode }),
  /** 一键生成全部附件：异步批次 */
  generateAll: (productId: string) => productApi.post<GenBatchVO>(`/file/${productId}/attachments/generate-all`),
  /** 上传附件登记 */
  upload: (productId: string, payload: AttachmentUpload) =>
    productApi.post<string>(`/file/${productId}/upload`, payload),
  /** 生成批次查询 */
  batch: (productId: string, batchId: string) =>
    productApi.get<GenBatchVO>(`/file/${productId}/batches/${batchId}`),
  /** 批次续生成 */
  retryBatch: (productId: string, batchId: string) =>
    productApi.post<GenBatchVO>(`/file/${productId}/batches/${batchId}/retry`),
  /** 删除文件：被审批引用时不可删除 */
  remove: (productId: string, fileRecordId: string) =>
    productApi.delete<void>(`/file/${productId}/${fileRecordId}`),
  /** 重新生成附件：同名文件生成新版本 */
  regenerate: (productId: string, fileRecordId: string) =>
    productApi.post<string>(`/file/${productId}/${fileRecordId}/regenerate`),
  /** 预览文件：返回预签名地址 */
  preview: (productId: string, fileRecordId: string) =>
    productApi.get<string>(`/file/${productId}/${fileRecordId}/preview`),
  /** 下载文件：返回预签名地址 */
  download: (productId: string, fileRecordId: string) =>
    productApi.get<string>(`/file/${productId}/${fileRecordId}/download`),
}

export type ProductFileApi = typeof productFileApi
