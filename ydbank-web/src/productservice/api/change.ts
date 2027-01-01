/**
 * 产品变更接口（《产品中心》11.10）。
 * 契约来源：product-service ProductChangeController，前缀 /product/change。
 */
import type { PageResult } from '@/common/api/types'
import { productApi } from './client'

/** 变更前后值比对项 */
export interface ChangeCompareItemVO {
  fieldCode: string
  fieldName: string
  beforeValue: string | null
  afterValue: string | null
  changed: boolean
  critical: boolean
}

/** 变更版本视图 */
export interface ChangeVersionVO {
  id: string
  productId: string
  prodCode: string
  prodName: string
  versionNo: number
  /** CREATE/DECLARE/ISSUE/CHANGE/FORCE */
  changeType: string
  changeReason: string | null
  /** DRAFT/APPROVING/EFFECTIVE/REJECTED */
  changeStatus: string
  effectiveDate: string | null
  instanceId: string | null
  instanceNo: string | null
  approvalStatus: string | null
  createBy: string | null
  createTime: string
}

/** 变更版本详情 */
export interface ChangeVersionDetailVO extends ChangeVersionVO {
  items: ChangeCompareItemVO[] | null
  criticalFields: string[] | null
}

/** 变更前后值比对结果 */
export interface ChangeCompareVO {
  versionId: string
  versionNo: number
  changeStatus: string
  items: ChangeCompareItemVO[]
  changedCount: number
}

/** 存量业务影响评估 */
export interface ChangeImpactVO {
  versionId: string
  criticalFields: string[]
  criticalFieldNames: string[]
  confirmRequired: boolean
  tip: string | null
}

/** 变更历史查询条件 */
export interface ChangeVersionQuery {
  productId: string
  changeStatus?: string
  pageNum?: number
  pageSize?: number
}

/** 变更发起请求 */
export interface ChangeInitiate {
  changeReason?: string
  effectiveDate?: string
  force?: boolean
  remark?: string
}

/** 变更项 */
export interface ChangeItem {
  fieldCode: string
  fieldValue?: string | null
}

export const changeApi = {
  /** 发起变更：生成新版本草稿 */
  initiate: (productId: string, payload: ChangeInitiate) =>
    productApi.post<string>(`/change/${productId}`, payload),
  /** 填写变更项 */
  saveItems: (versionId: string, items: ChangeItem[]) =>
    productApi.put<void>(`/change/${versionId}/items`, items),
  /** 变更前后值比对 */
  compare: (versionId: string) => productApi.get<ChangeCompareVO>(`/change/${versionId}/compare`),
  /** 存量业务影响评估 */
  impact: (versionId: string) => productApi.get<ChangeImpactVO>(`/change/${versionId}/impact`),
  /** 提交变更审批 */
  submit: (versionId: string, confirmStockImpact?: boolean) =>
    productApi.post<void>(`/change/${versionId}/submit`, { confirmStockImpact }),
  /** 变更历史分页查询 */
  page: (query: ChangeVersionQuery) => productApi.get<PageResult<ChangeVersionVO>>('/change', query),
  /** 变更版本详情 */
  detail: (versionId: string) => productApi.get<ChangeVersionDetailVO>(`/change/${versionId}`),
}

export type ChangeApi = typeof changeApi
