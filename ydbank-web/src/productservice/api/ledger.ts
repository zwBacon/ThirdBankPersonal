/**
 * 产品台账与申报接口（《产品中心》11.3、11.4）。
 * 契约来源：product-service ProductLedgerController，前缀 /product/ledger。
 */
import type { PageResult } from '@/common/api/types'
import { productApi } from './client'

/** 申报表单字段回显：由字段定义与已保存要素组合而来 */
export interface ProductFieldVO {
  fieldCode: string
  fieldName: string
  /** STRING/NUMBER/AMOUNT/RATE/DATE/BOOLEAN/DICT */
  dataType: string
  /** DECLARE-申报 / ISSUE-发行 */
  stage: string
  groupName: string | null
  /** 1-必填 / 0-非必填 */
  requiredFlag: number
  dictTypeCode: string | null
  validateRule: string | null
  sortNo: number
  fieldValue: string | null
}

/** 申报表单分组 */
export interface ProductFieldGroupVO {
  groupName: string
  fields: ProductFieldVO[]
}

/** 产品销售渠道与发布状态 */
export interface ProductChannelVO {
  channelCode: string
  channelName: string | null
  /** UNPUBLISHED-未发布 / PUBLISHED-已发布 / OFFLINE-已下线 */
  publishStatus: string
  publishTime: string | null
}

/** 产品台账视图 */
export interface ProductVO {
  id: number
  prodCode: string
  prodName: string
  prodTypeId: number
  prodTypeCode: string
  prodTypeName: string
  catalogId: number | null
  catalogName: string | null
  currency: string
  /** 产品状态，见 constant/product.ts PRODUCT_STATUS_OPTIONS */
  prodStatus: string
  fieldVersion: number
  minAmount: string | null
  execRate: string | null
  termValue: number | null
  termUnit: string | null
  saleStartDate: string | null
  saleEndDate: string | null
  declareSubmitTime: string | null
  /** 1-完整 / 0-未完整 */
  issueCompleteFlag: number
  shelfStatus: string | null
  ownerUserId: number | null
  createBy: number | null
  createTime: string
  updateTime: string
  approvalInstanceId: number | null
  approvalInstanceNo: string | null
  approvalStatus: string | null
  /** 可执行动作：EDIT/ISSUE_FILL/FILE_MANAGE/SUBMIT_APPROVAL/SHELF/UNSHELF/CHANGE */
  actions: string[]
}

/** 产品详情：基本信息 + 申报分组字段 + 渠道 */
export interface ProductDetailVO {
  product: ProductVO
  groups: ProductFieldGroupVO[]
  channels: ProductChannelVO[]
}

/** 产品要素字段值 */
export interface ProductFieldValue {
  fieldCode: string
  fieldValue?: string | null
}

/** 产品台账查询条件 */
export interface ProductQuery {
  prodName?: string
  prodCode?: string
  prodTypeId?: number
  prodStatus?: string
  catalogId?: number
  createBy?: number
  createDateFrom?: string
  createDateTo?: string
  pageNum?: number
  pageSize?: number
}

/** 产品申报保存请求 */
export interface ProductSave {
  prodTypeId?: number | null
  prodCode: string
  prodName: string
  catalogId?: number | null
  currency?: string
  remark?: string
  version?: number
  fields?: ProductFieldValue[]
}

/** 提交审批结果 */
export interface ProductSubmitResult {
  productId: number
  prodStatus: string
  instanceId: number | null
  instanceNo: string | null
  approvalStatus: string | null
  approvalFileId: number | null
}

export const ledgerApi = {
  /** 台账分页查询 */
  page: (query: ProductQuery) => productApi.get<PageResult<ProductVO>>('/ledger', query),
  /** 产品详情 */
  detail: (productId: number) => productApi.get<ProductDetailVO>(`/ledger/${productId}`),
  /** 新增产品草稿，返回产品 ID */
  createDraft: (payload: ProductSave) => productApi.post<number>('/ledger/draft', payload),
  /** 保存草稿：仅草稿状态可修改 */
  updateDraft: (productId: number, payload: ProductSave) =>
    productApi.put<void>(`/ledger/${productId}/draft`, payload),
  /** 删除草稿：产品代码不释放 */
  deleteDraft: (productId: number) => productApi.delete<void>(`/ledger/${productId}`),
  /** 提交申报审批 */
  submit: (productId: number) => productApi.post<ProductSubmitResult>(`/ledger/${productId}/submit`),
  /** 台账手动提交：待审批且模板可用时重新发起 */
  manualSubmit: (productId: number) =>
    productApi.post<ProductSubmitResult>(`/ledger/${productId}/manual-submit`),
}

export type LedgerApi = typeof ledgerApi
