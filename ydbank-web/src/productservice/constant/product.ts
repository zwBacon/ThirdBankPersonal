/**
 * 产品中心常量与展示转换（《产品中心》11.2-11.10、《附录 B》）。
 * 状态与动作语义由后端返回的编码驱动，前端只做文案映射，不做业务判定。
 */
import type { SelectOption } from '@/common/components'

/** 产品状态展示文案：草稿 → 申报待审 → 申报通过 → 发行补充中 → 发行待审 → 发行通过 → 已上架 → 已下架 → 到期 */
export const PRODUCT_STATUS_OPTIONS: SelectOption[] = [
  { label: '草稿', value: 'DRAFT' },
  { label: '申报待审', value: 'DECLARE_PENDING' },
  { label: '申报通过', value: 'DECLARE_APPROVED' },
  { label: '发行补充中', value: 'ISSUE_FILLING' },
  { label: '发行待审', value: 'ISSUE_PENDING' },
  { label: '发行通过', value: 'ISSUE_APPROVED' },
  { label: '已上架', value: 'ON_SHELF' },
  { label: '已下架', value: 'OFF_SHELF' },
  { label: '到期', value: 'EXPIRED' },
  { label: '变更审批中', value: 'CHANGING' },
  { label: '待审批', value: 'PENDING_APPROVAL' },
]

/** 产品状态 → 文案 */
export function productStatusText(status: string | null | undefined): string {
  if (!status) return '—'
  return PRODUCT_STATUS_OPTIONS.find((option) => option.value === status)?.label ?? status
}

/** 产品状态 → 标签语义 */
export function productStatusType(status: string | null | undefined): 'default' | 'primary' | 'success' | 'warning' | 'danger' | 'info' {
  if (status === 'ON_SHELF') return 'success'
  if (status === 'OFF_SHELF' || status === 'EXPIRED') return 'default'
  if (status === 'DRAFT') return 'info'
  if (status === 'CHANGING') return 'warning'
  if (status === 'DECLARE_PENDING' || status === 'ISSUE_PENDING' || status === 'PENDING_APPROVAL') return 'warning'
  return 'primary'
}

/** 台账可执行动作文案，动作清单由后端按产品状态返回 */
export const PRODUCT_ACTION_LABELS: Record<string, string> = {
  EDIT: '续写草稿',
  ISSUE_FILL: '发行补充',
  FILE_MANAGE: '文件管理',
  SUBMIT_APPROVAL: '提交审批',
  SHELF: '上架',
  UNSHELF: '下架',
  CHANGE: '产品变更',
}

/** 字段数据类型选项 */
export const FIELD_DATA_TYPE_OPTIONS: SelectOption[] = [
  { label: '字符串', value: 'STRING' },
  { label: '数值', value: 'NUMBER' },
  { label: '金额', value: 'AMOUNT' },
  { label: '利率', value: 'RATE' },
  { label: '日期', value: 'DATE' },
  { label: '布尔', value: 'BOOLEAN' },
  { label: '字典', value: 'DICT' },
]

/** 字段阶段选项 */
export const FIELD_STAGE_OPTIONS: SelectOption[] = [
  { label: '申报', value: 'DECLARE' },
  { label: '发行', value: 'ISSUE' },
]

/** 字段数据类型 → 文案 */
export function dataTypeText(dataType: string | null | undefined): string {
  if (!dataType) return '—'
  return FIELD_DATA_TYPE_OPTIONS.find((option) => option.value === dataType)?.label ?? dataType
}

/** 存期单位选项 */
export const TERM_UNIT_OPTIONS: SelectOption[] = [
  { label: '天', value: 'DAY' },
  { label: '月', value: 'MONTH' },
  { label: '年', value: 'YEAR' },
]

/** 模板类型选项 */
export const DOC_TEMPLATE_TYPE_OPTIONS: SelectOption[] = [
  { label: '可生成', value: 'GENERATABLE' },
  { label: '固定文件', value: 'FIXED' },
]

/** 占位符取数来源选项 */
export const PLACEHOLDER_SOURCE_OPTIONS: SelectOption[] = [
  { label: '取数脚本字段', value: 'SCRIPT' },
  { label: '产品字段', value: 'FIELD' },
  { label: '常量', value: 'CONSTANT' },
]

/** 生成批次状态文案 */
export const GEN_BATCH_STATUS_LABELS: Record<string, string> = {
  PENDING: '待执行',
  RUNNING: '执行中',
  SUCCESS: '全部成功',
  PARTIAL: '部分成功',
  FAILED: '全部失败',
}

/** 生成批次是否已结束 */
export function isBatchFinished(status: string | null | undefined): boolean {
  return status === 'SUCCESS' || status === 'PARTIAL' || status === 'FAILED'
}

/** 变更状态文案 */
export const CHANGE_STATUS_LABELS: Record<string, string> = {
  DRAFT: '草稿',
  APPROVING: '审批中',
  EFFECTIVE: '已生效',
  REJECTED: '已拒绝',
}

/** 变更类型文案 */
export const CHANGE_TYPE_LABELS: Record<string, string> = {
  CREATE: '创建',
  DECLARE: '申报',
  ISSUE: '发行',
  CHANGE: '存续期变更',
  FORCE: '强制变更',
}

/** 渠道发布状态文案 */
export const PUBLISH_STATUS_LABELS: Record<string, string> = {
  UNPUBLISHED: '未发布',
  PUBLISHED: '已发布',
  OFFLINE: '已下线',
}

/** 上下架操作类型文案 */
export const SHELF_OPERATE_LABELS: Record<string, string> = {
  SHELF: '上架',
  UNSHELF: '下架',
  CHANNEL_PUBLISH: '渠道发布',
  CHANNEL_OFFLINE: '渠道下线',
}

/** 定时计划状态文案 */
export const SHELF_PLAN_STATUS_LABELS: Record<string, string> = {
  PENDING: '待执行',
  EXECUTED: '已执行',
  FAILED: '执行失败',
  CANCELED: '已取消',
}

/** 字典文案取值 */
export function labelOf(map: Record<string, string>, code: string | null | undefined): string {
  if (!code) return '—'
  return map[code] ?? code
}
