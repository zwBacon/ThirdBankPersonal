/**
 * 产品字段定义接口（《产品中心》11.2、R-024）。
 * 契约来源：product-service FieldDefController，前缀 /product/field-def。
 */
import { productApi } from './client'

/** 字段定义视图 */
export interface FieldDefVO {
  id: string
  prodTypeId: string
  defVersion: number
  fieldCode: string
  fieldName: string
  /** STRING/NUMBER/AMOUNT/RATE/DATE/BOOLEAN/DICT */
  dataType: string
  /** DECLARE-申报 / ISSUE-发行 */
  stage: string
  groupName: string | null
  /** 1-必填 / 0-非必填 */
  requiredFlag: number
  validateRule: string | null
  dictTypeCode: string | null
  linkRule: string | null
  sortNo: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
}

/** 字段定义查询条件 */
export interface FieldDefQuery {
  prodTypeId: string
  defVersion?: number
  stage?: string
  status?: string
}

/** 字段定义版本清单项 */
export interface FieldDefVersionVO {
  defVersion: number
  /** 计数字段：后端 long 统一字符串化 */
  fieldCount: string
  current: boolean
}

/** 字段定义版本快照 */
export interface FieldDefSnapshotVO {
  prodTypeId: string
  prodTypeCode: string
  fieldVersion: number
  fields: FieldDefVO[]
}

export const fieldDefApi = {
  /** 字段定义清单：未指定版本时返回当前版本 */
  list: (query: FieldDefQuery) => productApi.get<FieldDefVO[]>('/field-def/list', query),
  /** 字段定义版本清单 */
  versions: (prodTypeId: string) =>
    productApi.get<FieldDefVersionVO[]>('/field-def/versions', { prodTypeId }),
  /** 快照字段定义版本：产品创建时调用，fieldVersion 须随产品保存 */
  snapshot: (prodTypeId: string) =>
    productApi.get<FieldDefSnapshotVO>('/field-def/snapshot', { prodTypeId }),
}

export type FieldDefApi = typeof fieldDefApi
