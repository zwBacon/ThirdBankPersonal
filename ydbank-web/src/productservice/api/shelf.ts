/**
 * 上下架与渠道发布接口（《产品中心》11.8、R-034、R-035）。
 * 契约来源：product-service ShelfController，前缀 /product/shelf。
 */
import type { PageResult } from '@/common/api/types'
import type { ProductChannelVO } from './ledger'
import { productApi } from './client'

/** 可售机构 */
export interface SaleOrgVO {
  orgCode: string
  orgName: string | null
  sortNo: number | null
  remark: string | null
}

/** 定时上下架计划 */
export interface ShelfPlanVO {
  id: string
  productId: string
  /** SHELF-上架 / UNSHELF-下架 */
  planAction: string
  planTime: string
  /** PENDING/EXECUTED/FAILED/CANCELED */
  status: string
  executedTime: string | null
  failReason: string | null
  remark: string | null
}

/** 上下架状态 */
export interface ShelfStatusVO {
  productId: string
  prodCode: string
  prodName: string
  prodStatus: string
  shelfStatus: string | null
  saleStartDate: string | null
  saleEndDate: string | null
  channels: ProductChannelVO[]
  saleOrgs: SaleOrgVO[]
  pendingPlans: ShelfPlanVO[]
}

/** 上下架操作记录 */
export interface ShelfRecordVO {
  id: string
  productId: string
  /** SHELF/UNSHELF/CHANNEL_PUBLISH/CHANNEL_OFFLINE */
  operateType: string
  beforeStatus: string | null
  afterStatus: string | null
  channelScope: string | null
  effectiveTime: string | null
  planTime: string | null
  remark: string | null
  operatorId: string | null
  createTime: string
}

/** 上下架操作记录查询条件 */
export interface ShelfRecordQuery {
  operateType?: string
  pageNum?: number
  pageSize?: number
}

/** 定时计划创建请求 */
export interface ShelfPlanCreate {
  /** SHELF-上架 / UNSHELF-下架 */
  planAction: string
  planTime: string
  remark?: string
}

/** 渠道配置请求 */
export interface ChannelConfig {
  channelCode: string
  channelName?: string
  remark?: string
}

export const shelfApi = {
  /** 上架 */
  shelf: (productId: string) => productApi.post<void>(`/shelf/${productId}/shelf`),
  /** 下架 */
  unshelf: (productId: string) => productApi.post<void>(`/shelf/${productId}/unshelf`),
  /** 上下架状态查询 */
  status: (productId: string) => productApi.get<ShelfStatusVO>(`/shelf/${productId}/status`),
  /** 操作记录分页查询 */
  records: (productId: string, query: ShelfRecordQuery) =>
    productApi.get<PageResult<ShelfRecordVO>>(`/shelf/${productId}/records`, query),
  /** 定时计划清单 */
  plans: (productId: string) => productApi.get<ShelfPlanVO[]>(`/shelf/${productId}/plans`),
  /** 创建定时计划 */
  schedule: (productId: string, payload: ShelfPlanCreate) =>
    productApi.post<string>(`/shelf/${productId}/plans`, payload),
  /** 取消待执行计划 */
  cancelPlan: (planId: string) => productApi.post<void>(`/shelf/plans/${planId}/cancel`),
  /** 渠道与发布状态查询 */
  channels: (productId: string) => productApi.get<ProductChannelVO[]>(`/shelf/${productId}/channels`),
  /** 渠道配置：新增或更新渠道名称 */
  saveChannels: (productId: string, channels: ChannelConfig[]) =>
    productApi.put<void>(`/shelf/${productId}/channels`, channels),
  /** 渠道发布 */
  publishChannels: (productId: string, channelCodes: string[]) =>
    productApi.post<void>(`/shelf/${productId}/channels/publish`, { channelCodes }),
  /** 渠道下线 */
  offlineChannels: (productId: string, channelCodes: string[]) =>
    productApi.post<void>(`/shelf/${productId}/channels/offline`, { channelCodes }),
  /** 可售机构查询 */
  saleOrgs: (productId: string) => productApi.get<SaleOrgVO[]>(`/shelf/${productId}/sale-orgs`),
  /** 可售机构保存：整体替换 */
  saveSaleOrgs: (productId: string, orgs: SaleOrgVO[]) =>
    productApi.put<void>(`/shelf/${productId}/sale-orgs`, orgs),
}

export type ShelfApi = typeof shelfApi
