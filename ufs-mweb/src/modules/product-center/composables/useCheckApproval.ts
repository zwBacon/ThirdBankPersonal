// [新增] 契约要求
// ============================================================
// modules/product-center/composables/useCheckApproval.ts
// 来源：API_CONTRACT v1.0.3 §4.2（POST /products/{id}/check-approval）
// 用途：P3 提交前判断字段变更是否需要审批
// 语义：
//   - required=true  → 需走审批流（flowCode 为推荐审批流）
//   - required=false → 可直接提交
//   - 后端未实现时，前端保守默认 required=true（保险起见走审批）
// ============================================================

import { ref, unref, type ComputedRef, type Ref } from 'vue'
import { productApi } from '@/modules/product-center/api/product-center'
import type { CheckApprovalResp } from '@/modules/product-center/types/product'
import type { AppError } from '@/types/api'

type MaybeRef<T> = T | Ref<T> | ComputedRef<T>

export function useCheckApproval(productId: MaybeRef<string>) {
  const result = ref<CheckApprovalResp>({ required: true })
  const loading = ref(false)
  const error = ref<AppError | null>(null)

  async function check(fields: string[]): Promise<CheckApprovalResp> {
    const id = unref(productId)
    if (!id || !fields.length) {
      result.value = { required: true }
      return result.value
    }
    loading.value = true
    error.value = null
    try {
      const res = await productApi.checkApproval(id, { fields })
      result.value = res.data ?? { required: true }
      return result.value
    } catch (e) {
      error.value = e as AppError
      // 后端异常时保守走审批，避免绕过合规
      result.value = { required: true, reasons: ['审批判断接口异常，默认按需审批处理'] }
      return result.value
    } finally {
      loading.value = false
    }
  }

  return { result, loading, error, check }
}
