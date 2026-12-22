<script setup lang="ts">
// [v2.2.0 融合版]
// 变更：
//   ① 顶部：方案 A 面包屑（与全模块统一）
//   ② KPI：7 列网格，hero 卡（产品总数）跨 2 列紫渐变，其余 5 张普通卡
//   ③ 图表区：EChart 真实趋势图 + CSS 水平占比条
//   ④ 底部三卡：到期预警 / 最近动态 / 销售排行
//   ⑤ 响应式：1080 → 4 列，720 → 2 列
// 数据源、接口、交互与 v2.1.0 完全一致
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useMessage } from '@/composables/useMessage'
import { dashboardApi, productApi } from '@/modules/product-center/api/product-center'
import type { DashboardOverview } from '@/modules/product-center/types/dashboard'
import { formatAmount, formatRate } from '@/utils/format'
import { ROUTE_NAMES } from '@/utils/constants'
import Loading from '@/components/Loading.vue'
import ErrorState from '@/components/ErrorState.vue'
import EmptyState from '@/components/EmptyState.vue'
import EChart from '@/components/aurum/EChart.vue'
import type { EChartsOption } from 'echarts'
import type { AppError } from '@/types/api'

const router = useRouter()
const { error: toastError } = useMessage()

/* ==================== 状态 ==================== */
const loading = ref(false)
const error = ref<AppError | null>(null)
const data = ref<DashboardOverview | null>(null)
const queryParams = ref({
  trendMonths: '8',
  expireTopN: '4',
  activityTopN: '5',
  salesTopN: '5',
})

/* ==================== 加载 ==================== */
async function load() {
  loading.value = true
  error.value = null
  try {
    const res = await dashboardApi.overview(queryParams.value)
    data.value = res.data ?? null
  } catch (e) {
    error.value = e as AppError
    data.value = null
  } finally {
    loading.value = false
  }
}

/* ==================== KPI ==================== */
const kpis = computed(() => data.value?.kpis)

/* hero 卡副标签 */
const heroTag = computed(() => {
  const n = kpis.value?.onSaleCount
  return n ? `↑ ${n} 在售` : '—'
})

