/**
 * 基础控件类型定义。
 *
 * 约束（《前端架构》5.1）：
 * 1. 每个控件的 props / emits 必须完整 TS 类型定义并经 `@/common/components` 导出；
 * 2. 控件只渲染后端返回的数据，不做字段兜底与语义兼容；
 * 3. 金额、利率使用字符串承载，禁止用 number 参与金额运算（《技术选型》3.3）。
 */

/** 控件尺寸 */
export type ControlSize = 'small' | 'default' | 'large'

/** 控件状态语义 */
export type ControlStatus = 'default' | 'primary' | 'success' | 'warning' | 'danger' | 'info'

/** 排列方向 */
export type Direction = 'horizontal' | 'vertical'

/** 选项值：与后端字典值一致，不做类型转换 */
export type SelectValue = string | number | boolean

/** 可选项 */
export interface SelectOption<V extends SelectValue = SelectValue> {
  label: string
  value: V
  disabled?: boolean
}

/* ==================== 下拉框 ==================== */
export interface YdSelectProps {
  modelValue?: SelectValue | null
  options?: SelectOption[]
  /**
   * 未选择时的灰色占位文案。
   * 占位文案只出现在输入框内，始终不会成为可选项；列表只包含 options 中的真实数据，
   * 无可选数据时列表展示"暂无可选项"空状态。
   */
  placeholder?: string
  disabled?: boolean
  clearable?: boolean
  size?: ControlSize
}

export interface YdSelectEmits {
  (e: 'update:modelValue', value: SelectValue | null): void
  (e: 'change', value: SelectValue | null, option: SelectOption | null): void
  (e: 'clear'): void
}

/* ==================== 日期 ==================== */
export interface YdDatePickerProps {
  modelValue?: string
  placeholder?: string
  /** 最小可选日期，格式 yyyy-MM-dd */
  min?: string
  /** 最大可选日期，格式 yyyy-MM-dd */
  max?: string
  disabled?: boolean
  clearable?: boolean
  size?: ControlSize
}

export interface YdDatePickerEmits {
  (e: 'update:modelValue', value: string): void
  (e: 'change', value: string): void
  (e: 'clear'): void
}

/* ==================== 文本域 ==================== */
export type TextareaResize = 'none' | 'both' | 'horizontal' | 'vertical'

export interface YdTextareaProps {
  modelValue?: string
  placeholder?: string
  rows?: number
  maxlength?: number
  disabled?: boolean
  showCount?: boolean
  resize?: TextareaResize
  size?: ControlSize
}

export interface YdTextareaEmits {
  (e: 'update:modelValue', value: string): void
  (e: 'change', value: string): void
  (e: 'focus', event: FocusEvent): void
  (e: 'blur', event: FocusEvent): void
}

/* ==================== 多选框 ==================== */
export interface YdMultiSelectProps {
  modelValue?: SelectValue[]
  options?: SelectOption[]
  placeholder?: string
  disabled?: boolean
  clearable?: boolean
  /** 最多可选数量 */
  max?: number
  size?: ControlSize
}

export interface YdMultiSelectEmits {
  (e: 'update:modelValue', value: SelectValue[]): void
  (e: 'change', value: SelectValue[]): void
  (e: 'clear'): void
}

/* ==================== Radio ==================== */
export interface YdRadioGroupProps {
  modelValue?: SelectValue | null
  options?: SelectOption[]
  disabled?: boolean
  direction?: Direction
  /** 单选组名，缺省自动生成 */
  name?: string
}

export interface YdRadioGroupEmits {
  (e: 'update:modelValue', value: SelectValue): void
  (e: 'change', value: SelectValue): void
}

/* ==================== Checkbox ==================== */
export interface YdCheckboxGroupProps {
  modelValue?: SelectValue[]
  options?: SelectOption[]
  disabled?: boolean
  direction?: Direction
  /** 最少选中数量 */
  min?: number
  /** 最多选中数量 */
  max?: number
}

export interface YdCheckboxGroupEmits {
  (e: 'update:modelValue', value: SelectValue[]): void
  (e: 'change', value: SelectValue[]): void
}

