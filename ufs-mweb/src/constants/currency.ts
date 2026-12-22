// ============================================================
// 国际通用货币常量 + 徽章元数据
// 用途：AmountInput 右侧币种徽章，AmountInput / SingleFieldRenderer 共用
// 与字典 INTERNATIONAL_CURRENCY 保持一致；此处为前端兜底，字典接口不可用也能渲染
// ============================================================

export interface CurrencyMeta {
  code: string
  label: string
  /** 完整符号（tooltip / 展示用）：¥、$、JP¥、Fr ... */
  symbol: string
  /** 徽章文字（1~2 字符）：¥、$、JP、Fr ... */
  iconText: string
  /** 徽章主色（十六进制，纯色背景用） */
  color: string
}

export const DEFAULT_CURRENCY = 'CNY'

export const CURRENCY_META: Record<string, CurrencyMeta> = {
  CNY: { code: 'CNY', label: '人民币', symbol: '¥', iconText: '¥', color: '#dc2626' },
  USD: { code: 'USD', label: '美元', symbol: '$', iconText: '$', color: '#059669' },
  EUR: { code: 'EUR', label: '欧元', symbol: '€', iconText: '€', color: '#2563eb' },
  GBP: { code: 'GBP', label: '英镑', symbol: '£', iconText: '£', color: '#7c3aed' },
  JPY: { code: 'JPY', label: '日元', symbol: 'JP¥', iconText: 'JP', color: '#dc2626' },
  CHF: { code: 'CHF', label: '法郎', symbol: 'Fr', iconText: 'Fr', color: '#0891b2' },
  RUB: { code: 'RUB', label: '卢布', symbol: '₽', iconText: '₽', color: '#ea580c' },
}

export function getCurrencyMeta(code?: string | null): CurrencyMeta {
  const key = (code ?? '').toUpperCase()
  return CURRENCY_META[key] ?? CURRENCY_META[DEFAULT_CURRENCY]!
}
