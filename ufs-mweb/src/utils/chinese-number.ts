/**
 * 金额转中文大写：986440.76 → 玖拾捌万陆仟肆佰肆拾元柒角陆分
 * - 输入支持 string | number
 * - 保留 2 位小数（角分）
 * - 0 值返回「零元整」
 * - 整数部分为 0 时省略「元」，如 0.76 → 柒角陆分
 */
export function toChineseAmount(value: string | number): string {
  if (value == null || value === '') return ''

  const num = typeof value === 'string' ? parseFloat(value) : value
  if (!Number.isFinite(num)) return ''

  // 负数处理（金额场景基本不会出现，简单加前缀）
  const negative = num < 0
  const abs = Math.abs(num)

  if (abs === 0) return '零元整'
  if (abs >= 1e12) return '（金额过大）'

  const digits = ['零', '壹', '贰', '叁', '肆', '伍', '陆', '柒', '捌', '玖']
  const units = ['', '拾', '佰', '仟']
  const bigUnits = ['', '万', '亿', '万亿']

  const fixed = abs.toFixed(2)
  const fixedParts = fixed.split('.')
  const intPart = fixedParts[0] ?? '0'
  const decPart = fixedParts[1] ?? '00'
  const intNum = parseInt(intPart, 10)

  // === 整数部分 ===
  let intStr = ''
  if (intNum === 0) {
    intStr = ''
  } else {
    let temp = intNum
    let groupIdx = 0
    while (temp > 0) {
      const group = temp % 10000
      let groupStr = ''
      let g = group
      let unitIdx = 0
      let hasZeroInside = false

      while (g > 0) {
        const d = g % 10
        if (d === 0) {
          if (groupStr && !hasZeroInside) {
            groupStr = '零' + groupStr
            hasZeroInside = true
          }
        } else {
          groupStr = (digits[d] ?? '') + (units[unitIdx] ?? '') + groupStr
          hasZeroInside = false
        }
        g = Math.floor(g / 10)
        unitIdx++
      }

      if (groupStr) {
        intStr = groupStr + bigUnits[groupIdx] + intStr
      } else if (intStr && !intStr.startsWith('零')) {
        intStr = '零' + intStr
      }

      temp = Math.floor(temp / 10000)
      groupIdx++
    }
    // 清理多余零
    intStr = intStr.replace(/零+/g, '零').replace(/零$/, '')
  }

  // === 小数部分 ===
  const jiaoStr = decPart[0] ?? '0'
  const fenStr = decPart[1] ?? '0'
  const jiao = parseInt(jiaoStr, 10)
  const fen = parseInt(fenStr, 10)
  let decStr = ''

  if (jiao > 0) {
    decStr += digits[jiao] + '角'
    if (fen > 0) decStr += digits[fen] + '分'
  } else if (fen > 0) {
    // 角为 0 但分有值：有整数部分时加「零」
    if (intStr) decStr += '零'
    decStr += digits[fen] + '分'
  }

  // === 拼接 ===
  let result = ''
  if (intStr) result += intStr + '元'
  if (decStr) result += decStr
  if (!decStr) result += '整'

  return (negative ? '负' : '') + result
}
