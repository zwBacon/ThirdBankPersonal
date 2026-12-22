<script setup lang="ts">
// [重写] P19 客户持有（PAGE_SPEC v1.0.2 P19 / API_CONTRACT v1.0.3 §3.17）
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useMessage } from '@/composables/useMessage'
import { holdingApi } from '@/modules/product-center/api/product-center'
import type { CustomerHolding } from '@/modules/product-center/types/holding'
import type { EChartsOption } from 'echarts'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import EChart from '@/components/aurum/EChart.vue'
import EmptyState from '@/components/EmptyState.vue'
import Loading from '@/components/Loading.vue'
import ErrorState from '@/components/ErrorState.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import { formatAmount, formatDate } from '@/utils/format'
import { CUSTOMER_TYPE_LABEL, type CustomerType, HOLDING_STATUS, type HoldingStatus } from '@/utils/constants'
import type { AppError } from '@/types/api'

// constants.ts 未导出 HOLDING_STATUS_LABEL，此处本地映射（与 HOLDING_STATUS 枚举一致）
const HOLDING_STATUS_LABEL: Record<HoldingStatus, string> = {
  HOLDING: '持有中',
  MATURED: '已到期',
  REDEEMED: '已赎回',
}


interface HoldingDashboard {
  kpis: {
    totalCustomerCount: string
    totalAmount: string
    avgHoldingAmount: string
    expiringCustomerCount: string
  }
  typeDistribution: Array<{ customerType: string; amount: string }>
  amountRangeDistribution: Array<{ range: string; count: string }>
}

const router = useRouter()
const { error: toastError } = useMessage()

const dashboard = ref<HoldingDashboard | null>(null)
const loading = ref(false)
const error = ref<AppError | null>(null)

async function loadDashboard() {
  loading.value = true
  error.value = null
  try {
    const res = await holdingApi.dashboard({})
    dashboard.value = (res.data as unknown as HoldingDashboard) || null
  } catch (e) {
    error.value = e as AppError
    dashboard.value = null
  } finally {
    loading.value = false
  }
}

/* 客户类型饼图 */
const typeOption = computed<EChartsOption | null>(() => {
  const rows = dashboard.value?.typeDistribution ?? []
  if (rows.length === 0) return null
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    series: [
      {
        type: 'pie',
        radius: ['45%', '75%'],
        center: ['50%', '50%'],
        itemStyle: { borderColor: 'var(--bg-panel, #fff)', borderWidth: 2 },
        data: rows.map((r) => ({
          name: CUSTOMER_TYPE_LABEL[r.customerType as CustomerType] ?? r.customerType,
          value: Number(r.amount),
        })),
      },
    ],
  }
})

/* 金额区间柱状图 */
const rangeOption = computed<EChartsOption | null>(() => {
  const rows = dashboard.value?.amountRangeDistribution ?? []
  if (rows.length === 0) return null
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 10, right: 10, top: 20, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      data: rows.map((r) => r.range),
      axisLine: { lineStyle: { color: 'rgba(124,92,220,0.16)' } },
      axisLabel: { color: '#8a8699', fontSize: 11 },
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: 'rgba(124,92,220,0.08)' } },
      axisLabel: { color: '#8a8699', fontSize: 11 },
    },
    series: [
      {
        type: 'bar',
        data: rows.map((r) => Number(r.count)),
        itemStyle: { color: '#6c5ce7', borderRadius: [4, 4, 0, 0] },
        barMaxWidth: 40,
      },
    ],
  }
})

/* ==================== 明细 ==================== */
const { rows: detailRows, total: detailTotal, pageNum: detailPage, pageSize: detailPageSize,
  loading: detailLoading, query: detailQuery, load: detailLoad } =
  useTable<CustomerHolding, {
    customerId: string
    productId: string
    holdingStatus: string
    expireDateStart: string
    expireDateEnd: string
  }>({
    initialQuery: {
      customerId: '',
      productId: '',
      holdingStatus: '',
      expireDateStart: '',
      expireDateEnd: '',
    },
    fetcher: (q) =>
      holdingApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        customerId: q.customerId || undefined,
        productId: q.productId || undefined,
        holdingStatus: q.holdingStatus || undefined,
        expireDateStart: q.expireDateStart || undefined,
        expireDateEnd: q.expireDateEnd || undefined,
      }),
  })

