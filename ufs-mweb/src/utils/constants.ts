/* ==================== 1. 产品域 ==================== */
// 第 2 轮下线：LIFECYCLE_STAGE / APPROVAL_STATUS / CHANNEL_STATUS 及全部中文 Label 映射
// 状态取值与中文文案一律来自接口：GET /v2/products/{id}/state + POST /v2/dicts/batch
// 本文件只保留与状态语义无关、且多模块共用的业务枚举

export const PRODUCT_TYPE = {
  FIXED_DEPOSIT: 'FIXED_DEPOSIT',
  CURRENT_DEPOSIT: 'CURRENT_DEPOSIT',
  LARGE_CERTIFICATE: 'LARGE_CERTIFICATE',
  STRUCTURED_DEPOSIT: 'STRUCTURED_DEPOSIT',
  CALL_DEPOSIT: 'CALL_DEPOSIT',
  AGREEMENT_DEPOSIT: 'AGREEMENT_DEPOSIT', // 🆕 Q4 裁决
} as const
export type ProductType = (typeof PRODUCT_TYPE)[keyof typeof PRODUCT_TYPE]

export const RISK_LEVEL = { R1: 'R1', R2: 'R2', R3: 'R3', R4: 'R4', R5: 'R5' } as const
export type RiskLevel = (typeof RISK_LEVEL)[keyof typeof RISK_LEVEL]

export const RATE_TYPE = { FIXED: 'FIXED', FLOAT: 'FLOAT', TIER: 'TIER' } as const
export type RateType = (typeof RATE_TYPE)[keyof typeof RATE_TYPE]

/* ==================== 2. 发行域 ==================== */

export const COMPLIANCE_STATUS = { PENDING: 'PENDING', PASS: 'PASS', FAIL: 'FAIL' } as const
export type ComplianceStatus = (typeof COMPLIANCE_STATUS)[keyof typeof COMPLIANCE_STATUS]

export const ISSUE_MODE = { PUBLIC: 'PUBLIC', PRIVATE: 'PRIVATE' } as const
export type IssueMode = (typeof ISSUE_MODE)[keyof typeof ISSUE_MODE]

export const ISSUE_TARGET = {
  ALL: 'ALL',
  INDIVIDUAL: 'INDIVIDUAL',
  CORPORATE: 'CORPORATE',
} as const
export type IssueTarget = (typeof ISSUE_TARGET)[keyof typeof ISSUE_TARGET]

/* ==================== 3. 变更域 ==================== */

export const CHANGE_LEVEL = { NORMAL: 'NORMAL', IMPORTANT: 'IMPORTANT', URGENT: 'URGENT' } as const
export type ChangeLevel = (typeof CHANGE_LEVEL)[keyof typeof CHANGE_LEVEL]

/* ==================== 4. 上下架 ==================== */
// 上下架动作码、下架原因、执行状态均已下线，改由 state.allowedActions 与字典下发

/* ==================== 5. 到期域 ==================== */

export const EXPIRE_LEVEL = { URGENT: 'URGENT', IMPORTANT: 'IMPORTANT', NORMAL: 'NORMAL' } as const
export type ExpireLevel = (typeof EXPIRE_LEVEL)[keyof typeof EXPIRE_LEVEL]
export const EXPIRE_LEVEL_LABEL: Record<ExpireLevel, string> = {
  URGENT: '紧急',
  IMPORTANT: '重要',
  NORMAL: '普通',
}

export const SEND_STATUS = { SUCCESS: 'SUCCESS', PARTIAL: 'PARTIAL', FAILED: 'FAILED' } as const
export type SendStatus = (typeof SEND_STATUS)[keyof typeof SEND_STATUS]

/* ==================== 6. 持有 / 客户 ==================== */

export const HOLDING_STATUS = {
  HOLDING: 'HOLDING',
  MATURED: 'MATURED',
  REDEEMED: 'REDEEMED',
} as const
export type HoldingStatus = (typeof HOLDING_STATUS)[keyof typeof HOLDING_STATUS]

