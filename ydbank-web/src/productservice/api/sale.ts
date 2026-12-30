/**
 * 可售产品视图接口（《产品中心》11.9）：只读，不提供任何写能力。
 * 契约来源：product-service SaleProductController，前缀 /product/sale。
 */
import type { PageResult } from '@/common/api/types'
import { productApi } from './client'

/** 可售产品视图 */
export interface SaleProductVO {
  id: number
  prodCode: string
  prodName: string
  prodTypeCode: string
  prodTypeName: string
  currency: string
  minAmount: string | null
  execRate: string | null
  termValue: number | null
  termUnit: string | null
  saleStartDate: string | null
  saleEndDate: string | null
  valueDate: string | null
  maturityDate: string | null
  channelCodes: string[]
  orgCodes: string[]
}

/** 可售产品查询条件 */
export interface SaleProductQuery {
  prodName?: string
  prodCode?: string
  prodTypeId?: number
  channelCode?: string
  orgCode?: string
  pageNum?: number
  pageSize?: number
}

export const saleApi = {
  /** 可售产品分页查询 */
  page: (query: SaleProductQuery) => productApi.get<PageResult<SaleProductVO>>('/sale', query),
  /** 可售产品详情 */
  detail: (productId: number) => productApi.get<SaleProductVO>(`/sale/${productId}`),
}

export type SaleApi = typeof saleApi
