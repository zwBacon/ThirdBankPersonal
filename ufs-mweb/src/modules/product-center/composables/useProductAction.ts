// ============================================================
// modules/product-center/composables/useProductAction.ts
// 契约：《产品中心改造最终清单》§2.4 / §3
//   POST /v2/products/{id}/actions/{actionCode}
//   · 必传 expectedVersion + idempotencyKey
//   · P01100 → data.guardErrors[]（阻断原因，前端只渲染不拼文案）
//   · P01004 → 版本冲突，data 带最新 state，提示刷新重试
// 原则：动作只能由 allowedActions 触发；本 composable 不判断状态
// ============================================================

import { ref } from 'vue'
import { v2Api } from '@/modules/product-center/api/v2'
import { useMessage } from '@/composables/useMessage'
import type { AppError } from '@/types/api'
import type {
  ActionErrorData,
  ActionResponse,
  AllowedAction,
  GuardError,
} from '@/modules/product-center/types/v2'

export interface RunActionOptions {
  /** 乐观锁版本：默认由调用方传 state.version / actionsVersion */
  expectedVersion?: number
  /** 动作业务参数，见清单 §3 payload 关键字段 */
  params?: Record<string, unknown>
  /** 原因类动作（delist / suspend / initiate-correction 等） */
  reason?: string
  /** 自定义二次确认文案；不传时按 action.confirm 处理 */
  confirmText?: string
  /** 成功提示文案；不传时用 `${action.label}成功` */
  successText?: string
  /** 成功提示是否静默（批量场景逐个成功时不刷屏） */
  silent?: boolean
}

export interface RunActionResult {
  ok: boolean
  response?: ActionResponse
  errorCode?: string
}

/** 幂等键：同一次点击只生成一次，重试沿用（§2.2） */
function newIdempotencyKey(): string {
  const c = globalThis.crypto as Crypto | undefined
  if (c && typeof c.randomUUID === 'function') return c.randomUUID()
  return `act-${Date.now()}-${Math.random().toString(16).slice(2, 10)}`
}

export function useProductAction() {
  const submitting = ref(false)
  const guardErrors = ref<GuardError[]>([])
  const lastResponse = ref<ActionResponse | null>(null)
  const { success: toastSuccess, warning: toastWarning, error: toastError } = useMessage()

  function clearGuardErrors() {
    guardErrors.value = []
  }

  function fillGuardErrors(data: unknown) {
    const d = data as ActionErrorData | undefined
    guardErrors.value = d?.guardErrors ?? []
  }

  /** 原因必填的动作：未传 reason 时用原生输入补齐（保持最小实现） */
  function askReason(action: AllowedAction): string | null {
    const needReason = (action.requiredParams ?? []).includes('reason')
    if (!needReason) return ''
    const text = window.prompt(`请填写「${action.label}」原因`)
    return text && text.trim() ? text.trim() : null
  }

  /**
   * 执行动作。
   * @param productId 产品 ID
   * @param action    allowedActions 中的动作对象（enabled 必须为 true）
   */
  async function run(
    productId: string,
    action: AllowedAction,
    opts: RunActionOptions = {},
  ): Promise<RunActionResult> {
    if (submitting.value) return { ok: false }
    if (!action.enabled) {
      toastWarning(action.message || `${action.label}当前不可执行`)
      return { ok: false }
    }

    const reason = opts.reason ?? askReason(action)
    if (reason === null) return { ok: false }

    const needConfirm = opts.confirmText != null || action.confirm
    if (needConfirm) {
      const text = opts.confirmText ?? `确认执行「${action.label}」？`
      if (!window.confirm(text)) return { ok: false }
    }

    submitting.value = true
    clearGuardErrors()
    try {
      const res = await v2Api.action(productId, action.code, {
        expectedVersion: opts.expectedVersion,
        idempotencyKey: newIdempotencyKey(),
        params: opts.params ?? {},
        reason: reason || undefined,
      })
      lastResponse.value = res.data ?? null
      if (!opts.silent) {
        const extra = res.data?.replayed ? '（已重放，未重复执行）' : ''
        toastSuccess(opts.successText ?? `${action.label}成功${extra}`)
      }
      return { ok: true, response: res.data }
    } catch (e) {
      const err = e as AppError
      fillGuardErrors(err.data)
      // P01100 的提示文案由拦截器统一给出，这里只负责把 guardErrors 交给页面渲染
      if (err.code === 'P01004') {
        toastWarning('数据已被他人更新，已获取最新状态，请确认后重试')
      } else if (err.code === 'P01101' || err.code === 'P01102' || err.code === 'P01103') {
        toastWarning(err.message || '当前状态不允许该操作')
      } else if (err.code !== 'P01100') {
        toastError(err.message || '动作执行失败')
      }
      return { ok: false, errorCode: err.code }
    } finally {
      submitting.value = false
    }
  }

  /** 只有动作码、没有完整动作对象时的入口（如行内 @action 只回传 code） */
  async function runCode(
    productId: string,
    code: string,
    label: string,
    opts: RunActionOptions = {},
  ): Promise<RunActionResult> {
    return run(productId, { code, label, enabled: true }, opts)
  }

  return {
    submitting,
    guardErrors,
    lastResponse,
    run,
    runCode,
    clearGuardErrors,
  }
}
