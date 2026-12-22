// ============================================================
// modules/product-center/api/v2.ts · /v2 唯一出口
// 契约：《产品中心改造最终清单》§2
// 约定：所有路径相对 /api/product-center，统一 /v2/ 前缀
//       本文件只包含第一批只读接口；写动作第 2/3 轮再接
// ============================================================

import { createService } from '@/api/request'
import type { Result } from '@/types/api'
import type {
  ActionRequest,
  ActionResponse,
  ApprovalContext,
  DictBatchResp,
  FieldRuleReq,
  FieldRuleResp,
  IssueListResp,
  LifecycleEventResp,
  ProductState,
  ProductStateLite,
  QuotaSummary,
  SaleFileResp,
  TemplateFieldResp,
  WizardState,
} from '@/modules/product-center/types/v2'

const http = createService('/api/product-center')

export const v2Api = {
  /** GET /v2/products/{id}/state */
  state: (id: string, q?: { withIssue?: 1; withChannel?: 1; withQuota?: 1 }) =>
    http.get<Result<ProductState>>(`/v2/products/${id}/state`, q),

  /** POST /v2/products/state-batch（批量上限 200） */
  stateBatch: (ids: string[], opts?: { withIssue?: 1; withChannel?: 1 }) =>
    http.post<Result<Record<string, ProductStateLite>>>('/v2/products/state-batch', {
      ids,
      ...opts,
    }),

  /** POST /v2/product-field-rules */
  fieldRules: (body: FieldRuleReq) =>
    http.post<Result<FieldRuleResp>>('/v2/product-field-rules', body),

  /** POST /v2/dicts/batch */
  dictBatch: (typeCodes: string[], includeDisabled = false) =>
    http.post<Result<DictBatchResp>>('/v2/dicts/batch', { typeCodes, includeDisabled }),

  /** GET /v2/product-template-fields */
  templateFields: (q: { productType: string; templateId?: string; stage?: string }) =>
    http.get<Result<TemplateFieldResp>>('/v2/product-template-fields', q),

  /** GET /v2/product-template-fields/single-template */
  singleTemplateFields: (q: { productType: string; templateId?: string; stage?: string }) =>
    http.get<Result<TemplateFieldResp>>('/v2/product-template-fields/single-template', q),

  /** GET /v2/products/{id}/wizard-state */
  wizardState: (id: string) => http.get<Result<WizardState>>(`/v2/products/${id}/wizard-state`),

  /** GET /v2/products/{id}/issues */
  issues: (id: string, q?: { issueLifecycleStatus?: string; includeHistory?: boolean }) =>
    http.get<Result<IssueListResp>>(`/v2/products/${id}/issues`, q),

  /** GET /v2/products/{id}/sale-files */
  saleFiles: (id: string, q?: { paramVersionId?: string }) =>
    http.get<Result<SaleFileResp>>(`/v2/products/${id}/sale-files`, q),

  /** GET /v2/products/{id}/quota-summary */
  quotaSummary: (id: string, q?: { issueId?: string }) =>
    http.get<Result<QuotaSummary>>(`/v2/products/${id}/quota-summary`, q),

  /** GET /v2/approvals/instances/{id}/context */
  approvalContext: (id: string) =>
    http.get<Result<ApprovalContext>>(`/v2/approvals/instances/${id}/context`),

  /** GET /v2/product-lifecycles/{productId}/events */
  lifecycleEvents: (productId: string) =>
    http.get<Result<LifecycleEventResp>>(`/v2/product-lifecycles/${productId}/events`),

  /**
   * POST /v2/products/{id}/actions/{actionCode}
   * 契约：《产品中心改造最终清单》§2.4 / §3
   * 失败：P01100（data.guardErrors[]）/ P01004（data.state 为最新状态）
   */
  action: (id: string, actionCode: string, body: ActionRequest) =>
    http.post<Result<ActionResponse>>(`/v2/products/${id}/actions/${actionCode}`, body),
}