export const CUSTOMER_TYPE = { INDIVIDUAL: 'INDIVIDUAL', CORPORATE: 'CORPORATE' } as const
export type CustomerType = (typeof CUSTOMER_TYPE)[keyof typeof CUSTOMER_TYPE]
export const CUSTOMER_TYPE_LABEL: Record<CustomerType, string> = {
  INDIVIDUAL: '个人',
  CORPORATE: '企业',
}

export const CUSTOMER_LEVEL = {
  ALL: 'ALL',
  RETAIL: 'RETAIL',
  VIP: 'VIP',
  PRIVATE: 'PRIVATE',
  CORPORATE: 'CORPORATE',
} as const
export type CustomerLevel = (typeof CUSTOMER_LEVEL)[keyof typeof CUSTOMER_LEVEL]

/* ==================== 7. 渠道 / 额度 ==================== */

export const CHANNEL_TYPE = { ONLINE: 'ONLINE', OFFLINE: 'OFFLINE' } as const
export type ChannelType = (typeof CHANNEL_TYPE)[keyof typeof CHANNEL_TYPE]
export const CHANNEL_TYPE_LABEL: Record<ChannelType, string> = {
  ONLINE: '线上',
  OFFLINE: '线下',
}

export const QUOTA_ALLOC_TYPE = { CHANNEL: 'CHANNEL', BRANCH: 'BRANCH' } as const
export type QuotaAllocType = (typeof QUOTA_ALLOC_TYPE)[keyof typeof QUOTA_ALLOC_TYPE]

/* ==================== 8. 配置域 ==================== */

export const BOOL_FLAG = { TRUE: 'TRUE', FALSE: 'FALSE' } as const
export type BoolFlag = (typeof BOOL_FLAG)[keyof typeof BOOL_FLAG]

export const CURRENCY = { CNY: 'CNY', USD: 'USD', EUR: 'EUR', HKD: 'HKD' } as const
export type Currency = (typeof CURRENCY)[keyof typeof CURRENCY]

export const TERM_TYPE = { FIXED: 'FIXED', CURRENT: 'CURRENT', FLEXIBLE: 'FLEXIBLE' } as const
export type TermType = (typeof TERM_TYPE)[keyof typeof TERM_TYPE]

export const TERM_UNIT = {
  DAY: 'DAY',
  WEEK: 'WEEK',
  MONTH: 'MONTH',
  YEAR: 'YEAR',
  D: 'D',
  M: 'M',
  Y: 'Y',
} as const
export type TermUnit = (typeof TERM_UNIT)[keyof typeof TERM_UNIT]

/* ==================== 9. 利率计算 ==================== */

export const INTEREST_CALC_MODE = {
  SIMPLE: 'SIMPLE',
  COMPOUND: 'COMPOUND',
  DAILY: 'DAILY',
  ACT_360: 'ACT_360',
  ACT_365: 'ACT_365',
  ACT_ACT: 'ACT_ACT',
} as const
export type InterestCalcMode = (typeof INTEREST_CALC_MODE)[keyof typeof INTEREST_CALC_MODE]

export const INTEREST_PAY_FREQ = {
  MATURITY: 'MATURITY',
  MONTHLY: 'MONTHLY',
  QUARTERLY: 'QUARTERLY',
  SEMI_ANNUAL: 'SEMI_ANNUAL',
  ANNUAL: 'ANNUAL',
} as const
export type InterestPayFreq = (typeof INTEREST_PAY_FREQ)[keyof typeof INTEREST_PAY_FREQ]

export const EARLY_WITHDRAW_PENALTY = {
  CURRENT_RATE: 'CURRENT_RATE',
  FIXED_RATE: 'FIXED_RATE',
  NO_INTEREST: 'NO_INTEREST',
} as const
export type EarlyWithdrawPenalty =
  (typeof EARLY_WITHDRAW_PENALTY)[keyof typeof EARLY_WITHDRAW_PENALTY]

