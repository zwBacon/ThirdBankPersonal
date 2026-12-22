// ============================================================
// expire.ts · 到期管理
// 来源：API_CONTRACT.md §3.14
// ============================================================

export interface ExpireRecord {
  id: string
  productId: string
  productName: string
  productCode: string
  holdingId: string
  customerId: string
  expireDate: string
  daysLeft: string
  expireLevel: 'URGENT' | 'IMPORTANT' | 'NORMAL'
  amount: string
  customerCount: string
  handledFlag: 'TRUE' | 'FALSE'
}

export interface ExpireSummary {
  d7Count: string
  d15Count: string
  d30Count: string
  totalAmount: string
  totalCustomers: string
  urgentCount: string
}

export interface ExpireCalendar {
  year: string
  month: string
  days: Array<{
    date: string
    count: string
    amount: string
    maxLevel: 'URGENT' | 'IMPORTANT' | 'NORMAL'
    productNames: string[]
  }>
}

export interface ExpirePageQuery {
  pageNum?: string | number
  pageSize?: string | number
  productId?: string
  expireLevel?: string
  handledFlag?: string
  expireDateStart?: string
  expireDateEnd?: string
  keyword?: string
}

// TODO 联调时验证字段完整性
