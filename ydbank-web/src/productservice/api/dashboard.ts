/**
 * 产品看板接口（《产品中心》11.11）。
 * 契约来源：product-service DashboardController，前缀 /product/dashboard。
 */
import { productApi } from './client'

/** 维度统计项 */
export interface NameCountVO {
  name: string
  total: number
}

/** 最近操作动态 */
export interface OperationLogVO {
  id: number
  operateType: string | null
  targetType: string | null
  targetId: string | null
  targetName: string | null
  operatorId: number | null
  operateTime: string
  remark: string | null
}

/** 产品看板指标 */
export interface DashboardVO {
  totalCount: number
  statusDistribution: NameCountVO[]
  typeDistribution: NameCountVO[]
  newCount: number
  pendingApprovalCount: number
  expiringCount: number
  recentOperations: OperationLogVO[]
  statTime: string
}

export const dashboardApi = {
  /** 看板指标汇总 */
  board: () => productApi.get<DashboardVO>('/dashboard/board'),
}

export type DashboardApi = typeof dashboardApi
