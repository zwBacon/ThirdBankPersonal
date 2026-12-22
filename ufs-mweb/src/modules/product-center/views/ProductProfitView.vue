<script setup lang="ts">
// [重写] P18 收益分析（PAGE_SPEC v1.0.2 P18 / API_CONTRACT v1.0.3 §3.17）
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useMessage } from '@/composables/useMessage'
import { profitApi } from '@/modules/product-center/api/product-center'
import type { ProfitStat } from '@/modules/product-center/types/profit'
import type { EChartsOption } from 'echarts'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import EChart from '@/components/aurum/EChart.vue'
import EmptyState from '@/components/EmptyState.vue'
import Loading from '@/components/Loading.vue'
import ErrorState from '@/components/ErrorState.vue'
import { formatAmount, formatRate } from '@/utils/format'
import type { AppError } from '@/types/api'

interface ProfitDashboard {
  kpis: {
    avgCostRate: string
    avgYieldRate: string
    avgSpreadRate: string
    totalVolume: string
    totalProfit: string
  }
  trend: Array<{ month: string; avgSpreadRate: string }>
  comparison: Array<{
    productId: string
    productName: string
    costRate: string
    yieldRate: string
    spreadRate: string
    volume: string
    trendType: 'UP' | 'DOWN'
    trendValue: string
  }>
}

const router = useRouter()
const { error: toastError } = useMessage()

const dashboard = ref<ProfitDashboard | null>(null)
const loading = ref(false)
const error = ref<AppError | null>(null)
const timeRange = ref('year')
const timeRanges = [
  { value: 'month', label: '本月' },
  { value: 'quarter', label: '本季' },
  { value: 'year', label: '全年' },
]

async function loadDashboard() {
  loading.value = true
  error.value = null
  try {
    const res = await profitApi.dashboard({ timeRange: timeRange.value })
    dashboard.value = (res.data as unknown as ProfitDashboard) || null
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

const trendOption = computed<EChartsOption | null>(() => {
  const rows = dashboard.value?.trend ?? []
  if (rows.length === 0) return null
  return {
    grid: { left: 10, right: 10, top: 24, bottom: 8, containLabel: true },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: rows.map((r) => r.month),
      axisLine: { lineStyle: { color: 'rgba(124,92,220,0.16)' } },
      axisLabel: { color: '#8a8699', fontSize: 11 },
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: 'rgba(124,92,220,0.08)' } },
      axisLabel: { color: '#8a8699', fontSize: 11, formatter: '{value}%' },
    },
    series: [
      {
        type: 'line',
        smooth: true,
        data: rows.map((r) => Number(r.avgSpreadRate)),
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

const { rows: detailRows, total: detailTotal, pageNum: detailPage, pageSize: detailPageSize,
  loading: detailLoading, query: detailQuery, load: detailLoad } =
  useTable<ProfitStat, { statDate: string; productId: string }>({
    initialQuery: { statDate: '', productId: '' },
    fetcher: (q) =>
      profitApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        statDate: q.statDate || undefined,
        productId: q.productId || undefined,
      }),
  })

const detailColumns: Column[] = [
  { key: 'statDate', title: '日期', width: 110 },
  { key: 'productName', title: '产品' },
  { key: 'costRate', title: '成本率', width: 90, slot: true },
  { key: 'yieldRate', title: '收益率', width: 90, slot: true },
  { key: 'spreadRate', title: '利差率', width: 90, slot: true },
  { key: 'volume', title: '规模', width: 130, slot: true },
  { key: 'profitAmount', title: '利润', width: 120, slot: true },
  { key: 'trendType', title: '趋势', width: 100, slot: true },
]

onMounted(() => {
  void loadDashboard()
})
</script>

<template>
  <div class="au-page profit-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">收益分析</span>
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
      <!-- 5 KPI -->
      <section class="kpi-row">
        <div class="kpi">
          <div class="kpi__label">平均成本率</div>
          <div class="kpi__value">{{ formatRate(dashboard.kpis.avgCostRate) }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">平均收益率</div>
          <div class="kpi__value">{{ formatRate(dashboard.kpis.avgYieldRate) }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">平均利差率</div>
          <div class="kpi__value">{{ formatRate(dashboard.kpis.avgSpreadRate) }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">总规模</div>
          <div class="kpi__value">{{ formatAmount(dashboard.kpis.totalVolume) }}</div>
        </div>
        <div class="kpi">
          <div class="kpi__label">总利润</div>
          <div class="kpi__value kpi__value--profit">{{ formatAmount(dashboard.kpis.totalProfit) }}</div>
        </div>
      </section>

      <!-- 利差趋势 + 对比 -->
      <section class="chart-row">
        <div class="chart-block wide">
          <h3 class="chart-title">利差趋势</h3>
          <EChart :option="trendOption" height="280px" :empty="!trendOption" empty-text="暂无趋势数据" />
        </div>
        <div class="chart-block narrow">
          <h3 class="chart-title">产品收益对比</h3>
          <EmptyState v-if="!dashboard.comparison?.length" title="暂无对比数据" />
          <table v-else class="data-table">
            <thead>
              <tr>
                <th>产品</th>
                <th style="text-align: right">利差率</th>
                <th style="text-align: right">趋势</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="c in dashboard.comparison" :key="c.productId">
                <td>{{ c.productName }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatRate(c.spreadRate) }}</td>
                <td style="text-align: right" :class="c.trendType === 'UP' ? 'text-success' : 'text-danger'">
                  {{ c.trendType === 'UP' ? '↑' : '↓' }} {{ c.trendValue }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <!-- 明细 -->
      <section class="detail-section">
        <h3 class="section-title">收益明细</h3>
        <DataTable :loading="detailLoading" :columns="detailColumns" :data="detailRows" empty-text="暂无收益明细">
          <template #cell-costRate="{ row }">{{ formatRate(row.costRate) }}</template>
          <template #cell-yieldRate="{ row }">{{ formatRate(row.yieldRate) }}</template>
          <template #cell-spreadRate="{ row }">{{ formatRate(row.spreadRate) }}</template>
          <template #cell-volume="{ row }">{{ formatAmount(row.volume) }}</template>
          <template #cell-profitAmount="{ row }">{{ formatAmount(row.profitAmount) }}</template>
          <template #cell-trendType="{ row }">
            <span :class="row.trendType === 'UP' ? 'text-success' : 'text-danger'">
              {{ row.trendType === 'UP' ? '↑ 走阔' : '↓ 收窄' }}
            </span>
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
.profit-view {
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
  grid-template-columns: repeat(5, 1fr);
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

.kpi__value--profit {
  color: #16a34a;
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

.text-success {
  color: #16a34a;
}

.text-danger {
  color: #dc2626;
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