/* ==================== 10. 到期处理 / 续作 ==================== */

export const MATURITY_PROCESS = {
  AUTO_REDEEM: 'AUTO_REDEEM',
  AUTO_RENEW: 'AUTO_RENEW',
  MANUAL: 'MANUAL',
} as const
export type MaturityProcess = (typeof MATURITY_PROCESS)[keyof typeof MATURITY_PROCESS]

export const VALUE_DATE_RULE = {
  T_PLUS_0: 'T+0',
  T_PLUS_1: 'T+1',
  NEXT_MONTH: 'NEXT_MONTH',
} as const
export type ValueDateRule = (typeof VALUE_DATE_RULE)[keyof typeof VALUE_DATE_RULE]

export const RENEW_RATE_TYPE = { SAME: 'SAME', CURRENT: 'CURRENT', CUSTOM: 'CUSTOM' } as const
export type RenewRateType = (typeof RENEW_RATE_TYPE)[keyof typeof RENEW_RATE_TYPE]

export const RENEW_TYPE = { MANUAL: 'MANUAL', AUTO: 'AUTO' } as const
export type RenewType = (typeof RENEW_TYPE)[keyof typeof RENEW_TYPE]

export const RENEW_STATUS = {
  SUCCESS: 'SUCCESS',
  FAILED: 'FAILED',
  CANCELLED: 'CANCELLED',
} as const
export type RenewStatus = (typeof RENEW_STATUS)[keyof typeof RENEW_STATUS]

/* ==================== 11. 费用 ==================== */

export const FEE_CATEGORY = {
  ACCOUNT: 'ACCOUNT',
  TRANSACTION: 'TRANSACTION',
  PENALTY: 'PENALTY',
} as const
export type FeeCategory = (typeof FEE_CATEGORY)[keyof typeof FEE_CATEGORY]

export const FEE_MODE = { FIXED: 'FIXED', PERCENT: 'PERCENT' } as const
export type FeeMode = (typeof FEE_MODE)[keyof typeof FEE_MODE]

/* ==================== 12. 审批 ==================== */
// 第 2 轮下线：APPROVAL_BIZ_TYPE / APPROVAL_NODE_CODE(+LABEL) / APPROVAL_TASK_STATUS / APPROVAL_INSTANCE_STATUS
// 4 类审批类型、节点、状态一律来自字典 APPROVAL_TYPE / APPROVAL_STATUS 与 GET /v2/approvals/instances/{id}/context

export const OPERATOR_ROLE = {
  ADMIN: 'ADMIN',
  PRODUCT_MANAGER: 'PRODUCT_MANAGER',
  RISK_MANAGER: 'RISK_MANAGER',
  COMPLIANCE_MANAGER: 'COMPLIANCE_MANAGER',
} as const
export type OperatorRole = (typeof OPERATOR_ROLE)[keyof typeof OPERATOR_ROLE]

export const RISK_LEVEL_BIZ = { LOW: 'LOW', MEDIUM: 'MEDIUM', HIGH: 'HIGH' } as const
export type RiskLevelBiz = (typeof RISK_LEVEL_BIZ)[keyof typeof RISK_LEVEL_BIZ]

/* ==================== 13. 提醒 ==================== */

export const REMINDER_TARGET = {
  CUSTOMER: 'CUSTOMER',
  MANAGER: 'MANAGER',
  OPERATOR: 'OPERATOR',
} as const
export type ReminderTarget = (typeof REMINDER_TARGET)[keyof typeof REMINDER_TARGET]

export const REMINDER_FREQ = { ONCE: 'ONCE', DAILY: 'DAILY', WEEKLY: 'WEEKLY' } as const
export type ReminderFreq = (typeof REMINDER_FREQ)[keyof typeof REMINDER_FREQ]

