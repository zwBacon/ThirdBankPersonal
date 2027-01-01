/** 标准页面模板类型（《前端架构》5.3）。 */

/* ==================== 标准列表页 ==================== */
export interface StandardListPageProps {
  /** 列表标题 */
  title?: string
  /** 总条数：后端 long 字符串化，控件内部归一 */
  total?: number | string
  pageNum?: number
  pageSize?: number
  pageSizes?: number[]
  loading?: boolean
  showPagination?: boolean
}

export interface StandardListPageEmits {
  (e: 'update:pageNum', value: number): void
  (e: 'update:pageSize', value: number): void
  (e: 'page-change', pageNum: number, pageSize: number): void
  (e: 'search'): void
  (e: 'reset'): void
}

/* ==================== 标准表单页 ==================== */
/** 表单分组 */
export interface FormGroup {
  /** 分组标识，同时决定插槽名 `group-${key}` */
  key: string
  title: string
  description?: string
}

/** 单条校验规则 */
export interface FormRule {
  /** 必填 */
  required?: boolean
  /** 校验失败提示 */
  message: string
  /** 自定义校验，返回 false 视为不通过；空值不触发（由 required 负责） */
  validator?: (value: unknown) => boolean
}

/** 校验规则集合，键为字段名 */
export type FormRules = Record<string, FormRule[]>

/** 校验结果 */
export interface FormValidateResult {
  valid: boolean
  errors: Record<string, string[]>
}

export interface StandardFormPageProps {
  groups?: FormGroup[]
  rules?: FormRules
  loading?: boolean
  submitting?: boolean
  savingDraft?: boolean
  submitText?: string
  draftText?: string
  /** 是否展示暂存按钮 */
  showDraft?: boolean
  showCancel?: boolean
}

export interface StandardFormPageEmits {
  (e: 'submit'): void
  (e: 'draft'): void
  (e: 'cancel'): void
}
