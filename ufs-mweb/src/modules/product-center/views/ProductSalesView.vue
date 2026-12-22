<script setup lang="ts">
// [重写] P17 销售统计（PAGE_SPEC v1.0.2 P17 / API_CONTRACT v1.0.3 §3.17）
// 变更（v2.0.0）：
//   ① 全部 chart 用 EChart.vue（替代页面内 echarts.init）
//   ② 6 KPI + 趋势 + 渠道饼图 + 产品排行 + 明细表
//   ③ 时间切换（本周/本月/本季/全年）
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useMessage } from '@/composables/useMessage'
import { salesApi } from '@/modules/product-center/api/product-center'
import type { SalesStat } from '@/modules/product-center/types/sales'
import type { EChartsOption } from 'echarts'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import EChart from '@/components/aurum/EChart.vue'
import EmptyState from '@/components/EmptyState.vue'
import Loading from '@/components/Loading.vue'
import ErrorState from '@/components/ErrorState.vue'
import { formatAmount } from '@/utils/format'
import type { AppError } from '@/types/api'

interface SalesDashboard {
  kpis: {
    totalSalesAmount: string
    totalSalesCount: string
    avgAmount: string
    activeCustomerCount: string
    newCustomerRatio: string
    salesAmountChange: string
  }
  trend: Array<{ label: string; salesAmount: string }>
  channelDistribution: Array<{ channelName: string; salesAmount: string }>
  productRank: Array<{
    rank: string
    productName: string
    salesAmount: string
    ratio: string
    salesCount: string
  }>
}

const router = useRouter()
const { error: toastError } = useMessage()

/* ==================== 看板 ==================== */
const dashboard = ref<SalesDashboard | null>(null)
const loading = ref(false)
const error = ref<AppError | null>(null)
const timeRange = ref('month')
const timeRanges = [
  { value: 'week', label: '本周' },
  { value: 'month', label: '本月' },
  { value: 'quarter', label: '本季' },
  { value: 'year', label: '全年' },
]

async function loadDashboard() {
  loading.value = true
  error.value = null
  try {
    const res = await salesApi.dashboard({ timeRange: timeRange.value })
    dashboard.value = (res.data as unknown as SalesDashboard) || null
  } catch (e) {
    error.value = e as AppError
    dashboard.value = null
  } finally {
    loading.value = false
  }
}

function changeRange(v: string) {
  timeRange.value = v
  void loadDashboard()
}

/* ==================== 趋势图 ==================== */
const trendOption = computed<EChartsOption | null>(() => {
  const rows = dashboard.value?.trend ?? []
  if (rows.length === 0) return null
  return {
    grid: { left: 10, right: 10, top: 24, bottom: 8, containLabel: true },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: rows.map((r) => r.label),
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
        type: 'line',
        smooth: true,
        data: rows.map((r) => Number(r.salesAmount)),
        itemStyle: { color: '#6c5ce7' },
        lineStyle: { width: 2, color: '#6c5ce7' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(108,92,231,0.20)' },
              { offset: 1, color: 'rgba(108,92,231,0.00)' },
            ],
          },
        },
      },
    ],
  }
})

/* ==================== 渠道饼图 ==================== */
const channelOption = computed<EChartsOption | null>(() => {
  const rows = dashboard.value?.channelDistribution ?? []
  if (rows.length === 0) return null
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    series: [
      {
        type: 'pie',
        radius: ['45%', '75%'],
        center: ['50%', '50%'],
        itemStyle: { borderColor: 'var(--bg-panel, #fff)', borderWidth: 2 },
        data: rows.map((r) => ({ name: r.channelName, value: Number(r.salesAmount) })),
      },
    ],
  }
})

/* ==================== 明细 ==================== */
const { rows: detailRows, total: detailTotal, pageNum: detailPage, pageSize: detailPageSize,
  loading: detailLoading, query: detailQuery, load: detailLoad } =
  useTable<SalesStat, { statDate: string; productId: string; channelCode: string }>({
    initialQuery: { statDate: '', productId: '', channelCode: '' },
    fetcher: (q) =>
      salesApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        statDate: q.statDate || undefined,
        productId: q.productId || undefined,
        channelCode: q.channelCode || undefined,
      }),
  })

const detailColumns: Column[] = [
  { key: 'statDate', title: '日期', width: 110 },
  { key: 'productName', title: '产品' },
  { key: 'channelCode', title: '渠道', width: 90 },
  { key: 'salesAmount', title: '销售额', width: 130, slot: true },
  { key: 'salesCount', title: '笔数', width: 80 },
  { key: 'customerCount', title: '客户数', width: 90 },
  { key: 'newCustomerCount', title: '新客数', width: 90 },
]

onMounted(() => {
  void loadDashboard()
})
</script>