/* ==================== 时间 ==================== */
export interface YdTimePickerProps {
  modelValue?: string
  placeholder?: string
  /** 最小可选时间，格式 HH:mm:ss */
  min?: string
  /** 最大可选时间，格式 HH:mm:ss */
  max?: string
  /** 步进秒数，默认 1 */
  step?: number
  disabled?: boolean
  clearable?: boolean
  size?: ControlSize
}

export interface YdTimePickerEmits {
  (e: 'update:modelValue', value: string): void
  (e: 'change', value: string): void
  (e: 'clear'): void
}

/* ==================== 日期范围 ==================== */
export type DateRange = [string, string]

export interface YdDateRangePickerProps {
  modelValue?: DateRange | null
  startPlaceholder?: string
  endPlaceholder?: string
  min?: string
  max?: string
  disabled?: boolean
  clearable?: boolean
  size?: ControlSize
}

export interface YdDateRangePickerEmits {
  (e: 'update:modelValue', value: DateRange | null): void
  (e: 'change', value: DateRange | null): void
  (e: 'clear'): void
}

/* ==================== 时间范围 ==================== */
export type TimeRange = [string, string]

export interface YdTimeRangePickerProps {
  modelValue?: TimeRange | null
  startPlaceholder?: string
  endPlaceholder?: string
  disabled?: boolean
  clearable?: boolean
  size?: ControlSize
}

export interface YdTimeRangePickerEmits {
  (e: 'update:modelValue', value: TimeRange | null): void
  (e: 'change', value: TimeRange | null): void
  (e: 'clear'): void
}

/* ==================== 文件上传 ==================== */
/** 上传项：字段与配置中心文件契约一致，禁止前端拼装额外字段 */
export interface UploadFileItem {
  fileId?: string | number
  fileName: string
  fileSize: number
  url?: string
}

/** 自定义上传实现，返回后端文件对象 */
export type UploadRequest = (file: File) => Promise<UploadFileItem>

export interface YdFileUploadProps {
  modelValue?: UploadFileItem[]
  /** 接受的文件类型，如 .pdf,.docx */
  accept?: string
  /** 单文件大小上限（MB） */
  maxSizeMb?: number
  maxCount?: number
  multiple?: boolean
  disabled?: boolean
  tip?: string
  /** 上传实现：未提供时仅在前端登记文件，由页面自行提交 */
  request?: UploadRequest
}

export interface YdFileUploadEmits {
  (e: 'update:modelValue', value: UploadFileItem[]): void
  (e: 'change', value: UploadFileItem[]): void
  (e: 'remove', file: UploadFileItem): void
  /** 数量或大小超出限制的文件 */
  (e: 'exceed', files: File[]): void
  (e: 'success', file: UploadFileItem): void
  (e: 'error', error: unknown, file: File): void
}

/* ==================== 新增 / 删除 / 修改按钮 ==================== */
export interface YdAddButtonProps {
  text?: string
  disabled?: boolean
  loading?: boolean
  size?: ControlSize
  /** 纯图标形态 */
  iconOnly?: boolean
}

export interface YdAddButtonEmits {
  (e: 'click', event: MouseEvent): void
}

export interface YdDeleteButtonProps {
  text?: string
  disabled?: boolean
  loading?: boolean
  size?: ControlSize
  iconOnly?: boolean
}

export interface YdDeleteButtonEmits {
  (e: 'click', event: MouseEvent): void
}

export interface YdEditButtonProps {
  text?: string
  disabled?: boolean
  loading?: boolean
  size?: ControlSize
  iconOnly?: boolean
}

export interface YdEditButtonEmits {
  (e: 'click', event: MouseEvent): void
}

/* ==================== 表格行内图标按钮 ==================== */
/**
 * 列表"操作"列的图标语义。
 *
 * 约束（全局界面规范）：列表操作列一律使用纯图标按钮，文字说明只通过悬停提示给出，
 * 不允许出现带文字的长按钮。
 */
export type ActionIconName =
  | 'edit'
  | 'delete'
  | 'add'
  | 'list'
  | 'view'
  | 'compare'
  | 'change'
  | 'toggle'
  | 'grant'
  | 'reset'
  | 'sort-up'
  | 'sort-down'
  | 'copy'
  | 'submit'
  | 'approve'
  | 'reject'
  | 'return'
  | 'transfer'
  | 'revoke'
  | 'trace'
  | 'link'
  | 'preview'
  | 'download'
  | 'upload'
  | 'versions'
  | 'classify'
  | 'export'
  | 'publish'
  | 'offline'
  | 'schedule'
  | 'generate'
  | 'regenerate'
  | 'settings'

