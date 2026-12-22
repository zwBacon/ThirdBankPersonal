// ============================================================
// modules/product-center/types/v2.ts · /v2 契约类型
// 唯一契约源：《产品中心改造最终清单》§2
// 约定：本文件只描述接口形状，不定义任何状态枚举值
// ============================================================

/** 动作对象（state.allowedActions / 各列表行 allowedActions） */
export interface AllowedAction {
  code: string
  label: string
  enabled: boolean
  reasonCode?: string
  message?: string
  requiredParams?: string[]
  confirm?: boolean
}

/** 阻断原因（与 guardErrors 同构） */
export interface BlockingReason {
  code: string
  field?: string
  message: string
}

/** 动作失败的 guard 错误 */
export interface GuardError {
  code: string
  field?: string
  message: string
}

/** ==================== 统一动作（§2.4 / §3） ==================== */

/** POST /v2/products/{id}/actions/{actionCode} 请求体 */
export interface ActionRequest {
  expectedVersion?: number
  idempotencyKey: string
  params?: Record<string, unknown>
  reason?: string
  operatorContext?: Record<string, unknown>
}

/** 动作成功返回 */
export interface ActionResponse {
  ok: boolean
  replayed?: boolean
  version?: number
  state?: Partial<ProductState>
  guardErrors?: GuardError[]
  approvalInstance?: { instanceId: string; instanceCode?: string }
  eventId?: string
}

/** 动作失败时 data 里的可读部分（P01004 / P01100） */
export interface ActionErrorData {
  ok?: boolean
  version?: number
  guardErrors?: GuardError[]
  state?: Partial<ProductState>
}

/** GET /v2/products/{id}/state */
export interface ProductState {
  productId: string
  productCode: string
  productName: string
  productTypeSnapshot: string
  businessLine: string
  catalogNodeId: string
  version: number
  lifecycleStage: string
  salesStatus: string
  globalListingStatus: string
  suspendFlag: boolean
  currentApproval?: {
    type: string
    status: string
    instanceId: string
    submittedAt: string
  }
  lastApprovedApproval?: {
    type: string
    status: string
    instanceId: string
    approvedAt: string
  }
  currentParamVersion?: {
    no: number
    status: string
    versionId: string
    publishedAt?: string | null
  }
  channelPublishSummary?: {
    total: number
    published: number
    notPublished: number
    offline: number
  }
  issueSummary?: {
    total: number
    raising: number
    established: number
    inForce: number
    failed: number
    terminated: number
  }
  quotaSummary?: {
    control: boolean
    totalAmount: string
    availableAmount: string
    unit: string
  }
  attachmentSummary?: {
    status: string
    passed: number
    failed: number
    waived: number
    pending: number
    total: number
  }
  allowedActions: AllowedAction[]
  blockingReasons: BlockingReason[]
  actionsVersion: number
  updatedAt: string
}

/** POST /v2/products/state-batch 单条（§2.3 轻量版） */
export type ProductStateLite = Partial<ProductState> & Pick<ProductState, 'productId'>

/** ==================== 字典 ==================== */

/** 字典项；theme 来自 item_extra.theme */
export interface DictItemV2 {
  value: string
  label: string
  theme?: string
  sortOrder?: number
  parentCode?: string
  groupCode?: string
  groupLabel?: string
  extra?: Record<string, unknown> | null
}

/** POST /v2/dicts/batch */
export interface DictBatchResp {
  dictVersion: string
  types: Record<string, { label: string; items: DictItemV2[] }>
}

/** ==================== 字段规则 ==================== */

export interface ValidateRule {
  type: string
  min?: number
  max?: number
  step?: number
  precision?: number
  unit?: string
  sumField?: string
  targetField?: string
  pattern?: string
  /** 后端可能补充的扩展键 */
  [key: string]: unknown
}

export interface FieldRule {
  fieldCode: string
  fieldName: string
  visible: boolean
  required: boolean
  readonly: boolean
  defaultValue?: unknown
  defaultValueSource?: string
  options?: Array<{ value: string; label: string }> | null
  validateRule?: ValidateRule
  errorCode?: string
  errorMessage?: string
  ruleSource?: string
  ruleVersion?: string
  /** 允许后端补充展示字段 */
  [key: string]: unknown
}

export interface CrossRule {
  ruleId: string
  fields: string[]
  type: string
  errorCode: string
  errorMessage: string
}

export interface FieldRuleReq {
  productType: string
  catalogNodeId?: string
  stage?: string
  scene?: string
  contextValues: Record<string, unknown>
  fieldCodes?: string[]
}

export interface FieldRuleResp {
  ruleVersion: string
  rules: FieldRule[]
  crossRules: CrossRule[]
}