/* ==================== 趋势图（浅色主题） ==================== */
const trendOption = computed<EChartsOption | null>(() => {
  const rows = data.value?.trend ?? []
  if (rows.length === 0) return null
  return {
    backgroundColor: 'transparent',
    grid: { left: 8, right: 16, top: 20, bottom: 4, containLabel: true },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(35,32,46,0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 12 },
      formatter: (p: unknown) => {
        const arr = Array.isArray(p) ? p : [p]
        const it = arr[0] as { axisValue?: string; value?: number } | undefined
        if (!it) return ''
        return `${it.axisValue ?? ''}<br/>余额：${formatAmount(String(it.value ?? 0))}`
      },
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: rows.map((r) => r.date),
      axisLine: { lineStyle: { color: 'rgba(124,92,220,0.16)' } },
      axisTick: { show: false },
      axisLabel: { color: '#8a8699', fontSize: 11 },
    },
    yAxis: {
      type: 'value',
      axisLine: { show: false },
      axisTick: { show: false },
      splitLine: { lineStyle: { color: 'rgba(124,92,220,0.08)' } },
      axisLabel: {
        color: '#8a8699',
        fontSize: 11,
        formatter: (v: number) => {
          if (Math.abs(v) >= 1e8) return `${(v / 1e8).toFixed(1)}亿`
          if (Math.abs(v) >= 1e4) return `${(v / 1e4).toFixed(0)}万`
          return String(v)
        },
      },
    },
    series: [
      {
        type: 'line',
        smooth: true,
        showSymbol: false,
        data: rows.map((r) => Number(r.balance)),
        lineStyle: { width: 2, color: '#6c5ce7' },
        itemStyle: { color: '#6c5ce7' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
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

/* ==================== 子类占比 ==================== */
const distribution = computed(() => data.value?.categoryDistribution ?? [])

/* ==================== 三卡 ==================== */
const expireWarnings = computed(() => data.value?.expireWarnings ?? [])
const recentActivities = computed(() => data.value?.recentActivities ?? [])
const salesRank = computed(() => data.value?.salesRank ?? [])

/* 到期等级 → 标签样式（class 后缀） */
function alertLevelClass(level: string): 'urgent' | 'warn' | 'ok' {
  const l = String(level || '').toUpperCase()
  if (l === 'URGENT') return 'urgent'
  if (l === 'IMPORTANT') return 'warn'
  return 'ok'
}

/* 动态类型 → 圆点样式 */
function activityDotClass(type: string): 'create' | 'update' | 'delete' {
  const t = String(type || '').toUpperCase()
  if (t === 'CREATE') return 'create'
  if (t === 'DELETE') return 'delete'
  return 'update'
}

/* ==================== 草稿箱 ==================== */
interface DraftItem {
  id: string
  productCode: string
  productName: string
  lastOperatedAt: string
}

const drafts = ref<DraftItem[]>([])

async function loadDrafts() {
  try {
    const res = await productApi.draftPage({ pageNum: 1, pageSize: 6 })
    drafts.value = (res.records ?? []).map((p) => ({
      id: String(p.id),
      productCode: p.productCode ?? '',
      productName: p.productName || '未命名草稿',
      lastOperatedAt: p.lastOperatedAt ?? p.updatedAt ?? '',
    }))
  } catch {
    drafts.value = []
  }
}

/** 打开草稿继续编辑 */
function goDraft(id: string) {
  router.push({ name: ROUTE_NAMES.PRODUCT_CREATE, query: { id } })
}

/* ==================== 导航 ==================== */
function goProductDetail(productId: string) {
  router.push({ name: ROUTE_NAMES.PRODUCT_DETAIL, params: { id: productId } })
}

function goList() {
  router.push({ name: ROUTE_NAMES.PRODUCT_LIST })
}

function goExpireWarn() {
  router.push({ name: ROUTE_NAMES.PRODUCT_EXPIRE_WARN })
}

function goAudit() {
  router.push({ name: ROUTE_NAMES.PRODUCT_AUDIT })
}

function goSales() {
  router.push({ name: ROUTE_NAMES.PRODUCT_SALES })
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  void load()
  void loadDrafts()
})
</script>

<template>
  <div class="au-page board-view">
    <!-- 顶部面包屑 -->
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">产品看板</span>
        <span class="au-breadcrumb-meta">数据口径：全行在售 + 在发行产品</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-ghost" type="button" @click="router.push({ name: 'product-available' })">
          可售产品视图
        </button>
        <button class="au-btn-ghost" type="button" :disabled="loading" @click="load">
          {{ loading ? '刷新中…' : '刷新' }}
        </button>
      </div>
    </header>

    <ErrorState v-if="error" :error="error" @retry="load" />
    <Loading v-else-if="loading" text="正在加载看板数据…" />

    <template v-else-if="data">
      <!-- ═══ KPI 网格（7 列：hero 跨 2 + 5 普通） ═══ -->
      <section class="kpi-grid" aria-label="核心指标">
        <!-- Hero 主卡：产品总数 -->
        <div class="kpi kpi--hero">
          <div class="kpi__label">产品总数</div>
          <div class="kpi__value">
            {{ kpis?.totalCount ?? '—' }}<small>个</small>
          </div>
          <div class="kpi__meta">
            <span class="kpi__hero-tag">{{ heroTag }}</span>
            <span>覆盖 4 大产品线</span>
          </div>
        </div>

        <div class="kpi">
          <div class="kpi__label">在售产品</div>
          <div class="kpi__value">{{ kpis?.onSaleCount ?? '—' }}</div>
          <div class="kpi__meta">
            <span class="kpi__tag kpi__tag--up">
              +{{ kpis?.todayNewCount ?? '0' }}
            </span>
            <span>本周新增</span>
          </div>
        </div>

        <div class="kpi">
          <div class="kpi__label">待审核</div>
          <div class="kpi__value kpi__value--warn">{{ kpis?.pendingCount ?? '—' }}</div>
          <div class="kpi__meta">
            <span class="kpi__tag kpi__tag--warn">待处理</span>
          </div>
        </div>

        <div class="kpi">
          <div class="kpi__label">今日新增</div>
          <div class="kpi__value">{{ kpis?.todayNewCount ?? '—' }}</div>
          <div class="kpi__meta">今日创建产品数</div>
        </div>

        <div class="kpi">
          <div class="kpi__label">30 天内到期</div>
          <div class="kpi__value kpi__value--danger">{{ kpis?.expiringCount ?? '—' }}</div>
          <div class="kpi__meta">请关注兑付安排</div>
        </div>

        <div class="kpi">
          <div class="kpi__label">平均利率</div>
          <div class="kpi__value">{{ formatRate(kpis?.avgRate) }}</div>
          <div class="kpi__meta">加权平均</div>
        </div>
      </section>

      <!-- ═══ 图表区（趋势 + 占比） ═══ -->
      <section class="chart-row">
        <div class="card">
          <div class="card__head">
            <div class="card__title">近 {{ queryParams.trendMonths }} 月存款趋势</div>
            <span class="card__hint">单位：元</span>
          </div>
          <EChart :option="trendOption" height="240px" :empty="!trendOption" empty-text="暂无趋势数据" />
        </div>

        <div class="card">
          <div class="card__head">
            <div class="card__title">子类存款占比</div>
            <span class="card__hint">按余额</span>
          </div>
          <EmptyState v-if="distribution.length === 0" title="暂无占比数据" />
          <ul v-else class="dist-list">
            <li v-for="item in distribution" :key="item.code" class="dist-item">
              <div class="dist-item__head">
                <span class="dist-item__label">{{ item.label }}</span>
                <span class="dist-item__ratio">{{ item.ratio }}%</span>
              </div>
              <div class="dist-item__track">
                <i class="dist-item__bar" :style="{ width: `${Math.min(Number(item.ratio) || 0, 100)}%` }" />
              </div>
              <div class="dist-item__amount">{{ formatAmount(item.amount) }}</div>
            </li>
          </ul>
        </div>
      </section>

      <!-- ═══ 底部三卡 ═══ -->
      <section class="three-col">
        <!-- 到期预警 -->
        <div class="card">
          <div class="card__head">
            <div class="card__title">到期预警</div>
            <button class="card__more" type="button" @click="goExpireWarn">全部 →</button>
          </div>
          <EmptyState v-if="expireWarnings.length === 0" title="暂无到期预警" />
          <div v-else class="list">
            <div v-for="w in expireWarnings" :key="w.productId" class="list-item" @click="goProductDetail(w.productId)">
              <div class="list-body">
                <div class="list-name">{{ w.productName }}</div>
                <div class="list-meta">
                  {{ w.productCode }} · {{ w.daysLeft }} 天后 · {{ w.customerCount }} 客户
                </div>
              </div>
              <span class="list-tag" :class="`list-tag--${alertLevelClass(w.level)}`">
                {{
                  alertLevelClass(w.level) === 'urgent'
                    ? '紧急'
                    : alertLevelClass(w.level) === 'warn'
                      ? '重要'
                      : '普通'
                }}
              </span>
            </div>
          </div>
        </div>

        <!-- 最近动态 -->
        <div class="card">
          <div class="card__head">
            <div class="card__title">最近动态</div>
            <button class="card__more" type="button" @click="goAudit">全部 →</button>
          </div>
          <EmptyState v-if="recentActivities.length === 0" title="暂无动态" />
          <div v-else class="list">
            <div v-for="a in recentActivities" :key="a.id" class="activity-item">
              <div class="activity-dot" :class="`activity-dot--${activityDotClass(a.type)}`" />
              <div class="activity-body">
                <div class="activity-text">{{ a.text }}</div>
                <div class="activity-time">{{ a.relativeTime }}</div>
              </div>
            </div>
          </div>
        </div>

        <!-- 销售排行 -->
        <div class="card">
          <div class="card__head">
            <div class="card__title">销售排行</div>
            <button class="card__more" type="button" @click="goSales">全部 →</button>
          </div>
          <EmptyState v-if="salesRank.length === 0" title="暂无排行" />
          <div v-else class="list">
            <div v-for="r in salesRank" :key="r.productId" class="list-item" @click="goProductDetail(r.productId)">
              <span class="rank-no" :class="`rank-no--${r.rank}`">{{ r.rank }}</span>
              <div class="list-body">
                <div class="list-name">{{ r.productName }}</div>
                <div class="list-meta">
                  {{ formatAmount(r.salesAmount) }} · {{ r.customerCount }} 客户
                </div>
              </div>
              <span class="list-rate">{{ formatRate(r.rate) }}</span>
            </div>
          </div>
        </div>
        <!-- 草稿箱 -->
        <div class="card">
          <div class="card__head">
            <div class="card__title">草稿箱</div>
            <button class="card__more" type="button" @click="goList">全部 →</button>
          </div>
          <EmptyState v-if="drafts.length === 0" title="暂无草稿" />
          <div v-else class="list">
            <div v-for="d in drafts" :key="d.id" class="list-item" @click="goDraft(d.id)">
              <div class="list-body">
                <div class="list-name">{{ d.productName }}</div>
                <div class="list-meta">{{ d.productCode }} · {{ d.lastOperatedAt || '未保存' }}</div>
              </div>
              <span class="draft-badge">继续编辑</span>
            </div>
          </div>
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.board-view {
  max-width: none;
}

/* ═══ KPI 网格：7 列（无卡片边框，融入背景）═══ */
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 28px;
  margin: 26px 0 30px;
}

.kpi {
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 4px 0 8px;
  background: transparent;
  border: none;
  border-radius: 0;
  min-width: 0;
  transition: transform 0.25s cubic-bezier(0.22, 1, 0.36, 1);
}

@media (hover: hover) {
  .kpi:hover {
    transform: translateY(-2px);
  }
}

/* Hero：柔和渐变块，无硬边框 */
.kpi--hero {
  grid-column: span 2;
  padding: 18px 20px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(108, 92, 231, 0.14) 0%, rgba(138, 86, 198, 0.03) 70%, transparent 100%);
  box-shadow: none;
}

.kpi--hero::after {
  content: '';
  position: absolute;
  top: -70px;
  right: -50px;
  width: 190px;
  height: 190px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(108, 92, 231, 0.10), transparent 70%);
  pointer-events: none;
}

.kpi--hero .kpi__label {
  color: var(--text-secondary, #6b6880);
  margin-bottom: 6px;
  letter-spacing: 0.06em;
}

.kpi--hero .kpi__value {
  color: var(--primary-hover, #5a4dbb);
  font-size: clamp(30px, 3vw, 42px);
  font-weight: 700;
  line-height: 1;
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
}

.kpi--hero .kpi__value small {
  font-size: 15px;
  font-weight: 500;
  opacity: 0.8;
  margin-left: 5px;
  letter-spacing: 0;
}

.kpi--hero .kpi__meta {
  color: var(--text-secondary, #6b6880);
  gap: 8px;
  margin-top: 10px;
}

.kpi__hero-tag {
  display: inline-flex;
  align-items: center;
  padding: 2px 9px;
  border-radius: 10px;
  background: rgba(108, 92, 231, 0.12);
  color: var(--primary-hover, #4c3bb8);
  font-size: 10.5px;
  font-weight: 700;
}

/* 普通卡 */
.kpi__label {
  font-size: 11px;
  font-weight: 500;
  color: var(--text-secondary, #6b6880);
  letter-spacing: 0.06em;
  text-transform: uppercase;
  margin-bottom: 8px;
}

.kpi__value {
  font-size: 26px;
  font-weight: 700;
  color: var(--text-primary, #23202e);
  line-height: 1.05;
  font-variant-numeric: tabular-nums;
}

.kpi__value--warn {
  color: #d97706;
}

.kpi__value--danger {
  color: #dc2626;
}

.kpi__meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  font-size: 11px;
  color: var(--text-secondary, #6b6880);
}

.kpi__tag {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
  font-weight: 600;
}

.kpi__tag--up {
  background: rgba(22, 163, 74, 0.10);
  color: #16a34a;
}

.kpi__tag--warn {
  background: rgba(217, 119, 6, 0.10);
  color: #d97706;
}

/* ═══ 区块（无边框，柔和融入背景）═══ */
.card {
  background: linear-gradient(180deg, rgba(124, 92, 220, 0.035), rgba(124, 92, 220, 0.008) 60%, transparent 100%);
  border: none;
  border-radius: 14px;
  padding: 18px 20px;
  min-width: 0;
}

.card__head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding-bottom: 10px;
  margin-bottom: 12px;
  border-bottom: none;
  box-shadow: 0 1px 0 rgba(124, 92, 220, 0.07);
}

.card__title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.card__title::before {
  content: '';
  width: 3px;
  height: 12px;
  border-radius: 2px;
  background: linear-gradient(180deg, #6c5ce7, #8a56c6);
}

.card__hint {
  font-size: 11px;
  color: var(--text-secondary, #6b6880);
  font-variant-numeric: tabular-nums;
}

.card__more {
  background: none;
  border: none;
  padding: 0;
  font-size: 11px;
  font-family: inherit;
  color: var(--primary, #6c5ce7);
  cursor: pointer;
  transition: opacity 0.2s;
}

.card__more:hover {
  opacity: 0.75;
}

/* ═══ 图表行 ═══ */
.chart-row {
  display: grid;
  grid-template-columns: minmax(0, 1.7fr) minmax(0, 1fr);
  gap: 20px;
  margin-bottom: 20px;
}

/* ═══ 占比条 ═══ */
.dist-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.dist-item__head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 6px;
}

.dist-item__label {
  font-size: 12.5px;
  color: var(--text-primary, #23202e);
}

.dist-item__ratio {
  font-size: 12px;
  font-weight: 700;
  color: var(--primary, #6c5ce7);
  font-variant-numeric: tabular-nums;
}

.dist-item__track {
  height: 6px;
  border-radius: 3px;
  background: rgba(108, 92, 231, 0.08);
  overflow: hidden;
}

.dist-item__bar {
  display: block;
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #6c5ce7, #a78bfa);
  transition: width 0.6s cubic-bezier(0.22, 1, 0.36, 1);
}

.dist-item__amount {
  margin-top: 6px;
  font-size: 11px;
  color: var(--text-secondary, #6b6880);
  font-variant-numeric: tabular-nums;
}

/* ═══ 三卡布局 ═══ */
.three-col {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}

.list {
  display: flex;
  flex-direction: column;
}

.list-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 8px;
  border-radius: 6px;
  cursor: pointer;
  border-bottom: 1px dashed var(--border-soft, #f0ecf8);
  transition: background 0.15s;
}

.list-item:last-child {
  border-bottom: none;
}

.list-item:hover {
  background: rgba(108, 92, 231, 0.04);
}

.list-body {
  flex: 1;
  min-width: 0;
}

.list-name {
  font-size: 12.5px;
  color: var(--text-primary, #23202e);
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.list-meta {
  margin-top: 4px;
  font-size: 10.5px;
  color: var(--text-secondary, #6b6880);
  font-variant-numeric: tabular-nums;
}

.list-tag {
  font-size: 10.5px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 10px;
  white-space: nowrap;
}

.list-tag--urgent {
  background: rgba(220, 38, 38, 0.10);
  color: #dc2626;
}

.list-tag--warn {
  background: rgba(217, 119, 6, 0.10);
  color: #d97706;
}

.list-tag--ok {
  background: rgba(22, 163, 74, 0.10);
  color: #16a34a;
}

.list-rate {
  font-size: 12px;
  font-weight: 600;
  color: var(--primary, #6c5ce7);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.draft-badge {
  flex-shrink: 0;
  padding: 2px 8px;
  font-size: 10.5px;
  font-weight: 600;
  color: var(--primary, #6c5ce7);
  background: rgba(108, 92, 231, 0.10);
  border-radius: 10px;
  white-space: nowrap;
}

/* ═══ 最近动态 ═══ */
.activity-item {
  display: flex;
  gap: 10px;
  padding: 8px 0;
}

.activity-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 6px;
}

.activity-dot--create {
  background: #16a34a;
}

.activity-dot--update {
  background: #2563eb;
}

.activity-dot--delete {
  background: #dc2626;
}

.activity-body {
  flex: 1;
  min-width: 0;
}

.activity-text {
  font-size: 12px;
  color: var(--text-primary, #23202e);
  line-height: 1.5;
}

.activity-time {
  font-size: 10.5px;
  color: var(--text-secondary, #6b6880);
  margin-top: 2px;
}

/* ═══ 排行号码 ═══ */
.rank-no {
  width: 22px;
  height: 22px;
  border-radius: 6px;
  display: grid;
  place-items: center;
  font-size: 11px;
  font-weight: 700;
  background: var(--border-soft, #f0ecf8);
  color: var(--text-secondary, #6b6880);
  flex-shrink: 0;
  font-variant-numeric: tabular-nums;
}

.rank-no--1 {
  background: linear-gradient(135deg, #fbbf24, #f59e0b);
  color: #fff;
}

.rank-no--2 {
  background: linear-gradient(135deg, #cbd5e1, #94a3b8);
  color: #fff;
}

.rank-no--3 {
  background: linear-gradient(135deg, #fb923c, #ea580c);
  color: #fff;
}

/* ═══ 响应式 ═══ */
@media (max-width: 1080px) {
  .kpi-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }

  .chart-row {
    grid-template-columns: 1fr;
  }

  .three-col {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .kpi--hero {
    grid-column: span 2;
  }
}
</style>
