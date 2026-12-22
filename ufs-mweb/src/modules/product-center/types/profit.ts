// ============================================================
// profit.ts · 收益分析
// 来源：API_CONTRACT.md §3.17
// ============================================================

export interface ProfitStat {
  id: string
  statDate: string
  productId: string
  productCode: string
  productName: string
  costRate: string
  yieldRate: string
  spreadRate: string
  volume: string
  profitAmount: string
  trendType: 'UP' | 'DOWN'
  trendValue: string
}

export interface ProfitStatPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  statDate?: string
  productId?: string
}

export interface ProfitDashboard {
  kpis: {
    avgCostRate: string
    avgYieldRate: string
    avgSpreadRate: string
    totalVolume: string
    totalProfit: string
  }
  trend: Array<{ month: string; avgSpreadRate: string }>
  comparison: Array<{
    productId: string
    productName: string
    costRate: string
    yieldRate: string
    spreadRate: string
    volume: string
    trendType: 'UP' | 'DOWN'
    trendValue: string
  }>
}

// TODO 联调时验证字段完整性
