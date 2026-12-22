// ============================================================
// holding.ts · 客户持有
// 来源：API_CONTRACT.md §3.17
// ============================================================

export interface CustomerHolding {
  id: string
  customerId: string
  customerName: string
  customerType: 'INDIVIDUAL' | 'CORPORATE'
  productId: string
  productCode: string
  productName: string
  issueId: string
  amount: string
  ratio: string
  startDate: string
  expireDate: string
  holdingStatus: 'HOLDING' | 'MATURED' | 'REDEEMED'
}

export interface HoldingPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  customerId?: string
  productId?: string
  holdingStatus?: string
  expireDateStart?: string
  expireDateEnd?: string
}

export interface HoldingDashboard {
  kpis: {
    totalCustomerCount: string
    totalAmount: string
    avgHoldingAmount: string
    expiringCustomerCount: string
  }
  typeDistribution: Array<{ customerType: string; amount: string }>
  amountRangeDistribution: Array<{ range: string; count: string }>
}

// TODO 联调时验证字段完整性
