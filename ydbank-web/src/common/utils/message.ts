/**
 * 全局消息提示（提示框）。
 *
 * - 模块级单例队列，任意位置可调用 `message.success(...)`
 * - 由 MessageContainer 统一渲染，挂载在 App.vue
 * - 错误提示统一附带 traceId，便于与后端日志对齐
 */
import { readonly, ref } from 'vue'

export type MessageType = 'success' | 'error' | 'warning' | 'info' | 'loading'

export interface MessageOptions {
  /** 停留时长（毫秒），0 表示不自动关闭 */
  duration?: number
  /** 是否显示关闭按钮 */
  closable?: boolean
  /** 关闭回调 */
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
  closing: boolean
  onClose?: () => void
}

const DEFAULT_DURATION = 3000

/** 离场动画时长，与 MessageContainer 的 CSS 过渡保持一致 */
const LEAVE_DURATION = 200

const messages = ref<MessageItem[]>([])
let seed = 0

function nextId(): number {
  seed += 1
  return seed
}

function remove(id: number): void {
  const index = messages.value.findIndex((item) => item.id === id)
  if (index < 0) return
  const item = messages.value[index]
  if (item.closing) return

  item.closing = true
  window.setTimeout(() => {
    const current = messages.value.findIndex((entry) => entry.id === id)
    if (current >= 0) {
      const [removed] = messages.value.splice(current, 1)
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
    closing: false,
    onClose: options.onClose,
  }

  messages.value.push(item)

  if (duration > 0) {
    window.setTimeout(() => remove(item.id), duration)
  }

  return { close: () => remove(item.id) }
}

export function useMessage() {
  return {
    messages: readonly(messages),
    success: (content: string, options?: MessageOptions) => add('success', content, options),
    error: (content: string, options?: MessageOptions) => add('error', content, options),
    warning: (content: string, options?: MessageOptions) => add('warning', content, options),
    info: (content: string, options?: MessageOptions) => add('info', content, options),
    loading: (content: string, options?: MessageOptions) => add('loading', content, options),
    remove,
    clear: () => {
      messages.value = []
    },
  }
}

/** 全局单例，可在非 setup 上下文中使用 */
export const message = useMessage()

export type MessageApi = ReturnType<typeof useMessage>
