import { ref, readonly } from 'vue'
import { dashboardApi } from '@/modules/product-center/api/product-center'
import type { DashboardOverview } from '@/modules/product-center/types'
import type { AppError } from '@/types/api'

/** 默认空数据（保证视图渲染不崩溃） */
const defaultOverview: DashboardOverview = {
  kpis: {
    totalCount: '0',
    onSaleCount: '0',
    pendingCount: '0',
    todayNewCount: '0',
    expiringCount: '0',
    avgRate: '0.0000',
  },
  statusDistribution: [],
  categoryDistribution: [],
  trend: [],
  expireWarnings: [],
  recentActivities: [],
  salesRank: [],
}

/**
 * 产品看板数据
 * - data 始终有值（默认空结构）
 * - error 供 ErrorState 渲染
 */
export function useDashboard() {
  const data = ref<DashboardOverview>(defaultOverview)
  const loading = ref(false)
  const error = ref<AppError | null>(null)

  const params = ref({
    trendMonths: '8',
    expireTopN: '4',
    activityTopN: '5',
    salesTopN: '5',
  })

  async function load() {
    loading.value = true
    error.value = null
    try {
      const res = await dashboardApi.overview(params.value)
      data.value = res.data || { ...defaultOverview }
    } catch (e) {
      error.value = e as AppError
      data.value = { ...defaultOverview }
    } finally {
      loading.value = false
    }
  }

  load()

  return {
    data: readonly(data),
    loading: readonly(loading),
    error: readonly(error),
    params,
    reload: load,
  }
}
