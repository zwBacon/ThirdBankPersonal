// ============================================================
// modules/product-center/composables/useProductState.ts
// 契约：《产品中心改造最终清单》§2.1
//   GET  /v2/products/{id}/state          → 单产品六维状态 + allowedActions
//   POST /v2/products/state-batch         → 台账批量（≤200/批）
// 原则：前端不判断状态，只消费 allowedActions / blockingReasons
// ============================================================

import { computed, ref, unref, watch, type ComputedRef, type Ref } from 'vue'
import { v2Api } from '@/modules/product-center/api/v2'
import type { AppError } from '@/types/api'
import type {
  AllowedAction,
  BlockingReason,
  ProductState,
  ProductStateLite,
} from '@/modules/product-center/types/v2'

type MaybeRef<T> = T | Ref<T> | ComputedRef<T>

export interface UseProductStateOptions {
  withIssue?: 1
  withChannel?: 1
  withQuota?: 1
}

export function useProductState(
  productId: MaybeRef<string>,
  opts: UseProductStateOptions = {},
) {
  const state = ref<ProductState | null>(null)
  const loading = ref(false)
  const error = ref<AppError | null>(null)

  async function load() {
    const id = unref(productId)
    if (!id) {
      state.value = null
      return
    }
    loading.value = true
    error.value = null
    try {
      const res = await v2Api.state(id, opts)
      state.value = res.data ?? null
    } catch (e) {
      error.value = e as AppError
      state.value = null
    } finally {
      loading.value = false
    }
  }

  const actions = computed<AllowedAction[]>(() => state.value?.allowedActions ?? [])
  /** 只渲染 enabled 的动作（禁用态也保留，用于展示阻断原因） */
  const enabledActions = computed<AllowedAction[]>(() => actions.value.filter((a) => a.enabled))
  const blockingReasons = computed<BlockingReason[]>(() => state.value?.blockingReasons ?? [])

  function hasAction(code: string): boolean {
    return enabledActions.value.some((a) => a.code === code)
  }

  watch(
    () => unref(productId),
    () => void load(),
    { immediate: true },
  )

  return { state, actions, enabledActions, blockingReasons, hasAction, loading, error, reload: load }
}

const BATCH_LIMIT = 200

/**
 * 台账批量状态：一次请求覆盖整页，禁止逐行请求。
 * 状态接口返回 Map<productId, ProductStateLite>。
 */
export function useProductStateBatch() {
  const map = ref<Record<string, ProductStateLite>>({})
  const loading = ref(false)
  const error = ref<AppError | null>(null)

  async function load(ids: string[], opts?: { withIssue?: 1; withChannel?: 1 }) {
    const valid = Array.from(new Set(ids.filter(Boolean)))
    if (!valid.length) {
      map.value = {}
      return
    }

    const chunks: string[][] = []
    for (let i = 0; i < valid.length; i += BATCH_LIMIT) chunks.push(valid.slice(i, i + BATCH_LIMIT))

    loading.value = true
    error.value = null
    try {
      const results = await Promise.all(chunks.map((c) => v2Api.stateBatch(c, opts)))
      const next: Record<string, ProductStateLite> = {}
      results.forEach((r) => Object.assign(next, r.data ?? {}))
      map.value = next
    } catch (e) {
      error.value = e as AppError
      map.value = {}
    } finally {
      loading.value = false
    }
  }

  function get(id: string): ProductStateLite | undefined {
    return map.value[id]
  }

  return { map, loading, error, load, get }
}
