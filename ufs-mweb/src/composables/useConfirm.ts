/**
 * 全局确认弹窗工具
 *
 * - 模块级单例状态：所有调用共享同一份弹窗
 * - 提供 Composition API 钩子 `useConfirm`，也提供全局单例 `confirm` / `alert`
 * - `confirm()` 返回 Promise<boolean>，可直接替换 window.confirm
 * - 支持 `onConfirm` 异步回调：执行期间确认按钮 loading，禁止关闭；抛错则弹窗保持打开
 */

import { reactive, readonly } from 'vue'

export type ConfirmType = 'confirm' | 'warning' | 'danger' | 'info' | 'success'

export interface ConfirmOptions {
  /** 标题，可选 */
  title?: string
  /** 正文，可选 */
  content?: string
  /** 语义类型，决定图标与确认按钮配色，默认 confirm（主色问号） */
  type?: ConfirmType
  /** 确认按钮文案，默认「确定」 */
  confirmText?: string
  /** 取消按钮文案，默认「取消」 */
  cancelText?: string
  /** 是否显示取消按钮，默认 true；alert 模式为 false */
  showCancel?: boolean
  /** 是否允许点遮罩关闭，默认 false（确认弹窗不应用遮罩误关） */
  closeOnMask?: boolean
  /**
   * 确认时的异步回调。
   * - 传入时：点确认 → loading → 完成才关闭并 resolve(true)；抛错不关闭、不 resolve，由业务侧 toastError
   * - 不传时：点确认立即关闭并 resolve(true)，业务侧拿到 true 后自行执行后续逻辑
   */
  onConfirm?: () => void | Promise<void>
}

interface ConfirmState {
  open: boolean
  title: string
  content: string
  type: ConfirmType
  confirmText: string
  cancelText: string
  showCancel: boolean
  closeOnMask: boolean
  loading: boolean
}

const state = reactive<ConfirmState>({
  open: false,
  title: '',
  content: '',
  type: 'confirm',
  confirmText: '确定',
  cancelText: '取消',
  showCancel: true,
  closeOnMask: false,
  loading: false,
})

let pendingResolve: ((value: boolean) => void) | null = null
let pendingOnConfirm: (() => void | Promise<void>) | null = null

function settle(value: boolean) {
  const resolve = pendingResolve
  pendingResolve = null
  pendingOnConfirm = null
  if (resolve) resolve(value)
}

function openConfirm(options: ConfirmOptions): Promise<boolean> {
  // loading 期间拒绝新请求，避免覆盖正在处理的弹窗
  if (state.loading) return Promise.resolve(false)

  // 上一次未决请求按取消处理，避免其 Promise 永久挂起
  if (pendingResolve) settle(false)

  state.title = options.title ?? ''
  state.content = options.content ?? ''
  state.type = options.type ?? 'confirm'
  state.confirmText = options.confirmText ?? '确定'
  state.cancelText = options.cancelText ?? '取消'
  state.showCancel = options.showCancel ?? true
  state.closeOnMask = options.closeOnMask ?? false
  state.loading = false
  pendingOnConfirm = options.onConfirm ?? null
  state.open = true

  return new Promise<boolean>((resolve) => {
    pendingResolve = resolve
  })
}

async function handleConfirm() {
  if (state.loading) return

  const onConfirm = pendingOnConfirm
  if (onConfirm) {
    try {
      state.loading = true
      await onConfirm()
      state.loading = false
    } catch {
      // 业务侧自行 toastError，弹窗保持打开以便重试或取消
      state.loading = false
      return
    }
  }

  state.open = false
  settle(true)
}

function handleCancel() {
  if (state.loading) return
  state.open = false
  settle(false)
}

/** 供 ConfirmDialog 监听 Modal 的 update:open（ESC / 遮罩 / 右上角关闭） */
function handleUpdateOpen(value: boolean) {
  if (value) {
    state.open = true
    return
  }
  if (state.loading) return
  state.open = false
  settle(false)
}

export function useConfirm() {
  return {
    state: readonly(state),
    confirm: openConfirm,
    alert: (options: Omit<ConfirmOptions, 'showCancel'>) =>
      openConfirm({ ...options, showCancel: false, type: options.type ?? 'info' }),
    // 仅供 ConfirmDialog 内部使用
    handleConfirm,
    handleCancel,
    handleUpdateOpen,
  }
}

/** 全局单例，可在非 setup 上下文中使用 */
export const confirm = openConfirm
export const alert = (options: Omit<ConfirmOptions, 'showCancel'>) =>
  openConfirm({ ...options, showCancel: false, type: options.type ?? 'info' })