const detailColumns: Column[] = [
  { key: 'customerName', title: '客户', width: 100 },
  { key: 'customerType', title: '类型', width: 80, slot: true },
  { key: 'productName', title: '产品' },
  { key: 'productCode', title: '产品编码', width: 130 },
  { key: 'amount', title: '持有金额', width: 130, slot: true },
  { key: 'ratio', title: '占比', width: 80, slot: true },
  { key: 'startDate', title: '开始日期', width: 110, slot: true },
  { key: 'expireDate', title: '到期日期', width: 110, slot: true },
  { key: 'holdingStatus', title: '状态', width: 90, slot: true },
]

function holdingStatusTheme(status: string): StatusTheme {
  if (status === 'HOLDING') return 'success'
  if (status === 'MATURED') return 'warning'
  return 'default'
}

onMounted(() => {
  void loadDashboard()
})
</script>

<template>
  <div class="au-page holding-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">客户持有</span>
      </nav>
    </header>

    <ErrorState v-if="error" :error="error" @retry="loadDashboard" />
    <Loading v-else-if="loading" text="加载看板数据…" />

    <template v-else-if="dashboard">
      <!-- 4 KPI -->
      <section class="kpi-row">
        <div class="kpi">
          <div class="kpi__label">持有客户总数</div>
          <div class="kpi__value">{{ dashboard.kpis.totalCustomerCount }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">持有总金额</div>
          <div class="kpi__value">{{ formatAmount(dashboard.kpis.totalAmount) }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">平均持有金额</div>
          <div class="kpi__value">{{ formatAmount(dashboard.kpis.avgHoldingAmount) }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">即将到期客户</div>
          <div class="kpi__value kpi__value--warn">{{ dashboard.kpis.expiringCustomerCount }}</div>
        </div>
      </section>

      <!-- 双图表 -->
      <section class="chart-row">
        <div class="chart-block">
          <h3 class="chart-title">客户类型分布</h3>
          <EChart :option="typeOption" height="260px" :empty="!typeOption" empty-text="暂无分布数据" />
        </div>
        <div class="chart-block">
          <h3 class="chart-title">金额区间分布</h3>
          <EChart :option="rangeOption" height="260px" :empty="!rangeOption" empty-text="暂无区间数据" />
        </div>
      </section>

      <!-- 明细 -->
      <section class="detail-section">
        <h3 class="section-title">持有明细</h3>
        <DataTable :loading="detailLoading" :columns="detailColumns" :data="detailRows" empty-text="暂无持有记录">
          <template #cell-customerType="{ row }">
            {{ CUSTOMER_TYPE_LABEL[row.customerType as CustomerType] ?? row.customerType }}
          </template>
          <template #cell-amount="{ row }">{{ formatAmount(row.amount) }}</template>
          <template #cell-ratio="{ row }">{{ row.ratio }}</template>
          <template #cell-startDate="{ row }">{{ formatDate(row.startDate) }}</template>
          <template #cell-expireDate="{ row }">{{ formatDate(row.expireDate) }}</template>
          <template #cell-holdingStatus="{ row }">
            <StatusTag :theme="holdingStatusTheme(row.holdingStatus)">
              {{ HOLDING_STATUS_LABEL[row.holdingStatus as HoldingStatus] ?? row.holdingStatus }}
            </StatusTag>
          </template>
        </DataTable>
        <div class="pager-wrap">
          <Pagination v-model:page="detailPage" v-model:page-size="detailPageSize" :total="detailTotal"
            @change="detailLoad" />
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.holding-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}



.kpi-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  margin: 24px 0;
  padding: 20px 0;
  border-top: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
}

.kpi {
  position: relative;
  padding: 0 16px;
}

.kpi:first-child {
  padding-left: 0;
}

.kpi+.kpi::before {
  content: '';
  position: absolute;
  top: 4px;
  bottom: 4px;
  left: 0;
  width: 1px;
  background: var(--border, rgba(124, 92, 220, 0.12));
}

.kpi__label {
  font-size: 11.5px;
  font-weight: 500;
  color: var(--text-tertiary, #8a8699);
  margin-bottom: 8px;
}

.kpi__value {
  font-size: 22px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.kpi__value--warn {
  color: #d97706;
}

.chart-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  margin-bottom: 32px;
}

.chart-block {
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
  padding: 16px 20px;
}

.chart-title {
  margin: 0 0 12px;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.detail-section {
  margin-bottom: 32px;
}

.section-title {
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

@media (max-width: 1180px) {
  .chart-row {
    grid-template-columns: 1fr;
  }
}
</style>
