/**
 * 产品附件类型接口（《产品中心》11.2）。
 * 契约来源：product-service AttachTypeController，前缀 /product/attach-type。
 */
import { productApi } from './client'

/** 附件类型视图 */
export interface AttachTypeVO {
  id: number
  prodTypeId: number
  attachCode: string
  attachName: string
  /** 1-必需 / 0-可选 */
  requiredFlag: number
  /** 1-可生成 / 0-仅可上传 */
  generableFlag: number
  docTemplateId: number | null
  sortNo: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
}

export const attachTypeApi = {
  /** 按产品类型查询附件类型清单 */
  list: (prodTypeId: number, status?: string) =>
    productApi.get<AttachTypeVO[]>('/attach-type/list', { prodTypeId, status }),
}

export type AttachTypeApi = typeof attachTypeApi