<template>
  <div class="au-page sales-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">销售统计</span>
      </nav>
      <nav class="range-tabs">
        <button v-for="r in timeRanges" :key="r.value" class="range-tab" :class="{ active: timeRange === r.value }"
          type="button" @click="changeRange(r.value)">
          {{ r.label }}
        </button>
      </nav>
    </header>

    <ErrorState v-if="error" :error="error" @retry="loadDashboard" />
    <Loading v-else-if="loading" text="加载看板数据…" />

    <template v-else-if="dashboard">
      <!-- 6 KPI -->
      <section class="kpi-row">
        <div class="kpi">
          <div class="kpi__label">总销售额</div>
          <div class="kpi__value">{{ formatAmount(dashboard.kpis.totalSalesAmount) }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">总笔数</div>
          <div class="kpi__value">{{ dashboard.kpis.totalSalesCount }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">笔均金额</div>
          <div class="kpi__value">{{ formatAmount(dashboard.kpis.avgAmount) }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">活跃客户</div>
          <div class="kpi__value">{{ dashboard.kpis.activeCustomerCount }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">新客占比</div>
          <div class="kpi__value">{{ dashboard.kpis.newCustomerRatio }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">环比</div>
          <div class="kpi__value"
            :class="Number(dashboard.kpis.salesAmountChange) >= 0 ? 'text-success' : 'text-danger'">
            {{ Number(dashboard.kpis.salesAmountChange) >= 0 ? '↑' : '↓' }}
            {{ dashboard.kpis.salesAmountChange }}
          </div>
        </div>
      </section>

      <!-- 趋势 + 渠道 -->
      <section class="chart-row">
        <div class="chart-block wide">
          <h3 class="chart-title">销售趋势</h3>
          <EChart :option="trendOption" height="280px" :empty="!trendOption" empty-text="暂无趋势数据" />
        </div>
        <div class="chart-block narrow">
          <h3 class="chart-title">渠道分布</h3>
          <EChart :option="channelOption" height="280px" :empty="!channelOption" empty-text="暂无渠道数据" />
        </div>
      </section>

      <!-- 排行 -->
      <section class="rank-section">
        <h3 class="section-title">产品排行</h3>
        <EmptyState v-if="!dashboard.productRank?.length" title="暂无排行" />
        <table v-else class="data-table">
          <thead>
            <tr>
              <th style="width: 50px">#</th>
              <th>产品</th>
              <th style="text-align: right">销售额</th>
              <th style="text-align: right">占比</th>
              <th style="text-align: right">笔数</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in dashboard.productRank" :key="item.rank">
              <td class="cell-mono">{{ item.rank }}</td>
              <td>{{ item.productName }}</td>
              <td class="cell-mono" style="text-align: right">{{ formatAmount(item.salesAmount) }}</td>
              <td class="cell-mono" style="text-align: right">{{ item.ratio }}</td>
              <td class="cell-mono" style="text-align: right">{{ item.salesCount }}</td>
            </tr>
          </tbody>
        </table>
      </section>

      <!-- 明细 -->
      <section class="detail-section">
        <h3 class="section-title">销售明细</h3>
        <DataTable :loading="detailLoading" :columns="detailColumns" :data="detailRows" empty-text="暂无销售明细">
          <template #cell-salesAmount="{ row }">{{ formatAmount(row.salesAmount) }}</template>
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
.sales-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}



.range-tabs {
  display: flex;
  gap: 2px;
  padding: 3px;
  background: rgba(107, 63, 191, 0.04);
  border-radius: 9px;
}

.range-tab {
  padding: 5px 14px;
  border-radius: 7px;
  font-size: 11.5px;
  font-weight: 500;
  color: var(--text-secondary, #5a5a7a);
  background: none;
  border: 1px solid transparent;
  cursor: pointer;
  font-family: inherit;
}

.range-tab.active {
  background: var(--bg-panel, #fff);
  color: var(--primary, #6c5ce7);
  font-weight: 600;
  border-color: var(--border-strong, #d5cfe3);
}

.kpi-row {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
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
  font-size: 20px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.text-success {
  color: #16a34a;
}

.text-danger {
  color: #dc2626;
}

.chart-row {
  display: grid;
  grid-template-columns: minmax(0, 1.7fr) minmax(0, 1fr);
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

.rank-section,
.detail-section {
  margin-bottom: 32px;
}

.section-title {
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
  overflow: hidden;
}

.data-table th {
  text-align: left;
  padding: 10px 12px;
  font-size: 11px;
  font-weight: 600;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
}

.data-table td {
  padding: 10px 12px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.06));
  color: var(--text-primary, #23202e);
}

.cell-mono {
  font-variant-numeric: tabular-nums;
  color: var(--text-secondary, #5a5a7a);
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

@media (max-width: 1180px) {
  .kpi-row {
    grid-template-columns: repeat(3, 1fr);
  }

  .chart-row {
    grid-template-columns: 1fr;
  }
}
</style>