export const REMINDER_CHANNEL = {
  SMS: 'SMS',
  APP_PUSH: 'APP_PUSH',
  PHONE: 'PHONE',
  EMAIL: 'EMAIL',
  WECHAT: 'WECHAT',
} as const
export type ReminderChannel = (typeof REMINDER_CHANNEL)[keyof typeof REMINDER_CHANNEL]

/* ==================== 14. 报表 ==================== */

export const TREND_TYPE = { UP: 'UP', DOWN: 'DOWN' } as const
export type TrendType = (typeof TREND_TYPE)[keyof typeof TREND_TYPE]

/* ==================== 15. 审计 ==================== */

export const SOURCE_CHANNEL = { PC: 'PC', APP: 'APP', SYSTEM: 'SYSTEM' } as const
export type SourceChannel = (typeof SOURCE_CHANNEL)[keyof typeof SOURCE_CHANNEL]

export const OPERATION_TYPE = {
  CREATE: 'CREATE',
  UPDATE: 'UPDATE',
  DELETE: 'DELETE',
  ON_SHELF: 'ON_SHELF',
  OFF_SHELF: 'OFF_SHELF',
  RATE_CHANGE: 'RATE_CHANGE',
  QUOTA_ADJUST: 'QUOTA_ADJUST',
  EXPORT: 'EXPORT',
} as const
export type OperationType = (typeof OPERATION_TYPE)[keyof typeof OPERATION_TYPE]

/* ==================== 16. 附件 ==================== */

export const ATTACHMENT_TYPE = {
  IMAGE: 'IMAGE',
  DOC: 'DOC',
  PDF: 'PDF',
  CONTRACT: 'CONTRACT',
  PROSPECTUS: 'PROSPECTUS',
} as const
export type AttachmentType = (typeof ATTACHMENT_TYPE)[keyof typeof ATTACHMENT_TYPE]

/* ==================== 17. 字典键 ==================== */

export const DICT_KEYS = {
  PRODUCT_TYPE: 'PRODUCT_TYPE',
  LIFECYCLE_STAGE: 'LIFECYCLE_STAGE',
  APPROVAL_STATUS: 'APPROVAL_STATUS',
  GLOBAL_LISTING_STATUS: 'GLOBAL_LISTING_STATUS',
  SALES_STATUS: 'SALES_STATUS',
  CHANNEL_PUBLISH_STATUS: 'CHANNEL_PUBLISH_STATUS',
  BUSINESS_LINE: 'BUSINESS_LINE',
  PRODUCT_CATEGORY: 'PRODUCT_CATEGORY',
  DOC_TYPE: 'DOC_TYPE',
  DISCLOSURE_TYPE: 'DISCLOSURE_TYPE',
  EVALUATION_CONCLUSION: 'EVALUATION_CONCLUSION',
  APPROVAL_TYPE: 'APPROVAL_TYPE',
  CHANGE_TYPE: 'CHANGE_TYPE',
  RISK_LEVEL: 'RISK_LEVEL',
  RATE_TYPE: 'RATE_TYPE',
  TERM_UNIT: 'TERM_UNIT',
  CHANNEL_TYPE: 'CHANNEL_TYPE',
  ISSUE_LIFECYCLE_STATUS: 'ISSUE_LIFECYCLE_STATUS',
  SALE_MODE: 'SALE_MODE',
  EXPIRE_LEVEL: 'EXPIRE_LEVEL',
  CHANGE_STATUS: 'CHANGE_STATUS',
  CHANGE_LEVEL: 'CHANGE_LEVEL',
  PARAM_VERSION_STATUS: 'PARAM_VERSION_STATUS',
  COMPLETENESS_STATUS: 'COMPLETENESS_STATUS',
  ATTACHMENT_GEN_STATUS: 'ATTACHMENT_GEN_STATUS',
  ATTACHMENT_RULE_SOURCE: 'ATTACHMENT_RULE_SOURCE',
  FILE_SOURCE_MODE: 'FILE_SOURCE_MODE',
  DEFAULT_VALUE_SOURCE: 'DEFAULT_VALUE_SOURCE',
  QUOTA_CHANGE_TYPE: 'QUOTA_CHANGE_TYPE',
  UNSHELF_REASON: 'UNSHELF_REASON',
  EXECUTE_STATUS: 'EXECUTE_STATUS',
} as const
export type DictKey = (typeof DICT_KEYS)[keyof typeof DICT_KEYS]

