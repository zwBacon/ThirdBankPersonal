// ============================================================
// composables/useFieldRules.ts · 字段规则驱动
// 契约：《产品中心改造最终清单》§2.2 POST /v2/product-field-rules
//   前端只渲染，不计算：visible / required / readonly / options / validateRule
//   全部由后端按「产品类型 + 当前字段值」返回
// ============================================================

import { computed, ref, unref, watch, type ComputedRef, type Ref } from 'vue'
import { v2Api } from '@/modules/product-center/api/v2'
import type { AppError } from '@/types/api'
import type { CrossRule, FieldRule } from '@/modules/product-center/types/v2'

type MaybeRef<T> = T | Ref<T> | ComputedRef<T>

export interface UseFieldRulesOptions {
  /** 产品类型（目录映射后只读值） */
  productType: MaybeRef<string>
  /** 场景：CREATE / PARAM / TEMPLATE（契约字段，直接透传） */
  stage: MaybeRef<string>
  scene?: MaybeRef<string | undefined>
  catalogNodeId?: MaybeRef<string | undefined>
  /** 当前表单值（任意字段变更都会触发重算，前端不自己判断依赖关系） */
  contextValues: MaybeRef<Record<string, unknown>>
  /** 可选：只取部分字段规则 */
  fieldCodes?: MaybeRef<string[] | undefined>
  /** 是否立即请求 */
  immediate?: boolean
}

export function useFieldRules(opts: UseFieldRulesOptions) {
  const rulesByCode = ref<Record<string, FieldRule>>({})
  const crossRules = ref<CrossRule[]>([])
  const ruleVersion = ref('')
  const loading = ref(false)
  const error = ref<AppError | null>(null)

  let seq = 0
  let timer: ReturnType<typeof setTimeout> | null = null

  async function run() {
    const productType = unref(opts.productType)
    if (!productType) return

    const my = ++seq
    loading.value = true
    error.value = null
    try {
      const res = await v2Api.fieldRules({
        productType,
        catalogNodeId: unref(opts.catalogNodeId),
        stage: unref(opts.stage),
        scene: unref(opts.scene) ?? unref(opts.stage),
        contextValues: unref(opts.contextValues) ?? {},
        fieldCodes: unref(opts.fieldCodes),
      })

      if (my !== seq) return // 丢弃过期响应

      const map: Record<string, FieldRule> = {}
      for (const r of res.data?.rules ?? []) map[r.fieldCode] = r

      rulesByCode.value = map
      crossRules.value = res.data?.crossRules ?? []
      ruleVersion.value = res.data?.ruleVersion ?? ''
    } catch (e) {
      if (my === seq) {
        error.value = e as AppError
        rulesByCode.value = {}
        crossRules.value = []
      }
    } finally {
      if (my === seq) loading.value = false
    }
  }

  /** 上下文变更 → 防抖重算（显隐/必填只看接口结果） */
  function schedule(delay = 200) {
    if (timer) clearTimeout(timer)
    timer = setTimeout(() => void run(), delay)
  }

  watch(
    () => unref(opts.contextValues),
    () => schedule(200),
    { deep: true },
  )
  watch(
    () => [unref(opts.productType), unref(opts.stage)],
    () => schedule(0),
  )

  if (opts.immediate !== false) schedule(0)

  const ruleOf = (fieldCode: string) => rulesByCode.value[fieldCode]
  const isVisible = (fieldCode: string) => ruleOf(fieldCode)?.visible !== false
  const isRequired = (fieldCode: string) => ruleOf(fieldCode)?.required === true
  const isReadonly = (fieldCode: string) => ruleOf(fieldCode)?.readonly === true
  const optionsOf = (fieldCode: string) => ruleOf(fieldCode)?.options ?? null

  const visibleCount = computed(
    () => Object.values(rulesByCode.value).filter((r) => r.visible !== false).length,
  )

  return {
    rulesByCode,
    crossRules,
    ruleVersion,
    loading,
    error,
    visibleCount,
    ruleOf,
    isVisible,
    isRequired,
    isReadonly,
    optionsOf,
    reload: run,
    schedule,
  }
}
