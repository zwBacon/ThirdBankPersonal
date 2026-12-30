/**
 * 展示格式化工具：仅做展示层转换，不改变接口返回值。
 */

/** LocalDateTime → yyyy-MM-dd HH:mm:ss；空值展示占位符 */
export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 19)
}

/** 状态码 → 展示文案 */
export function statusText(status: string | null | undefined): string {
  if (status === 'ENABLED') return '启用'
  if (status === 'DISABLED') return '停用'
  return status ?? '—'
}

/** 是否启用状态 */
export function isEnabled(status: string | null | undefined): boolean {
  return status === 'ENABLED'
}

/** 日期 → yyyy-MM-dd */
export function formatDate(date: Date): string {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}