/* ==================== 18. 路由 ==================== */

export const ROUTE_NAMES = {
  DASHBOARD: 'dashboard',
  PRODUCT_BOARD: 'product-board',
  PRODUCT_AVAILABLE: 'product-available',
  PRODUCT_LIST: 'product-list',
  PRODUCT_CREATE: 'product-create',
  PRODUCT_DETAIL: 'product-detail',
  PRODUCT_CORRECTION: 'product-correction',
  PRODUCT_TEMPLATE: 'product-template',
  PRODUCT_CATALOG: 'product-catalog',
  PRODUCT_PARAM: 'product-param',
  PRODUCT_DOC_TEMPLATE: 'product-doc-template',
  PRODUCT_SALE_FILE: 'product-sale-file',
  PRODUCT_RATE: 'product-rate',
  PRODUCT_FEE: 'product-fee',
  PRODUCT_ISSUE: 'product-issue',
  PRODUCT_QUOTA: 'product-quota',
  PRODUCT_CHANNEL: 'product-channel',
  PRODUCT_SHELF: 'product-shelf',
  PRODUCT_APPROVAL: 'product-approval',
  PRODUCT_EXPIRE_WARN: 'product-expire-warn',
  PRODUCT_RENEW: 'product-renew',
  PRODUCT_EXPIRE_REMIND: 'product-expire-remind',
  PRODUCT_SALES: 'product-sales',
  PRODUCT_PROFIT: 'product-profit',
  PRODUCT_HOLDING: 'product-holding',
  PRODUCT_EVALUATION: 'product-evaluation',
  PRODUCT_CHANGE: 'product-change',
  PRODUCT_DISCLOSURE: 'product-disclosure',
  PRODUCT_AUDIT: 'product-audit',
  FORBIDDEN: 'forbidden',
  NOT_FOUND: 'not-found',
  LOGIN: 'login',
} as const
export type RouteName = (typeof ROUTE_NAMES)[keyof typeof ROUTE_NAMES]

/* ==================== 19. 权限 ==================== */

export const PERMISSIONS = {
  PRODUCT_BOARD_VIEW: 'product:board:view',
  PRODUCT_LIST_VIEW: 'product:list:view',
  PRODUCT_CREATE_VIEW: 'product:create:view',
  PRODUCT_DETAIL_VIEW: 'product:detail:view',
  PRODUCT_TEMPLATE_VIEW: 'product:template:view',
  PRODUCT_PARAM_VIEW: 'product:param:view',
  PRODUCT_RATE_VIEW: 'product:rate:view',
  PRODUCT_FEE_VIEW: 'product:fee:view',
  PRODUCT_ISSUE_VIEW: 'product:issue:view',
  PRODUCT_QUOTA_VIEW: 'product:quota:view',
  PRODUCT_CHANNEL_VIEW: 'product:channel:view',
  PRODUCT_SHELF_VIEW: 'product:shelf:view',
  PRODUCT_APPROVAL_VIEW: 'product:approval:view',
  PRODUCT_CATALOG_VIEW: 'product:catalog:view',
  PRODUCT_DOC_TEMPLATE_VIEW: 'product:doctemplate:view',
  PRODUCT_SALE_FILE_VIEW: 'product:sale-file:view',
  PRODUCT_AVAILABLE_VIEW: 'product:available:view',
  PRODUCT_DISCLOSURE_VIEW: 'product:disclosure:view',
  PRODUCT_EVALUATION_VIEW: 'product:evaluation:view',
  PRODUCT_EXPIRE_VIEW: 'product:expire:view',
  PRODUCT_RENEW_VIEW: 'product:renew:view',
  PRODUCT_REMIND_VIEW: 'product:remind:view',
  PRODUCT_SALES_VIEW: 'product:sales:view',
  PRODUCT_PROFIT_VIEW: 'product:profit:view',
  PRODUCT_HOLDING_VIEW: 'product:holding:view',
  PRODUCT_CHANGE_VIEW: 'product:change:view',
  PRODUCT_AUDIT_VIEW: 'product:audit:view',
  PRODUCT_VIEW_CROSS_ORG: 'product:view:cross-org', // 🆕 跨机构查询
  PRODUCT_VIEW_SENSITIVE: 'product:view:sensitive', // 🆕 敏感字段明文
} as const
export type Permission = (typeof PERMISSIONS)[keyof typeof PERMISSIONS]

