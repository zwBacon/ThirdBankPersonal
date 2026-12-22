// ============================================================
// composables/useDict.ts · 共享字典 hook（跨模块）
// 契约：《产品中心改造最终清单》§2.4
//   字典唯一来源：POST /v2/dicts/batch（微任务合并批量）
//   theme 来自字典项 item_extra.theme，缺省 'default'
// 变更（第 1 轮）：
//   ① ensure 从「按类型单请求」改为「队列 + 批量」
//   ② 新增 themeOf / groupLabelOf / preloadDicts
//   ③ 删除一切本地枚举兜底：接口失败仅置空 + 告警
// ============================================================

import { computed, reactive, ref, watch, type Ref } from 'vue'
import { v2Api } from '@/modules/product-center/api/v2'
import type { AppError } from '@/types/api'
import type { DictItem } from '@/modules/product-center/types/dict'

interface DictState {
  items: DictItem[]
  loading: boolean
  error: AppError | null
  loaded: boolean
}

const states = reactive<Record<string, DictState>>({})

/** 待批量拉取的 type_code */
const pending = new Set<string>()
let flushing: Promise<void> | null = null

function stateOf(code: string): DictState {
  if (!states[code]) {
    states[code] = { items: [], loading: false, error: null, loaded: false }
  }
  return states[code]
}

/** 把 /v2 返回项映射为 DictItem（value/label/theme/group 等） */
function toDictItem(raw: {
  value: string
  label: string
  theme?: string
  sortOrder?: number
  parentCode?: string
  groupCode?: string
  groupLabel?: string
  extra?: Record<string, unknown> | null
}): DictItem {
  const extra = raw.extra ?? { theme: raw.theme }
  return {
    code: raw.value,
    value: raw.value,
    label: raw.label,
    extra,
    parentCode: raw.parentCode,
    groupCode: raw.groupCode,
    groupLabel: raw.groupLabel,
    theme: raw.theme ?? (extra?.theme as string | undefined) ?? 'default',
    sortOrder: raw.sortOrder == null ? undefined : String(raw.sortOrder),
  }
}

async function fetchCodes(codes: string[]): Promise<void> {
  codes.forEach((code) => {
    const s = stateOf(code)
    s.loading = true
    s.error = null
  })

  try {
    const res = await v2Api.dictBatch(codes)
    const types = res.data?.types ?? {}

    codes.forEach((code) => {
      const s = stateOf(code)
      const group = types[code]
      if (!group) {
        console.warn('[useDict] /v2/dicts/batch 未返回字典类型：', code)
        s.items = []
      } else {
        s.items = (group.items ?? []).map(toDictItem)
      }
      s.loaded = true
      s.loading = false
    })
  } catch (e) {
    console.warn('[useDict] /v2/dicts/batch 失败，字典置空（不做本地枚举兜底）', codes, e)
    codes.forEach((code) => {
      const s = stateOf(code)
      s.error = e as AppError
      s.items = []
      s.loading = false
    })
  }
}

/** 队列合并：同一微任务内的所有 ensure 一次请求 */
async function runFlush(): Promise<void> {
  while (pending.size) {
    const codes = Array.from(pending)
    pending.clear()
    await fetchCodes(codes)
  }
}

function schedule(code: string): Promise<void> {
  pending.add(code)
  if (!flushing) {
    flushing = runFlush().finally(() => {
      flushing = null
    })
  }
  return flushing
}

async function ensure(dictCode: string): Promise<void> {
  if (!dictCode) return
  const s = stateOf(dictCode)
  if (s.loaded || s.loading) return
  s.loading = true
  return schedule(dictCode)
}

/** 预加载：一次批量取多个 type_code（页面级调用） */
export function preloadDicts(dictCodes: string[]): Promise<void> {
  const missing = dictCodes.filter((c) => c && !stateOf(c).loaded && !stateOf(c).loading)
  if (!missing.length) return Promise.resolve()
  missing.forEach((c) => {
    const s = stateOf(c)
    s.loading = true
  })
  missing.forEach((c) => pending.add(c))
  if (!flushing) {
    flushing = runFlush().finally(() => {
      flushing = null
    })
  }
  return flushing
}

/** 主动失效（字典维护页保存后调用） */
export function invalidateDict(dictCode?: string) {
  if (dictCode) {
    delete states[dictCode]
    return
  }
  Object.keys(states).forEach((k) => delete states[k])
}

/**
 * 按 dictCode + value/code 查 label
 * - 模块级工具函数，不依赖 hook，模板里可直接调用
 * - 内部读 reactive 的 states，字典异步加载完成后视图自动更新
 * - 字典未加载 / 无该 code：回退原值，不报错
 */
export function labelOfByDict(dictCode: string | undefined | null, value?: string | null): string {
  if (value == null || value === '') return value == null ? '' : String(value)
  if (!dictCode) return String(value)

  const s = states[dictCode]
  if (!s || !s.items.length) return String(value)

  const hit = s.items.find((i) => i.value === value || i.code === value)
  return hit ? hit.label : String(value)
}

export function useDict(dictCode: string | Ref<string> | Readonly<Ref<string>>) {
  const codeRef = typeof dictCode === 'string' ? ref(dictCode) : dictCode

  watch(
    codeRef,
    (v) => {
      if (v) void ensure(v)
    },
    { immediate: true },
  )

  const items = computed<DictItem[]>(() => states[codeRef.value]?.items ?? [])
  const loading = computed<boolean>(() => states[codeRef.value]?.loading ?? false)
  const error = computed<AppError | null>(() => states[codeRef.value]?.error ?? null)

  function find(value?: string | null): DictItem | undefined {
    if (value == null || value === '') return undefined
    return items.value.find((i) => i.value === value || i.code === value)
  }

  function labelOf(value?: string | null): string {
    const hit = find(value)
    return hit ? hit.label : value == null || value === '' ? '' : String(value)
  }

  /** 颜色主题：来自字典 item_extra.theme，缺省 'default'（不写本地映射表） */
  function themeOf(value?: string | null): string {
    const hit = find(value)
    return hit?.theme ?? 'default'
  }

  function groupLabelOf(value?: string | null): string {
    const hit = find(value)
    return hit?.groupLabel ?? hit?.groupCode ?? ''
  }

  function extraOf(value?: string | null): Record<string, unknown> | null {
    const hit = find(value)
    return hit?.extra ?? null
  }

  function reload() {
    invalidateDict(codeRef.value)
    return ensure(codeRef.value)
  }

  return { items, loading, error, labelOf, themeOf, groupLabelOf, extraOf, reload }
}
