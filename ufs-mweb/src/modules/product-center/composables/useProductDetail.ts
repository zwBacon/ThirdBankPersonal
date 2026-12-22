import { ref, readonly } from 'vue'
import {
  productApi,
  paramApi,
  rateApi,
  feeApi,
  lifecycleApi,
  versionApi,
} from '@/modules/product-center/api/product-center'
import type {
  ProductFullDetail,
  ProductParams,
  ProductRateDetail,
  ProductFeeConfig,
  LifecycleNode,
  ProductVersion,
} from '@/modules/product-center/types'
import type { AppError } from '@/types/api'

export type DetailTab = 'basic' | 'params' | 'pricing' | 'issue' | 'lifecycle' | 'versions'

/**
 * 产品详情聚合
 * - 主视图走 fullDetail
 * - 各 Tab 独立加载（loading 按 tab 管理）
 */
export function useProductDetail(productId: string) {
  const fullDetail = ref<ProductFullDetail | null>(null)
  const params = ref<ProductParams | null>(null)
  const rateDetail = ref<ProductRateDetail | null>(null)
  const feeConfig = ref<ProductFeeConfig | null>(null)
  const lifecycle = ref<LifecycleNode[]>([])
  const versions = ref<ProductVersion[]>([])

  const loading = ref(false)
  const tabLoading = ref<Record<DetailTab, boolean>>({
    basic: false,
    params: false,
    pricing: false,
    issue: false,
    lifecycle: false,
    versions: false,
  })
  const error = ref<AppError | null>(null)
  const activeTab = ref<DetailTab>('basic')

  async function loadFullDetail() {
    tabLoading.value.basic = true
    try {
      const res = await productApi.fullDetail(productId)
      fullDetail.value = res.data || null
    } catch (e) {
      error.value = e as AppError
      fullDetail.value = null
    } finally {
      tabLoading.value.basic = false
    }
  }

  async function loadParams() {
    tabLoading.value.params = true
    try {
      const res = await paramApi.getByProduct(productId)
      params.value = res.data || null
    } catch {
      params.value = null
    } finally {
      tabLoading.value.params = false
    }
  }

  async function loadRate() {
    tabLoading.value.pricing = true
    try {
      const res = await rateApi.getByProduct(productId)
      rateDetail.value = res.data || null
    } catch {
      rateDetail.value = null
    } finally {
      tabLoading.value.pricing = false
    }
  }

  async function loadFee() {
    try {
      const res = await feeApi.getByProduct(productId)
      feeConfig.value = res.data || null
    } catch {
      feeConfig.value = null
    }
  }

  async function loadLifecycle() {
    tabLoading.value.lifecycle = true
    try {
      const res = await lifecycleApi.getByProduct(productId)
      lifecycle.value = res.data || []
    } catch {
      lifecycle.value = []
    } finally {
      tabLoading.value.lifecycle = false
    }
  }

  async function loadVersions() {
    tabLoading.value.versions = true
    try {
      const res = await versionApi.listByProduct(productId)
      versions.value = res.data || []
    } catch {
      versions.value = []
    } finally {
      tabLoading.value.versions = false
    }
  }

  async function loadAll() {
    loading.value = true
    error.value = null
    await loadFullDetail()
    await Promise.all([loadParams(), loadRate(), loadFee(), loadLifecycle(), loadVersions()])
    loading.value = false
  }

  loadAll()

  return {
    fullDetail: readonly(fullDetail),
    params: readonly(params),
    rateDetail: readonly(rateDetail),
    feeConfig: readonly(feeConfig),
    lifecycle: readonly(lifecycle),
    versions: readonly(versions),
    loading: readonly(loading),
    tabLoading: readonly(tabLoading),
    error: readonly(error),
    activeTab,
    loadFullDetail,
    loadParams,
    loadRate,
    loadFee,
    loadLifecycle,
    loadVersions,
    reload: loadAll,
  }
}
