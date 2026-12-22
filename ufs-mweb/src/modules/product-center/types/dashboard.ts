// ============================================================
// dashboard.ts · 产品看板
// 来源：API_CONTRACT.md §3.3 + §5
// ============================================================

export interface DashboardQuery {
  trendMonths?: string | number
  expireTopN?: string | number
  activityTopN?: string | number
  salesTopN?: string | number
}

export interface DashboardOverview {
  kpis: {
    totalCount: string
    onSaleCount: string
    pendingCount: string
    todayNewCount: string
    expiringCount: string
    avgRate: string
  }
  statusDistribution: Array<{ status: string; label: string; count: string; ratio: string }>
  categoryDistribution: Array<{ code: string; label: string; amount: string; ratio: string }>
  trend: Array<{ date: string; balance: string }>
  expireWarnings: Array<{
    productId: string
    productName: string
    productCode: string
    daysLeft: string
    level: string
    amount: string
    customerCount: string
  }>
  recentActivities: Array<{
    id: string
    type: string
    text: string
    relativeTime: string
    createdAt: string
  }>
  salesRank: Array<{
    rank: string
    productId: string
    productName: string
    salesAmount: string
    customerCount: string
    rate: string
  }>
}

// TODO 联调时验证字段完整性

// ============ 可售产品视图/货架（v2.0.0 新增） ============
export interface AvailableProduct {
  productId: string
  productCode: string
  productName: string
  catalogName: string
  customerSegment: string
  riskLevel: string
  lifecycleStage: string
  channelCode: string
  channelName: string
  publishFlag: 'TRUE' | 'FALSE'
}

export interface AvailableProductQuery {
  pageNum?: string | number
  pageSize?: string | number
  catalogCode?: string
  customerSegment?: string
  channelCode?: string
  lifecycleStage?: string
}
