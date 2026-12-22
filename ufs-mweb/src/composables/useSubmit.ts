// [新增] 契约要求 · 共享防重复提交（跨模块）
// ============================================================
// composables/useSubmit.ts
// 来源：FRONTEND_SPEC v1.2.3 §2.4
// ============================================================

import { ref, readonly } from 'vue'
import { useMessage } from '@/composables/useMessage'

export function useSubmit() {
  const submitting = ref(false)
  const { error: toastError } = useMessage()

  async function withSubmit<R>(fn: () => Promise<R>): Promise<R | undefined> {
    if (submitting.value) return
    submitting.value = true
    try {
      return await fn()
    } catch (e) {
      const err = e as Error
      toastError(err.message || '操作失败')
      return undefined
    } finally {
      submitting.value = false
    }
  }

  return { submitting: readonly(submitting), withSubmit }
}
