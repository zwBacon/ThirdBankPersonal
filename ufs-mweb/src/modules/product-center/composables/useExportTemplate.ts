// [新增] 契约要求
// ============================================================
// modules/product-center/composables/useExportTemplate.ts
// 来源：API_CONTRACT v1.0.3 §4.6（GET /products/export-template）
// 用途：P4 产品详情页「导出」按钮的列选择弹窗
// ============================================================

import { ref, unref, watch, type ComputedRef, type Ref } from 'vue'
import { productApi } from '@/modules/product-center/api/product-center'
import type { AppError } from '@/types/api'

type MaybeRef<T> = T | Ref<T> | ComputedRef<T>

export interface ExportColumn {
  fieldCode: string
  fieldLabel: string
  order: number
}

export function useExportTemplate(productType: MaybeRef<string>) {
  const columns = ref<ExportColumn[]>([])
  const loading = ref(false)
  const error = ref<AppError | null>(null)
  const loaded = ref(false)

  async function load() {
    const pt = unref(productType)
    if (!pt) {
      columns.value = []
      return
    }
    loading.value = true
    error.value = null
    try {
      const res = await productApi.exportTemplate(pt)
      const list = res.data?.columns ?? []
      // 按 order 升序排序
      columns.value = [...list].sort((a, b) => a.order - b.order)
      loaded.value = true
    } catch (e) {
      error.value = e as AppError
      columns.value = []
    } finally {
      loading.value = false
    }
  }

  watch(
    () => unref(productType),
    () => void load(),
    { immediate: true },
  )

  return { columns, loading, error, loaded, reload: load }
}
