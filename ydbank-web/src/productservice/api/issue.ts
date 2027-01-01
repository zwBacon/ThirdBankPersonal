/**
 * 产品发行信息补充接口（《产品中心》11.5、R-025、R-028）。
 * 契约来源：product-service IssueInfoController，前缀 /product/issue。
 */
import type { ProductFieldGroupVO, ProductFieldValue, ProductSubmitResult } from './ledger'
import type { GenBatchVO } from './productfile'
import { productApi } from './client'

/** 发行信息未完成项 */
export interface IssueIncompleteItemVO {
  groupName: string | null
  fieldCode: string
  fieldName: string
  /** REQUIRED-必填未填 / INVALID-格式非法 / RULE-不满足校验规则 */
  reason: string
  message: string | null
}

/** 完整性判定结果 */
export interface IssueCompletenessVO {
  complete: boolean
  totalCount: number
  completedCount: number
  items: IssueIncompleteItemVO[] | null
}

/** 产品附件：附件类型与当前可用文件 */
export interface IssueAttachmentVO {
  attachTypeId: string
  attachCode: string
  attachName: string
  /** 1-必需 / 0-可选 */
  requiredFlag: number
  /** 1-可生成 / 0-仅可上传 */
  generableFlag: number
  fileId: string | null
  /** GENERATED-生成 / UPLOADED-上传 */
  sourceType: string | null
  updateTime: string | null
}

/** 发行信息补充页面数据 */
export interface IssueInfoVO {
  productId: string
  prodCode: string
  prodName: string
  /** 产品类型名称（申报阶段已锁定） */
  prodTypeName: string | null
  prodStatus: string
  fieldVersion: number
  /** 1-完整 / 0-未完整 */
  issueCompleteFlag: number
  baseInfoLocked: boolean
  /** 发行信息当前是否可编辑 */
  fillable: boolean
  /** 附件是否已解锁：发行信息完整后方可生成或上传（R-026） */
  attachmentEnabled: boolean
  /** 未齐备的必需附件名称 */
  missingRequiredAttachments: string[]
  /** 是否可提交发行审批：信息完整且必需附件齐备 */
  submitEnabled: boolean
  groups: ProductFieldGroupVO[]
  completeness: IssueCompletenessVO
  attachments: IssueAttachmentVO[]
}

/** 发行信息保存请求 */
export interface IssueSave {
  fields: ProductFieldValue[]
  version?: number
}

/** 附件上传登记请求 */
export interface IssueAttachmentUpload {
  attachCode: string
  fileName: string
  storageBucket: string
  storagePath: string
  /** 文件大小：后端 Long，按字符串提交 */
  sizeBytes: string
  mimeType?: string
}

export const issueApi = {
  /** 发行信息补充页面数据 */
  detail: (productId: string) => productApi.get<IssueInfoVO>(`/issue/${productId}`),
  /** 分组保存发行信息 */
  save: (productId: string, payload: IssueSave) =>
    productApi.put<IssueCompletenessVO>(`/issue/${productId}`, payload),
  /** 完整性校验 */
  completeness: (productId: string) =>
    productApi.get<IssueCompletenessVO>(`/issue/${productId}/completeness`),
  /** 生成单个附件 */
  generate: (productId: string, attachCode: string) =>
    productApi.post<GenBatchVO>(`/issue/${productId}/attachments/generate`, { attachCode }),
  /** 一键生成全部附件 */
  generateAll: (productId: string) => productApi.post<GenBatchVO>(`/issue/${productId}/attachments/generate-all`),
  /** 上传附件登记 */
  upload: (productId: string, payload: IssueAttachmentUpload) =>
    productApi.post<string>(`/issue/${productId}/attachments/upload`, payload),
  /** 生成批次进度查询 */
  batch: (productId: string, batchId: string) =>
    productApi.get<GenBatchVO>(`/issue/${productId}/batches/${batchId}`),
  /** 续生成 */
  retryBatch: (productId: string, batchId: string) =>
    productApi.post<GenBatchVO>(`/issue/${productId}/batches/${batchId}/retry`),
  /** 提交发行审批 */
  submit: (productId: string) => productApi.post<ProductSubmitResult>(`/issue/${productId}/submit`),
}

export type IssueApi = typeof issueApi
