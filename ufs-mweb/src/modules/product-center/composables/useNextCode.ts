// [新增] 契约要求
// ============================================================
// modules/product-center/composables/useNextCode.ts
// 来源：API_CONTRACT v1.0.3 §4.5（GET /products/next-code）
// 语义（v2.6）：
//   - reserve=true  → 后端预占该编码（Redis 预占，产品创建成功后由后端释放）
//     前端必须将该 code 作为 productCode 传给 POST /products
//     **一次新建会话只预占一次**：切换产品类型 / 返回上一步都复用同一个编码
//   - reserve=false → 纯预览，提交时后端重新校验唯一性
// ============================================================

import { computed, ref, unref, type ComputedRef, type Ref } from 'vue'
import { productApi } from '@/modules/product-center/api/product-center'
import type { AppError } from '@/types/api'

type MaybeRef<T> = T | Ref<T> | ComputedRef<T>

export interface NextCodeState {
  code: string
  reserved: boolean
  expireAt?: string
  aliveTimes?: number
}

export type NextCodeErrorCategory = 'expired' | 'busy' | 'duplicate' | 'unknown'

export interface NextCodeErrorInfo {
  code: string
  category: NextCodeErrorCategory
  message: string
  recoverable: boolean
}

export function useNextCode(productType: MaybeRef<string>, autoReserve = false) {
  const state = ref<NextCodeState>({
    code: '',
    reserved: false,
    expireAt: undefined,
    aliveTimes: undefined,
  })
  const loading = ref(false)
  const error = ref<AppError | null>(null)

  /** 剩余有效时间（秒）；仅 reserved=true 时有值 */
  const remainSeconds = computed<number | null>(() => {
    if (!state.value.reserved || !state.value.expireAt) return null
    const ts = Date.parse(state.value.expireAt)
    if (Number.isNaN(ts)) return null
    const diff = Math.floor((ts - Date.now()) / 1000)
    return diff > 0 ? diff : 0
  })

  /**
   * 预占编码（**一次新建会话只预占一次**）。
   *
   * <p>已有可用预占时直接复用：切换产品类型 / 返回上一步 / 修改字段都不会重新申请，
   * 避免一次新建消耗多个当日序列、把当天编码池耗尽。</p>
   *
   * @param force 仅在预占确认失效（P24002 / P01002）时显式强制换号
   */
  async function reserve(force = false) {
    const pt = unref(productType)
    if (!pt) return
    if (!force && state.value.code && state.value.reserved) return
    loading.value = true
    error.value = null
    try {
      const res = await productApi.nextCode(pt, true)
      state.value = {
        code: res.data?.code ?? '',
        reserved: res.data?.reserved ?? true,
        expireAt: res.data?.expireAt,
        aliveTimes: res.data?.aliveTimes,
      }
    } catch (e) {
      error.value = e as AppError
      state.value = { code: '', reserved: false, expireAt: undefined, aliveTimes: undefined }
    } finally {
      loading.value = false
    }
  }

  async function preview() {
    const pt = unref(productType)
    if (!pt) return
    loading.value = true
    error.value = null
    try {
      const res = await productApi.nextCode(pt, false)
      state.value = {
        code: res.data?.code ?? '',
        reserved: false,
        expireAt: undefined,
        aliveTimes: undefined,
      }
    } catch (e) {
      error.value = e as AppError
      state.value = { code: '', reserved: false, expireAt: undefined, aliveTimes: undefined }
    } finally {
      loading.value = false
    }
  }

  /** 重置本地状态（用户取消创建时调用；服务端预占会自然过期） */
  function reset() {
    state.value = { code: '', reserved: false, expireAt: undefined, aliveTimes: undefined }
  }

  /** 错误分类：让上层能按 category 决定交互 */
  const errorInfo = computed<NextCodeErrorInfo | null>(() => {
    const e = error.value
    if (!e) return null
    const code = (e as { code?: string }).code ?? ''
    if (code === 'P24002') {
      return { code, category: 'expired', message: '编码预占已过期', recoverable: true }
    }
    if (code === 'P24001') {
      return { code, category: 'busy', message: '编码生成繁忙', recoverable: true }
    }
    if (code === 'P01002') {
      return { code, category: 'duplicate', message: '编码冲突', recoverable: true }
    }
    return {
      code,
      category: 'unknown',
      message: (e as { message?: string }).message ?? '编码生成失败',
      recoverable: false,
    }
  })

  /**
   * 自动恢复：仅对可恢复错误（expired / busy / duplicate）重新预占。
   * 返回是否已成功拿到新编码。
   */
  async function autoRecover(): Promise<boolean> {
    if (!errorInfo.value?.recoverable) return false
    await reserve()
    return !!state.value.code
  }

  return {
    code: computed(() => state.value.code),
    reserved: computed(() => state.value.reserved),
    expireAt: computed(() => state.value.expireAt),
    aliveTimes: computed(() => state.value.aliveTimes),
    remainSeconds,
    loading,
    error,
    reserve: autoReserve ? reserve : preview,
    preview,
    reserveExplicit: reserve,
    /** 强制换号（仅在预占失效时使用） */
    forceReserve: () => reserve(true),
    reset,
    errorInfo,
    autoRecover,
  }
}
