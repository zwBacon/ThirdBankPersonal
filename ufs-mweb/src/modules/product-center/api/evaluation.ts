// ============================================================
// api/evaluation.ts · 产品后评价
// 来源：specs/04_API_CONTRACT.md §24
// ============================================================

import { createService } from '@/api/request'
import type { Result, PageResult } from '@/types/api'
import type {
  Evaluation,
  EvaluationPageQuery,
  EvaluationSaveReq,
  EvaluationTriggerAction,
} from '@/modules/product-center/types/evaluation'

const http = createService('/api/product-center')
const { get, post, put } = http

export const evaluationApi = {
  page: (params: EvaluationPageQuery) =>
    get<PageResult<Evaluation>>('/product-evaluations/page', params),
  listByProduct: (productId: string) =>
    get<Result<Evaluation[]>>(`/product-evaluations/product/${productId}`),
  create: (data: EvaluationSaveReq) => post<Result<{ id: string }>>('/product-evaluations', data),
  update: (id: string, data: Partial<Evaluation>) =>
    put<Result<boolean>>(`/product-evaluations/${id}`, data),
  triggerAction: (id: string) =>
    post<Result<{ triggerAction: EvaluationTriggerAction }>>(
      `/product-evaluations/${id}/trigger-action`,
    ),
}
