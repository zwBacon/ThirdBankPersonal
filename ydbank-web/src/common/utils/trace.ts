/** traceId / 幂等键生成工具。 */

/**
 * 生成 32 位无连字符随机串，用于写操作幂等键。
 * 浏览器环境优先使用 crypto.randomUUID。
 */
export function uuid(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID().replace(/-/g, '')
  }
  const timestamp = Date.now().toString(16).padStart(12, '0')
  const random = Math.random().toString(16).slice(2).padEnd(20, '0')
  return `${timestamp}${random}`.slice(0, 32)
}

/** 生成写操作幂等键，同一次提交必须复用同一个键。 */
export function createIdempotentKey(): string {
  return uuid()
}
