/**
 * 产品看板接口（《产品中心》11.11）。
 * 契约来源：product-service DashboardController，前缀 /product/dashboard。
 */
import { productApi } from './client'

/** 维度统计项 */
export interface NameCountVO {
  name: string
  /** 计数字段：后端 long 统一字符串化 */
  total: string
}

/** 最近操作动态 */
export interface OperationLogVO {
  id: string
  operateType: string | null
  targetType: string | null
  targetId: string | null
  targetName: string | null
  operatorId: string | null
  operateTime: string
  remark: string | null
}

/** 产品看板指标 */
export interface DashboardVO {
  /** 以下计数由后端 long 序列化为字符串 */
  totalCount: string
  statusDistribution: NameCountVO[]
  typeDistribution: NameCountVO[]
  newCount: string
  pendingApprovalCount: string
  expiringCount: string
  recentOperations: OperationLogVO[]
  statTime: string
}

export const dashboardApi = {
  /** 看板指标汇总 */
  board: () => productApi.get<DashboardVO>('/dashboard/board'),
}

export type DashboardApi = typeof dashboardApi
