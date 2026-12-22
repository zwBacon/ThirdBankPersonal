// ============================================================
// evaluation.ts · 产品后评价
// 来源：specs/04_API_CONTRACT.md §24
// ============================================================

export type EvaluationConclusion = 'CONTINUE' | 'OPTIMIZE' | 'EXIT'
export type EvaluationTriggerAction = 'NONE' | 'SUGGEST_CHANGE' | 'SUGGEST_EXIT'

export interface Evaluation {
  id: string
  productId: string
  productName?: string
  evaluateVersion: string
  evaluatePeriod: string
  goalAchievementRate: string
  riskAdjustedReturn: string
  complaintRate: string
  customerFeedbackScore: string
  evaluationConclusion: EvaluationConclusion
  evaluationSummary: string
  triggerAction: EvaluationTriggerAction
  triggeredAt?: string
  createdAt?: string
}

export interface EvaluationPageQuery {
  pageNum?: string | number
  pageSize?: string | number
  productId?: string
  evaluationConclusion?: string
  evaluatePeriod?: string
}

export interface EvaluationSaveReq {
  productId: string
  evaluatePeriod: string
  goalAchievementRate: string
  riskAdjustedReturn: string
  complaintRate: string
  customerFeedbackScore: string
  evaluationConclusion: string
  evaluationSummary: string
}
