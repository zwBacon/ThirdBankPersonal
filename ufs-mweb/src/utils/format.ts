/**
 * 格式化工具（金额 / 利率 / 百分比 / 时间 / 千分位 / KPI 动画）
 * 数据契约：后端所有金额、利率、时间为 string，前端格式化不改变原值
 */

/** 金额：`formatAmount('1234.5')` → `¥1,234.50` */
export function formatAmount(value: string | number | null | undefined, unit = '¥'): string {
  if (value === null || value === undefined || value === '') return '-'
  const n = typeof value === 'number' ? value : Number(value)
  if (Number.isNaN(n)) return String(value)
  return `${unit}${n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
}

/** 利率：`formatRate('2.85')` → `2.85%` */
export function formatRate(value: string | number | null | undefined): string {
  if (value === null || value === undefined || value === '') return '-'
  const n = typeof value === 'number' ? value : Number(value)
  if (Number.isNaN(n)) return String(value)
  return `${n.toFixed(2)}%`
}

/** 百分比：`formatPercent(0.95)` → `95.00%` */
export function formatPercent(value: string | number | null | undefined, digits = 2): string {
  if (value === null || value === undefined || value === '') return '-'
  const n = typeof value === 'number' ? value : Number(value)
  if (Number.isNaN(n)) return String(value)
  return `${(n * 100).toFixed(digits)}%`
}

/** 千分位（不加单位）：`formatNumber(12345.67)` → `12,345.67` */
export function formatNumber(value: string | number | null | undefined, digits = 0): string {
  if (value === null || value === undefined || value === '') return '-'
  const n = typeof value === 'number' ? value : Number(value)
  if (Number.isNaN(n)) return String(value)
  return n.toLocaleString('zh-CN', { minimumFractionDigits: digits, maximumFractionDigits: digits })
}

/**
 * 日期统一：
 * - `'20261001'` → `'2026-10-01'`
 * - `'2026-10-01 10:00:00'` → `'2026-10-01'`
 * - `'2026-10-01'` → `'2026-10-01'`
 */
export function formatDate(value: string | null | undefined): string {
  if (!value) return '-'
  const s = String(value).trim()
  if (/^\d{8}$/.test(s)) return `${s.slice(0, 4)}-${s.slice(4, 6)}-${s.slice(6, 8)}`
  if (/^\d{4}-\d{2}-\d{2}/.test(s)) return s.slice(0, 10)
  return s
}

/**
 * 日期时间：兼容后端 19 位 / 23 位
 * - 19 位：`'2026-10-01 10:00:00'` → 原样
 * - 23 位：`'2026-10-01 10:00:00:123'` → 去除毫秒尾巴
 * - 8 位：`'20261001'` → 走 formatDate 补全
 */
export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '-'
  const s = String(value).trim()
  // 23 位带毫秒 → 去毫秒
  const stripped = s.replace(/:\d{3}$/, '')
  // 19 位直接返回
  if (/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(stripped)) return stripped
  // 8 位日期兜底
  return formatDate(stripped)
}

/** 期限：`formatTerm('3', 'MONTH')` → `3 个月` */
export function formatTerm(
  value: string | number | null | undefined,
  unit: string | null | undefined,
): string {
  if (value === null || value === undefined || value === '') return '-'
  const map: Record<string, string> = {
    DAY: '天',
    WEEK: '周',
    MONTH: '个月',
    YEAR: '年',
    D: '天',
    M: '个月',
    Y: '年',
  }
  return `${value} ${map[unit || ''] ?? unit ?? ''}`.trim()
}

/** KPI 数字滚动动画 */
export interface CountUpOptions {
  duration?: number
  decimals?: number
  prefix?: string
  suffix?: string
}

export function countUp(el: HTMLElement, target: number, options: CountUpOptions = {}): void {
  const { duration = 900, decimals = 0, prefix = '', suffix = '' } = options
  let start: number | null = null
  const fmt = (v: number) =>
    v.toLocaleString('en-US', { minimumFractionDigits: decimals, maximumFractionDigits: decimals })

  function step(ts: number) {
    if (start === null) start = ts
    const p = Math.min(1, (ts - start) / duration)
    const e = 1 - Math.pow(1 - p, 3)
    el.textContent = prefix + fmt(target * e) + suffix
    if (p < 1) requestAnimationFrame(step)
  }
  requestAnimationFrame(step)
}
