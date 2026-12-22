/**
 * 旧接口布尔字段统一归一化
 * 背景：/v1 接口用 'TRUE' / 'FALSE' 字符串表达布尔，/v2 接口返回 boolean。
 * 页面里直接 `value ? '是' : '否'` 会把 'FALSE' 判成真，故在此统一处理。
 */

export function isTrue(v: unknown): boolean {
  return v === true || v === 'TRUE'
}

/** 深度归一化：把 'TRUE' / 'FALSE' 字符串转成 boolean，其它值原样返回 */
export function normalizeFlags<T>(input: T): T {
  if (Array.isArray(input)) {
    return input.map((i) => normalizeFlags(i)) as unknown as T
  }
  if (input && typeof input === 'object') {
    const out: Record<string, unknown> = {}
    for (const [k, v] of Object.entries(input as Record<string, unknown>)) {
      out[k] = v === 'TRUE' ? true : v === 'FALSE' ? false : normalizeFlags(v)
    }
    return out as T
  }
  return input
}
