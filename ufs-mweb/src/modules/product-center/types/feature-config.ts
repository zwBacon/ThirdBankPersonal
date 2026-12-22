// ============================================================
// feature-config.ts · 字段元数据契约
// 来源：FEATURE_CONFIG_CONTRACT.md v1.0.0（冻结版）
// ============================================================

// ============ FieldType（17 种） ============
export type FieldType =
  | 'text'
  | 'textarea'
  | 'amount'
  | 'rate'
  | 'percent'
  | 'integer'
  | 'date'
  | 'datetime'
  | 'select'
  | 'multiSelect'
  | 'radio'
  | 'switch'
  | 'readonly'
  | 'array'
  | 'file'
  | 'image'
  | 'richtext' // 降级为 textarea

// ============ 步骤 ============
export type StepKey =
  | 'STEP_1_IDENTITY'
  | 'STEP_2_CLASSIFICATION'
  | 'STEP_3_SUITABILITY'
  | 'STEP_4_ISSUANCE'
  | 'STEP_5_COMPLIANCE'
  | 'postApproval'

export interface StepConfig {
  key?: StepKey
  title?: string
  stepKey?: StepKey
  stepName?: string
  description?: string
  /** 主表字段（仅包含该步骤对应的字段，按 group 拆分好） */
  fields?: ProductFieldConfig[]
}

// ============ 模式 / 显隐 ============
export type VisibleOnMode = 'create' | 'edit' | 'view' | 'postApproval' | 'diff'

export type OnHideValue = 'keep' | 'clear'

// ============ 脱敏 ============
export type MaskType = 'creditCode' | 'mobile' | 'idNo'

// ============ 单位 ============
export type Unit = 'bps' | 'yuan' | 'wanyuan' | 'day' | 'month' | 'year'

// ============ 只读格式 ============
export type ReadonlyFormat = 'datetime' | 'amount' | 'rate' | 'boolean'

// ============ 条件表达式 ============
export type CondOp = 'eq' | 'ne' | 'in' | 'notIn' | 'truthy' | 'falsy' | 'gt' | 'lt' | 'contains'

export interface Condition {
  field: string
  op: CondOp
  value?: unknown
}

export interface ConditionGroup {
  logic: 'AND' | 'OR'
  conditions: Array<Condition | ConditionGroup>
}

// ============ 条件字典 ============
export interface ConditionalDict {
  when: ConditionGroup
  dictCode: string
}

// ============ 字段校验规则 ============
export interface FieldRule {
  pattern?: string
  min?: number
  max?: number
  maxLength?: number
  message: string
}

// ============ ProductFieldConfig（40 项） ============
export interface ProductFieldConfig {
  // 基础 14 项
  key: string
  label: string
  type: FieldType
  group: StepKey
  span?: 1 | 2 | 3
  dictCode?: string
  placeholder?: string
  help?: string
  suffix?: string
  currencyFieldKey?: string
  defaultValue?: unknown
  required?: boolean
  rules?: FieldRule[]
  order: number
  phase: 'create' | 'postApproval'

  // 元数据 13 项
  precision?: number
  unit?: Unit
  readOnlyOnUpdate?: boolean
  sensitive?: boolean
  maskType?: MaskType
  requiresApproval?: boolean
  auditLog?: boolean
  dictCascade?: { parentField: string }
  conditionalDict?: ConditionalDict[]
  permissionCode?: string
  emptyAsNull?: boolean
  fieldGroup?: string
  visibleOnMode?: VisibleOnMode[]

  // 跨字段联动 3 项
  visibleWhen?: ConditionGroup
  requiredWhen?: ConditionGroup
  disabledWhen?: ConditionGroup

  // array 配套 4 项
  items?: ProductFieldConfig[]
  minItems?: number
  maxItems?: number
  rowKey?: string

  // file/image 配套 4 项
  accept?: string
  maxSizeMB?: number
  multiple?: boolean
  previewable?: boolean

  // readonly 配套 1 项
  format?: ReadonlyFormat

  // 交互层 1 项
  onHideValue?: OnHideValue

  readOnly?: boolean
  editableWhen?: ConditionGroup
  disabled?: boolean
}

// ============ 条件执行顺序 ============
// 1. visibleOnMode → 2. visibleWhen → 3. disabledWhen → 4. requiredWhen
// 四者 AND；任一 false 即短路

// ============ FieldValidation ============
export interface FieldValidation {
  ruleId: string
  fields: string[]
  op: 'gte' | 'lte' | 'gt' | 'lt' | 'neq' | 'range' | 'notOverlap'
  range?: [number, number]
  message: string
}

// ============ FeatureConfig ============
export interface FeatureConfig {
  steps: StepConfig[]
  featureSets: Array<{
    setCode: 'biz' | 'issuer' | 'compliance' | 'deposit'
    setName: string
    fields: ProductFieldConfig[]
  }>
}

// TODO 联调时验证字段完整性