/** 字段规则校验失败（P01109 的 data.fieldErrors[]） */
export interface FieldError {
  fieldCode: string
  errorCode: string
  errorMessage: string
}

/** ==================== 模板属性清单 ==================== */

export interface TemplateField {
  fieldCode: string
  fieldName: string
  common: boolean
  required: boolean
  dataType: string
  dictType?: string | null
  defaultValueSource: string
  defaultValue?: unknown
  step?: string
  order?: number
}

export interface TemplateFieldResp {
  productType: string
  templateId?: string
  stage: string
  editable: boolean
  ruleVersion: string
  groups: Array<{ key: string; label: string; fields: TemplateField[] }>
  commonFields?: TemplateField[]
  featureFields?: TemplateField[]
  fields?: TemplateField[]
  summary: { commonCount: number; featureCount: number; total: number }
}

/** ==================== 向导状态 ==================== */

export interface WizardStep {
  step: number
  code: string
  label: string
  status: string
  errorCount: number
}

export interface WizardState {
  productId: string
  currentStep: number
  steps: WizardStep[]
  draftSavedAt?: string
  version: number
  allowedActions: AllowedAction[]
}

/** ==================== 期次 ==================== */

export interface IssueItem {
  issueId: string
  issueCode: string
  issueName: string
  status: string
  raiseStartDate?: string
  raiseEndDate?: string
  establishCondition?: string
  plannedAmount?: string
  subscribedAmount?: string
  quotaTotal?: string
  quotaAvailable?: string
  rateSummary?: string
  paramVersionId?: string
  attachmentVersionId?: string
  channels?: Array<{ channelCode: string; publishStatus: string }>
  /** 契约补充：saleMode 用于查色，saleLabel 用于展示 */
  saleMode?: string | null
  saleLabel?: string | null
  allowedActions: AllowedAction[]
  blockingReasons: BlockingReason[]
}

export interface IssueListResp {
  list: IssueItem[]
  total: number
}

/** ==================== 1+9 文件 ==================== */

export interface SaleFileItem {
  itemCode: string
  itemName: string
  seqNo: number
  required: boolean
  sourceMode?: string
  ruleSource?: string
  ruleVersion?: string
  templateId?: string
  templateVersion?: string
  fileId?: string
  fileVersion?: number
  genStatus?: string
  verifyStatus?: string
  waiverReason?: string | null
  approvalRef?: string | null
  reviewer?: string
  reviewTime?: string
  allowedActions: AllowedAction[]
}

export interface SaleFileSummary {
  status: string
  total: number
  passed: number
  failed: number
  waived: number
  pending: number
}

export interface SaleFileResp {
  summary: SaleFileSummary
  items: SaleFileItem[]
}

/** ==================== 额度 ==================== */

export interface QuotaSummary {
  control: boolean
  product: {
    totalAmount: string
    usedAmount: string
    availableAmount: string
    warnThreshold?: string
    unit: string
  }
  issues: Array<{
    issueId: string
    totalAmount: string
    usedAmount: string
    availableAmount: string
    status: string
  }>
  channels: Array<{
    channelCode: string
    allocAmount: string
    usedAmount: string
    availableAmount: string
  }>
  freezeRecords: Array<{
    freezeId: string
    amount: string
    status: string
    bizRef: string
    createdAt: string
  }>
  allowedActions: AllowedAction[]
  blockingReasons: BlockingReason[]
}

/** ==================== 生命周期事件 ==================== */

export interface LifecycleEvent {
  eventId: string
  eventType: string
  eventLabel: string
  occurredAt: string
  operator?: { id: string; name: string; dept?: string }
  targetType?: string
  targetId?: string
  summary?: string
  detail?: Record<string, unknown>
  source?: string
}

export interface LifecycleEventResp {
  events: LifecycleEvent[]
  hasMore: boolean
}

/** ==================== 审批聚合上下文 ==================== */

export interface ApprovalContext {
  instance: {
    instanceId: string
    approvalType: string
    status: string
    currentNode?: { code: string; name: string }
    submitter?: { id: string }
    submittedAt?: string
  }
  tasks: Array<{
    taskId: string
    nodeName: string
    assignee?: string
    status: string
    allowedActions: AllowedAction[]
  }>
  productState?: ProductState
  paramVersion?: {
    no: number
    status: string
    diff?: Array<{ fieldCode: string; before: unknown; after: unknown }>
  }
  attachmentItems?: SaleFileItem[]
  quota?: QuotaSummary
  issues?: IssueItem[]
  opinionChain?: Array<{
    node: string
    approver: string
    result: string
    comment?: string
    at?: string
  }>
}
