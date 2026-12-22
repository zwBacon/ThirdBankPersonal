/**
 * 全局消息提示工具
 *
 * - 模块级单例状态：所有调用共享同一份消息队列
 * - 提供全局单例 `message`，也提供 Composition API 钩子 `useMessage`
 * - loading 状态默认不自动关闭，需手动调用返回句柄的 close()
 * - `fromError(err)` 用于业务层 catch AppError 后统一展示
 */

import { readonly, ref } from 'vue'
import type { AppError } from '@/types/api'

export type MessageType = 'success' | 'error' | 'warning' | 'info' | 'loading'

export interface MessageOptions {
  duration?: number
  closable?: boolean
  onClose?: () => void
}

export interface MessageHandle {
  close: () => void
}

export interface MessageItem {
  id: number
  type: MessageType
  content: string
  duration: number
  closable: boolean
  onClose?: () => void
  closing: boolean
}

const DEFAULT_DURATION = 3000
/** 离场动画时长（毫秒），与 MessageContainer 的 CSS 过渡保持一致 */
const LEAVE_DURATION = 300

const messages = ref<MessageItem[]>([])
let seed = 0

function nextId(): number {
  seed += 1
  return seed
}

function remove(id: number): void {
  const idx = messages.value.findIndex((m) => m.id === id)
  if (idx < 0) return
  const item = messages.value[idx]
  if (!item || item.closing) return

  item.closing = true
  window.setTimeout(() => {
    const i = messages.value.findIndex((m) => m.id === id)
    if (i >= 0) {
      const [removed] = messages.value.splice(i, 1)
      removed?.onClose?.()
    }
  }, LEAVE_DURATION)
}

function add(type: MessageType, content: string, options: MessageOptions = {}): MessageHandle {
  const duration = options.duration ?? (type === 'loading' ? 0 : DEFAULT_DURATION)
  const item: MessageItem = {
    id: nextId(),
    type,
    content,
    duration,
    closable: options.closable ?? false,
    onClose: options.onClose,
    closing: false,
  }

  messages.value.push(item)

  if (duration > 0) {
    window.setTimeout(() => remove(item.id), duration)
  }

  return { close: () => remove(item.id) }
}

function clear(): void {
  messages.value = []
}

export function useMessage() {
  return {
    messages: readonly(messages),
    success: (content: string, options?: MessageOptions) => add('success', content, options),
    error: (content: string, options?: MessageOptions) => add('error', content, options),
    warning: (content: string, options?: MessageOptions) => add('warning', content, options),
    info: (content: string, options?: MessageOptions) => add('info', content, options),
    loading: (content: string, options?: MessageOptions) => add('loading', content, options),
    /** 从 AppError 统一展示（含 traceId） */
    fromError: (err: AppError, options?: MessageOptions) => {
      const text = err.traceId ? `${err.message}（TraceId: ${err.traceId}）` : err.message
      return add('error', text, options)
    },
    remove,
    clear,
  }
}

/** 全局单例，可在非 setup 上下文中使用 */
export const message = useMessage()

export type MessageApi = ReturnType<typeof useMessage>
