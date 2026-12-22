import { ref, reactive } from 'vue'
import type { Ref } from 'vue'
import type { AppError, PageResult } from '@/types/api'
import { DEFAULT_PAGE_SIZE } from '@/utils/constants'

export interface UseTableOptions<T, Q extends object> {
  initialQuery: Q
  fetcher: (params: Q & { pageNum: number; pageSize: number }) => Promise<PageResult<T>>
}

/**
 * 列表页标准逻辑（分页 / 搜索 / 重置 / loading / error / 防重复提交）
 *
 * 使用示例：
 *   const { rows, total, loading, error, query, load, search, reset } = useTable({
 *     initialQuery: { productName: '' },
 *     fetcher: (q) => productApi.page(q),
 *   })
 */
export function useTable<T extends { id: string }, Q extends object>(opts: UseTableOptions<T, Q>) {
  const rows = ref<T[]>([]) as Ref<T[]>
  const total = ref(0)
  const pageNum = ref(1)
  const pageSize = ref(DEFAULT_PAGE_SIZE)
  const loading = ref(false)
  const error = ref<AppError | null>(null)
  const submitting = ref(false)

  const query = reactive({ ...opts.initialQuery }) as Q
  const initialSnapshot = { ...opts.initialQuery } as Q

  async function load() {
    if (loading.value) return
    loading.value = true
    error.value = null
    try {
      const res = await opts.fetcher({
        ...(query as object),
        pageNum:
          Number.isFinite(Number(pageNum.value)) && Number(pageNum.value) > 0
            ? Number(pageNum.value)
            : 1,
        pageSize:
          Number.isFinite(Number(pageSize.value)) && Number(pageSize.value) > 0
            ? Number(pageSize.value)
            : DEFAULT_PAGE_SIZE,
      } as Q & { pageNum: number; pageSize: number })
      rows.value = res.records
      total.value = Number(res.total)
      const respPageNum = Number(res.pageNum)
      if (Number.isFinite(respPageNum) && respPageNum > 0 && respPageNum !== pageNum.value) {
        pageNum.value = respPageNum
      }
      const respPageSize = Number(res.pageSize)
      if (Number.isFinite(respPageSize) && respPageSize > 0 && respPageSize !== pageSize.value) {
        pageSize.value = respPageSize
      }
    } catch (e) {
      error.value = e as AppError
      rows.value = []
      total.value = 0
    } finally {
      loading.value = false
    }
  }

  function search() {
    pageNum.value = 1
    load()
  }

  function reset() {
    Object.assign(query, initialSnapshot)
    pageNum.value = 1
    load()
  }

  function changePage(p: number) {
    pageNum.value = p
    load()
  }

  function changePageSize(s: number) {
    pageSize.value = s
    pageNum.value = 1
    load()
  }

  /** 防重复提交包装：内部用 submitting 兜底 */
  async function withSubmit<R>(fn: () => Promise<R>): Promise<R | undefined> {
    if (submitting.value) return
    submitting.value = true
    try {
      return await fn()
    } finally {
      submitting.value = false
    }
  }

  load()

  return {
    rows,
    total,
    pageNum,
    pageSize,
    loading,
    error,
    submitting,
    query,
    load,
    search,
    reset,
    changePage,
    changePageSize,
    withSubmit,
  }
}
