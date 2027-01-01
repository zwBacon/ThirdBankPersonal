/**
 * 产品类型接口（《产品中心》11.2）。
 * 契约来源：product-service ProdTypeController，前缀 /product/type。
 */
import type { PageResult } from '@/common/api/types'
import { productApi } from './client'

/** 产品类型视图 */
export interface ProdTypeVO {
  id: string
  prodTypeCode: string
  prodTypeName: string
  /** DEPOSIT-存款 / FINANCE-理财 */
  category: string
  /** 当前字段定义版本号 */
  fieldVersion: number
  sortNo: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
}

/** 产品类型查询条件 */
export interface ProdTypeQuery {
  keyword?: string
  category?: string
  status?: string
  pageNum?: number
  pageSize?: number
}

export const typeApi = {
  /** 分页查询产品类型 */
  page: (query: ProdTypeQuery) => productApi.get<PageResult<ProdTypeVO>>('/type', query),
  /** 产品类型详情 */
  detail: (prodTypeId: string) => productApi.get<ProdTypeVO>(`/type/${prodTypeId}`),
}

export type TypeApi = typeof typeApi
