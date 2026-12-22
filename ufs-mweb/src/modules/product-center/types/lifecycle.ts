// ============================================================
// lifecycle.ts · 生命周期
// 来源：API_CONTRACT.md §3.13
// ============================================================

export interface LifecycleNode {
  id: string
  productId: string
  nodeStatus: string
  nodeLabel: string
  actionName: string
  operatorId: string
  operatorName: string
  reachedAt: string
  durationDesc: string
  remark: string
  reachedFlag: 'TRUE' | 'FALSE'
  sortOrder: string
}

// TODO 联调时验证字段完整性