export interface YdIconButtonProps {
  /** 图标语义 */
  icon: ActionIconName
  /** 文字提示：悬停提示与无障碍名称，图标按钮必须提供 */
  text: string
  /** 视觉语义：danger 用于删除类，primary 用于主要动作 */
  type?: 'default' | 'primary' | 'danger'
  disabled?: boolean
}

export interface YdIconButtonEmits {
  (e: 'click', event: MouseEvent): void
}

/* ==================== 金额输入框 ==================== */
export interface YdAmountInputProps {
  /** 金额字符串，禁止使用 number 承载（decimal(20,2)） */
  modelValue?: string
  placeholder?: string
  /** 小数位，默认 2 */
  precision?: number
  /** 最小值（字符串） */
  min?: string
  /** 最大值（字符串） */
  max?: string
  disabled?: boolean
  readonly?: boolean
  /** 失焦后按千分位展示 */
  groupSeparator?: boolean
  size?: ControlSize
}

export interface YdAmountInputEmits {
  (e: 'update:modelValue', value: string): void
  (e: 'change', value: string): void
  (e: 'blur', value: string): void
}

/* ==================== 数字输入框 ==================== */
export interface YdNumberInputProps {
  modelValue?: number | null
  min?: number
  max?: number
  step?: number
  /** 小数位，0 表示整数 */
  precision?: number
  placeholder?: string
  disabled?: boolean
  size?: ControlSize
}

export interface YdNumberInputEmits {
  (e: 'update:modelValue', value: number | null): void
  (e: 'change', value: number | null): void
}

/* ==================== 树形选择器 ==================== */
export interface TreeNode {
  label: string
  value: SelectValue
  disabled?: boolean
  children?: TreeNode[]
}

export interface YdTreeSelectProps {
  modelValue?: SelectValue | SelectValue[] | null
  data?: TreeNode[]
  placeholder?: string
  multiple?: boolean
  clearable?: boolean
  disabled?: boolean
  defaultExpandAll?: boolean
  size?: ControlSize
}

export interface YdTreeSelectEmits {
  (e: 'update:modelValue', value: SelectValue | SelectValue[] | null): void
  (e: 'change', value: SelectValue | SelectValue[] | null): void
  (e: 'clear'): void
}

/* ==================== 日历 ==================== */
export interface CalendarEvent {
  /** 事件日期，格式 yyyy-MM-dd */
  date: string
  label?: string
  type?: ControlStatus
}

export interface YdCalendarProps {
  /** 选中日期，格式 yyyy-MM-dd */
  modelValue?: string
  min?: string
  max?: string
  /** 禁用日期判定 */
  disabledDate?: (date: string) => boolean
  events?: CalendarEvent[]
  size?: ControlSize
}

export interface YdCalendarEmits {
  (e: 'update:modelValue', value: string): void
  (e: 'change', value: string): void
  (e: 'monthChange', year: number, month: number): void
}

/* ==================== 分页选择器 ==================== */
export interface YdPaginationProps {
  pageNum?: number
  pageSize?: number
  /** 总条数：后端 long 字符串化，控件内部归一为数字参与页数换算 */
  total?: number | string
  pageSizes?: number[]
  disabled?: boolean
  showTotal?: boolean
  showSizeChanger?: boolean
}

export interface YdPaginationEmits {
  (e: 'update:pageNum', value: number): void
  (e: 'update:pageSize', value: number): void
  (e: 'change', pageNum: number, pageSize: number): void
}

/* ==================== 提示框 ==================== */
export type TooltipPlacement = 'top' | 'bottom' | 'left' | 'right'
export type TooltipTrigger = 'hover' | 'click'

export interface YdTooltipProps {
  content?: string
  placement?: TooltipPlacement
  trigger?: TooltipTrigger
  maxWidth?: number
  disabled?: boolean
}

export interface YdTooltipEmits {
  (e: 'show'): void
  (e: 'hide'): void
}

