/**
 * 产品目录接口（《产品中心》11.1、11.2）。
 * 契约来源：product-service CatalogController，前缀 /product/catalog。
 */
import { productApi } from './client'

/** 产品目录视图：树形返回时携带下级目录 */
export interface CatalogVO {
  id: number
  catalogCode: string
  catalogName: string
  parentId: number | null
  catalogPath: string | null
  catalogLevel: number | null
  sortNo: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
  children: CatalogVO[] | null
}

export const catalogApi = {
  /** 产品目录树 */
  tree: () => productApi.get<CatalogVO[]>('/catalog/tree'),
}

export type CatalogApi = typeof catalogApi