/* ==================== 20. 提示文案 ==================== */

export const MESSAGES = {
  SAVE_SUCCESS: '保存成功',
  SAVE_FAILED: '保存失败',
  CREATE_SUCCESS: '创建成功',
  UPDATE_SUCCESS: '更新成功',
  DELETE_SUCCESS: '删除成功',
  OPERATION_SUCCESS: '操作成功',
  OPERATION_FAILED: '操作失败',
  LOADING: '加载中…',
  NO_DATA: '暂无数据',
  LOAD_FAILED: '加载失败',
  RETRY: '重试',
  DELETE_CONFIRM: (name: string) => `确认删除「${name}」？`,

  REQUIRED_NAME: '请输入产品名称',
  REQUIRED_TYPE: '请选择产品类型',
  REQUIRED_SUMMARY: '请填写产品简介',
  MIN_AMOUNT_INVALID: '起存金额必须大于 0',
  TERM_INVALID: '期限必须大于 0',
  MAX_AMOUNT_LESS_THAN_MIN: '最高限额不能小于起存金额',
  RATE_INVALID: '请填写有效利率',
  TIER_REQUIRED: '请至少添加一档阶梯利率',
  ISSUE_AMOUNT_INVALID: '发行规模必须大于 0',
  ISSUE_DATE_REQUIRED: '请填写发行起止日期',
  ISSUE_DATE_INVALID: '结束日期必须晚于开始日期',
  CHANNEL_REQUIRED: '请至少选择一个销售渠道',

  CAPTCHA_REQUIRED: '请输入验证码',
  CAPTCHA_INVALID: '验证码错误，请重新输入',
  LOGIN_FAILED: '用户名或密码错误，请重新输入',
  LOGIN_SUCCESS: '登录成功',

  EXECUTE_CONFIRM: '确认启动发行？',
  CANCEL_REASON_REQUIRED: '请输入取消原因',
  COPY_SUCCESS: (id: string) => `复制成功，新产品ID：${id}`,
  EXPORT_SUCCESS: (name: string) => `导出成功：${name}`,
  BATCH_EXECUTE_CONFIRM: (count: number) => `确认批量执行 ${count} 个任务？`,

  COMING_SOON: '该模块正在规划中，敬请期待',
} as const

/* ==================== 21. 数值阈值 ==================== */

export const HTTP_TIMEOUT_MS = 30_000
export const IAM_TIMEOUT_MS = 15_000
export const UPLOAD_MAX_SIZE_MB = 10
export const RATE_DECIMALS = 4
export const AMOUNT_DECIMALS = 2
export const PERCENT_DECIMALS = 2
export const DEFAULT_QUOTA_WARN_THRESHOLD = 20
export const MAX_PAGE_SIZE = 500
export const COUNT_UP_DURATION_MS = 900
export const MESSAGE_DEFAULT_DURATION_MS = 3000
export const MESSAGE_LEAVE_DURATION_MS = 300
export const CAPTCHA_LENGTH = 4
export const CAPTCHA_CHARS = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
export const PASSWORD_MIN_LENGTH = 6
export const PASSWORD_STRONG_LENGTH = 10
export const LOGIN_MAX_RETRY = 5
export const LOGIN_LOCK_MINUTES = 30
export const TABLE_MIN_COLUMN_WIDTH = 80