/* ==================== 确认弹窗 ==================== */
export type ConfirmType = 'warning' | 'danger' | 'info'

export interface YdConfirmDialogProps {
  visible?: boolean
  title?: string
  content?: string
  type?: ConfirmType
  confirmText?: string
  cancelText?: string
  loading?: boolean
  width?: number
}

export interface YdConfirmDialogEmits {
  (e: 'update:visible', value: boolean): void
  (e: 'confirm'): void
  (e: 'cancel'): void
}

/* ==================== 进度条 ==================== */
export interface YdProgressProps {
  /** 进度百分比，0-100 */
  percentage?: number
  status?: ControlStatus
  showText?: boolean
  /** 轨道高度（px） */
  strokeWidth?: number
  color?: string
}

/** 进度条无对外事件 */
export type YdProgressEmits = Record<string, never>

/* ==================== 倒计时 ==================== */
export interface YdCountdownProps {
  /** 倒计时总秒数 */
  seconds?: number
  autoStart?: boolean
  format?: 'HH:mm:ss' | 'mm:ss'
}

export interface YdCountdownEmits {
  (e: 'change', remaining: number): void
  (e: 'finish'): void
}

/** 倒计时实例方法 */
export interface YdCountdownExpose {
  start: () => void
  pause: () => void
  reset: () => void
}

/* ==================== 标签 ==================== */
export interface YdTagProps {
  text?: string
  type?: ControlStatus
  size?: ControlSize
  closable?: boolean
  round?: boolean
}

export interface YdTagEmits {
  (e: 'close', event: MouseEvent): void
}

/* ==================== 对话框 ==================== */
export interface YdDialogProps {
  visible?: boolean
  title?: string
  width?: number
  closable?: boolean
  maskClosable?: boolean
  showFooter?: boolean
  confirmText?: string
  cancelText?: string
  loading?: boolean
}

export interface YdDialogEmits {
  (e: 'update:visible', value: boolean): void
  (e: 'confirm'): void
  (e: 'cancel'): void
  (e: 'open'): void
  (e: 'close'): void
}

/* ==================== 加载状态 ==================== */
export interface YdLoadingProps {
  loading?: boolean
  text?: string
  size?: ControlSize
  /** 全屏遮罩 */
  fullscreen?: boolean
}

/** 加载状态无对外事件 */
export type YdLoadingEmits = Record<string, never>

/* ==================== 步骤条 ==================== */
export type StepStatus = 'wait' | 'process' | 'finish' | 'error'

export interface StepItem {
  title: string
  description?: string
  status?: StepStatus
}

export interface YdStepsProps {
  /** 当前步骤下标，从 0 开始 */
  active?: number
  steps?: StepItem[]
  status?: StepStatus
  direction?: Direction
  clickable?: boolean
}

export interface YdStepsEmits {
  (e: 'change', index: number): void
}

/* ==================== Timeline ==================== */
export interface TimelineItem {
  title: string
  content?: string
  time?: string
  type?: ControlStatus
}

export interface YdTimelineProps {
  items?: TimelineItem[]
  /** 末尾追加进行中节点 */
  pending?: boolean
  direction?: Direction
}

export interface YdTimelineEmits {
  (e: 'itemClick', item: TimelineItem, index: number): void
}

/* ==================== 空状态 ==================== */
export interface YdEmptyProps {
  description?: string
  size?: ControlSize
}

/** 空状态无对外事件 */
export type YdEmptyEmits = Record<string, never>

/* ==================== 滑块 ==================== */
export interface YdSliderProps {
  modelValue?: number
  min?: number
  max?: number
  step?: number
  disabled?: boolean
  showTooltip?: boolean
}

export interface YdSliderEmits {
  (e: 'update:modelValue', value: number): void
  (e: 'change', value: number): void
}

/* ==================== InputTag ==================== */
export interface YdInputTagProps {
  modelValue?: string[]
  placeholder?: string
  maxCount?: number
  maxlength?: number
  disabled?: boolean
  /** 允许重复标签 */
  allowDuplicate?: boolean
}

export interface YdInputTagEmits {
  (e: 'update:modelValue', value: string[]): void
  (e: 'change', value: string[]): void
  (e: 'add', value: string): void
  (e: 'remove', value: string, index: number): void
}
