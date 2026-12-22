// ============================================================
// faq.ts · 产品 FAQ
// 来源：API_CONTRACT.md §3.6
// ============================================================

export interface ProductFaq {
  id: string
  productId: string
  question: string
  answer: string
  sortOrder: string
  createdAt: string
}

// TODO 联调时验证字段完整性