/* ==================== 22. 存储 / 请求 / 分页 ==================== */

export const TOKEN_KEY = 'aurum_token'
export const TRACE_ID_HEADER = 'X-Trace-Id'
export const PAGE_SIZE_OPTIONS = [10, 20, 50, 100] as const
export const DEFAULT_PAGE_SIZE = 10

/* ==================== 23. 状态码字面量（v1.2.1 B2 新增） ==================== */
/**
 * code 字段值域只有 '200' / '500'。
 * P 前缀业务码 / G 前缀网关码只出现在 errorCode 字段。
 *
 * 成功响应：{ code: '200', success: true, data: {...} }
 * 业务失败：{ code: '200', success: false, errorCode: 'P1001', errorMessage: '...' }
 * 系统失败：{ code: '500', success: false, errorCode: 'P5001', errorMessage: '...' }
 * 网关失败：{ code: '500', success: false, errorCode: 'G0002', errorMessage: '...' }
 */
export const ERROR_CODE = {
  SUCCESS: '200',
  SERVER_ERROR: '500',
} as const
export type ErrorCodeValue = (typeof ERROR_CODE)[keyof typeof ERROR_CODE]

// ============ 4. ACTION_TYPE（🆕 状态机动作） ============
export const ACTION_TYPE = {
  EDIT: 'EDIT',
  DELETE: 'DELETE',
  COPY: 'COPY',
  SUBMIT: 'SUBMIT',
  WITHDRAW: 'WITHDRAW',
  REVIEW: 'REVIEW',
  ISSUE: 'ISSUE',
  ON_SHELF: 'ON_SHELF',
  OFF_SHELF: 'OFF_SHELF',
  ACTIVATE: 'ACTIVATE',
  DEACTIVATE: 'DEACTIVATE',
  SAVE_AS_TEMPLATE: 'SAVE_AS_TEMPLATE',
  EXPORT: 'EXPORT',
} as const
export type ActionType = (typeof ACTION_TYPE)[keyof typeof ACTION_TYPE]
export const ACTION_TYPE_LABEL: Record<ActionType, string> = {
  EDIT: '编辑',
  DELETE: '删除',
  COPY: '复制',
  SUBMIT: '提交审批',
  WITHDRAW: '撤回',
  REVIEW: '审核',
  ISSUE: '发起发行',
  ON_SHELF: '上架',
  OFF_SHELF: '下架',
  ACTIVATE: '启用',
  DEACTIVATE: '停用',
  SAVE_AS_TEMPLATE: '存为模板',
  EXPORT: '导出',
}

// ============ 5. FIELD_TYPE（🆕 17 种） ============
export const FIELD_TYPE = {
  TEXT: 'text',
  TEXTAREA: 'textarea',
  AMOUNT: 'amount',
  RATE: 'rate',
  PERCENT: 'percent',
  INTEGER: 'integer',
  DATE: 'date',
  DATETIME: 'datetime',
  SELECT: 'select',
  MULTI_SELECT: 'multiSelect',
  RADIO: 'radio',
  SWITCH: 'switch',
  READONLY: 'readonly',
  ARRAY: 'array',
  FILE: 'file',
  IMAGE: 'image',
  RICHTEXT: 'richtext',
} as const
export type FieldTypeKey = (typeof FIELD_TYPE)[keyof typeof FIELD_TYPE]

// ============ 6. COND_OP（🆕 9 种） ============
export const COND_OP = {
  EQ: 'eq',
  NE: 'ne',
  IN: 'in',
  NOT_IN: 'notIn',
  TRUTHY: 'truthy',
  FALSY: 'falsy',
  GT: 'gt',
  LT: 'lt',
  CONTAINS: 'contains',
} as const
export type CondOpKey = (typeof COND_OP)[keyof typeof COND_OP]
