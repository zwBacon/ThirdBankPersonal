// ============================================================
// sales.ts · 销售统计
// 来源：API_CONTRACT.md §3.17
// ============================================================

export interface SalesStat {
  id: string
  statDate: string
  productId: string
  productCode: string
  productName: string
  channelCode: string
  salesAmount: string
  salesCount: string
  customerCount: string
  newCustomerCount: string
}

export interface SalesStatPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  statDate?: string
  productId?: string
  channelCode?: string
}

export interface SalesDashboard {
  kpis: {
    totalSalesAmount: string
    totalSalesCount: string
    avgAmount: string
    activeCustomerCount: string
    newCustomerRatio: string
    salesAmountChange: string
  }
  trend: Array<{ label: string; salesAmount: string }>
  channelDistribution: Array<{ channelName: string; salesAmount: string }>
  productRank: Array<{
    rank: string
    productName: string
    salesAmount: string
    ratio: string
    salesCount: string
  }>
}

// TODO 联调时验证字段完整性
