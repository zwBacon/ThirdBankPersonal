<script setup lang="ts">
// [重写] P10 到期管理（PAGE_SPEC v1.0.2 P10 / API_CONTRACT v1.0.3 §3.14）
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import { expireApi } from '@/modules/product-center/api/product-center'
import type {
  ExpireRecord,
  ExpireSummary,
  ExpireCalendar,
} from '@/modules/product-center/types/expire'
import type { AppError } from '@/types/api'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import AmountInput from '@/components/AmountInput.vue'
import EmptyState from '@/components/EmptyState.vue'
import { formatAmount, formatDate } from '@/utils/format'
import { EXPIRE_LEVEL_LABEL, type ExpireLevel } from '@/utils/constants'

const router = useRouter()
const { success: toastSuccess, warning: toastWarning, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()

/* ==================== 字典 ==================== */
const expireLevelDict = useDict('EXPIRE_LEVEL')
const sendStatusDict = useDict('SEND_STATUS')

/* ==================== 列表 ==================== */
const { rows, total, pageNum, pageSize, loading, error, query, load, search } =
  useTable<ExpireRecord, {
    productId: string
    expireLevel: string
    handledFlag: string
    expireDateStart: string
    expireDateEnd: string
    keyword: string
  }>({
    initialQuery: {
      productId: '',
      expireLevel: '',
      handledFlag: '',
      expireDateStart: '',
      expireDateEnd: '',
      keyword: '',
    },
    fetcher: (q) =>
      expireApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        productId: q.productId || undefined,
        expireLevel: q.expireLevel || undefined,
        handledFlag: q.handledFlag || undefined,
        expireDateStart: q.expireDateStart || undefined,
        expireDateEnd: q.expireDateEnd || undefined,
        keyword: q.keyword || undefined,
      }),
  })

/* ==================== Summary ==================== */
const summary = ref<ExpireSummary | null>(null)

async function loadSummary() {
  try {
    const res = await expireApi.summary({})
    summary.value = res.data ?? null
  } catch {
    summary.value = null
  }
}

/* ==================== 日历 ==================== */
const calendarDays = ref<ExpireCalendar['days']>([])
const calendarYear = ref(String(new Date().getFullYear()))
const calendarMonth = ref(String(new Date().getMonth() + 1).padStart(2, '0'))

async function loadCalendar() {
  try {
    const res = await expireApi.calendar({
      year: calendarYear.value,
      month: calendarMonth.value,
    })
    calendarDays.value = res.data?.days ?? []
  } catch {
    calendarDays.value = []
  }
}

watch([calendarYear, calendarMonth], () => void loadCalendar())

/* ==================== 表格列 ==================== */
const columns: Column[] = [
  { key: 'productCode', title: '产品编码', width: 130 },
  { key: 'productName', title: '产品名称' },
  { key: 'expireDate', title: '到期日期', width: 110, slot: true },
  { key: 'daysLeft', title: '剩余天数', width: 90, slot: true },
  { key: 'expireLevel', title: '等级', width: 80, slot: true },
  { key: 'amount', title: '金额', width: 120, slot: true },
  { key: 'customerCount', title: '客户数', width: 80 },
  { key: 'handledFlag', title: '状态', width: 90, slot: true },
  { key: 'actions', title: '操作', width: 220, slot: true },
]

function levelTheme(level: string): StatusTheme {
  if (level === 'URGENT') return 'danger'
  if (level === 'IMPORTANT') return 'warning'
  return 'success'
}

/* ==================== 生成预警 ==================== */
const showGenerateModal = ref(false)
const generateDays = ref('30')

function openGenerate() {
  generateDays.value = '30'
  showGenerateModal.value = true
}

async function handleGenerate() {
  await withSubmit(async () => {
    const res = await expireApi.generate({ daysAhead: generateDays.value })
    toastSuccess(`生成完成，共 ${res.data.count} 条`)
    showGenerateModal.value = false
    load()
    loadSummary()
    loadCalendar()
  })
}

/* ==================== 标记处理 ==================== */
async function handleMark(row: ExpireRecord) {
  await withSubmit(async () => {
    await expireApi.handle(row.id)
    toastSuccess('已标记处理')
    load()
    loadSummary()
  })
}

/* ==================== 提醒 ==================== */
const showRemindModal = ref(false)
const remindRow = ref<ExpireRecord | null>(null)
const remindChannels = ref('SMS,APP_PUSH')

function openRemind(row: ExpireRecord) {
  remindRow.value = row
  remindChannels.value = 'SMS,APP_PUSH'
  showRemindModal.value = true
}

async function handleRemind() {
  if (!remindRow.value) return
  await withSubmit(async () => {
    const res = await expireApi.remind(remindRow.value!.id, {
      channels: remindChannels.value,
    })
    toastSuccess(`提醒完成：发送 ${res.data.sentCount}，成功 ${res.data.successCount}`)
    showRemindModal.value = false
  })
}

/* ==================== 续作 ==================== */
const showRenewModal = ref(false)
const renewRow = ref<ExpireRecord | null>(null)
const renewForm = reactive({ renewType: 'MANUAL', renewAmount: '', renewRate: '' })

function openRenew(row: ExpireRecord) {
  renewRow.value = row
  renewForm.renewType = 'MANUAL'
  renewForm.renewAmount = row.amount || ''
  renewForm.renewRate = ''
  showRenewModal.value = true
}

async function handleRenew() {
  if (!renewRow.value) return
  if (!renewForm.renewAmount) {
    toastWarning('请输入续作金额')
    return
  }
  await withSubmit(async () => {
    const res = await expireApi.renew(renewRow.value!.id, {
      renewType: renewForm.renewType,
      renewAmount: renewForm.renewAmount,
      renewRate: renewForm.renewRate || undefined,
    })
    toastSuccess(`续作成功，记录 ID：${res.data.id}`)
    showRenewModal.value = false
    load()
  })
}

/* ==================== 删除 ==================== */
async function handleDelete(row: ExpireRecord) {
  if (!window.confirm('确认删除该到期记录？')) return
  await withSubmit(async () => {
    await expireApi.remove(row.id)
    toastSuccess('删除成功')
    load()
    loadSummary()
  })
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  void loadSummary()
  void loadCalendar()
})
</script>

<template>
  <div class="au-page expire-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">到期管理</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 条记录</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-primary" type="button" @click="openGenerate">生成预警记录</button>
      </div>
    </header>

    <!-- 6 KPI -->
    <section v-if="summary" class="kpi-row">
      <div class="kpi">
        <div class="kpi__label">7 天内到期</div>
        <div class="kpi__value kpi__value--danger">{{ summary.d7Count }}</div>
      </div>
      <div class="kpi">
        <div class="kpi__label">15 天内到期</div>
        <div class="kpi__value kpi__value--warn">{{ summary.d15Count }}</div>
      </div>
      <div class="kpi">
        <div class="kpi__label">30 天内到期</div>
        <div class="kpi__value kpi__value--info">{{ summary.d30Count }}</div>
      </div>
      <div class="kpi">
        <div class="kpi__label">到期总金额</div>
        <div class="kpi__value">{{ formatAmount(summary.totalAmount) }}</div>
      </div>
      <div class="kpi">
        <div class="kpi__label">涉及客户</div>
        <div class="kpi__value">{{ summary.totalCustomers }}</div>
      </div>
      <div class="kpi">
        <div class="kpi__label">紧急预警</div>
        <div class="kpi__value kpi__value--danger">{{ summary.urgentCount }}</div>
      </div>
    </section>

    <!-- 筛选 -->
    <form class="filter-bar" @submit.prevent="search">
      <DictSelect v-model="query.expireLevel" dict-code="EXPIRE_LEVEL" placeholder="全部等级" clearable />
      <select v-model="query.handledFlag" class="filter-input">
        <option value="">全部状态</option>
        <option value="FALSE">未处理</option>
        <option value="TRUE">已处理</option>
      </select>
      <input v-model="query.expireDateStart" class="filter-input" type="date" />
      <input v-model="query.expireDateEnd" class="filter-input" type="date" />
      <input v-model="query.keyword" class="filter-input" placeholder="产品编码 / 名称" />
      <button class="au-btn-primary" type="submit">查询</button>
    </form>

    <!-- 表格 -->
    <DataTable :loading="loading" :error="error" :columns="columns" :data="rows" empty-text="暂无到期记录" @retry="load">
      <template #cell-expireDate="{ row }">{{ formatDate(row.expireDate) }}</template>
      <template #cell-daysLeft="{ row }">
        <span :class="Number(row.daysLeft) <= 7 ? 'text-danger' : ''">{{ row.daysLeft }} 天</span>
      </template>
      <template #cell-expireLevel="{ row }">
        <StatusTag :theme="levelTheme(row.expireLevel)">
          {{ EXPIRE_LEVEL_LABEL[row.expireLevel as ExpireLevel] ?? row.expireLevel }}
        </StatusTag>
      </template>
      <template #cell-amount="{ row }">{{ formatAmount(row.amount) }}</template>
      <template #cell-handledFlag="{ row }">
        <span :class="row.handledFlag === 'TRUE' ? 'text-success' : 'text-muted'">
          {{ row.handledFlag === 'TRUE' ? '已处理' : '未处理' }}
        </span>
      </template>
      <template #cell-actions="{ row }">
        <div class="row-actions">
          <button v-if="row.handledFlag === 'FALSE'" class="link-btn" type="button" @click="handleMark(row)">
            标记处理
          </button>
          <button class="link-btn" type="button" @click="openRemind(row)">提醒</button>
          <button class="link-btn" type="button" @click="openRenew(row)">续作</button>
          <button class="link-btn danger" type="button" @click="handleDelete(row)">删除</button>
        </div>
      </template>
    </DataTable>

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>

    <!-- 日历 -->
    <section class="calendar-section">
      <div class="section-head">
        <h2 class="section-title">到期日历</h2>
        <div class="calendar-controls">
          <select v-model="calendarYear" class="filter-input">
            <option v-for="y in ['2025', '2026', '2027']" :key="y" :value="y">{{ y }} 年</option>
          </select>
          <select v-model="calendarMonth" class="filter-input">
            <option v-for="m in 12" :key="m" :value="String(m).padStart(2, '0')">{{ m }} 月</option>
          </select>
        </div>
      </div>
      <EmptyState v-if="calendarDays.length === 0" title="该月无到期记录" />
      <div v-else class="calendar-grid">
        <div v-for="day in calendarDays" :key="day.date" class="cal-day"
          :class="`level-${String(day.maxLevel).toLowerCase()}`">
          <span class="cal-date">{{ formatDate(day.date) }}</span>
          <span class="cal-count">{{ day.count }} 笔</span>
          <span class="cal-amount">{{ formatAmount(day.amount) }}</span>
          <span class="cal-products">{{ day.productNames.slice(0, 2).join('、') }}</span>
        </div>
      </div>
    </section>

    <!-- 生成弹窗 -->
    <Modal v-model:open="showGenerateModal" title="生成预警记录" width="420px">
      <FormItem label="生成未来多少天的预警">
        <input v-model="generateDays" class="form-input" type="number" min="1" max="365" />
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showGenerateModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleGenerate">
          {{ submitting ? '生成中…' : '确认生成' }}
        </button>
      </template>
    </Modal>

    <!-- 提醒弹窗 -->
    <Modal v-model:open="showRemindModal" title="提醒客户" width="420px">
      <FormItem label="提醒渠道（逗号分隔）">
        <input v-model="remindChannels" class="form-input" placeholder="SMS,APP_PUSH" />
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showRemindModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleRemind">
          {{ submitting ? '发送中…' : '确认发送' }}
        </button>
      </template>
    </Modal>

    <!-- 续作弹窗 -->
    <Modal v-model:open="showRenewModal" title="发起续作" width="480px">
      <FormItem label="续作类型">
        <select v-model="renewForm.renewType" class="form-input">
          <option value="MANUAL">手动</option>
          <option value="AUTO">自动</option>
        </select>
      </FormItem>
      <FormItem label="续作金额">
        <AmountInput v-model="renewForm.renewAmount" />
      </FormItem>
      <FormItem label="续作利率（%）">
        <input v-model="renewForm.renewRate" class="form-input" type="number" step="0.01" />
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showRenewModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleRenew">
          {{ submitting ? '提交中…' : '确认续作' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.expire-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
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
  font-size: 22px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
  line-height: 1.1;
}

.kpi__value--danger {
  color: #dc2626;
}

.kpi__value--warn {
  color: #d97706;
}

.kpi__value--info {
  color: #2563eb;
}

.filter-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
  align-items: center;
}

.filter-input {
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  font-size: 13px;
  color: var(--text-primary, #23202e);
  outline: none;
  font-family: inherit;
}

.text-success {
  color: #16a34a;
  font-weight: 500;
}

.text-danger {
  color: #dc2626;
  font-weight: 500;
}

.text-muted {
  color: var(--text-tertiary, #8a8699);
}

.row-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.link-btn {
  border: 0;
  background: transparent;
  padding: 0;
  font-size: 12px;
  color: var(--primary, #6c5ce7);
  cursor: pointer;
  font-family: inherit;
}

.link-btn.danger {
  color: #dc2626;
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

/* 日历 */
.calendar-section {
  margin-top: 32px;
  padding-top: 24px;
  border-top: 1px solid var(--border, rgba(124, 92, 220, 0.12));
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.section-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.calendar-controls {
  display: flex;
  gap: 8px;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 1px;
  background: var(--border, rgba(124, 92, 220, 0.12));
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
  overflow: hidden;
}

.cal-day {
  background: var(--bg-panel, #fff);
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-height: 90px;
  transition: background 0.15s;
}

.cal-day:hover {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
}

.cal-day.level-urgent {
  border-top: 3px solid #dc2626;
}

.cal-day.level-important {
  border-top: 3px solid #d97706;
}

.cal-day.level-normal {
  border-top: 3px solid #2563eb;
}

.cal-date {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.cal-count {
  font-size: 11px;
  color: var(--text-secondary, #5a5a7a);
}

.cal-amount {
  font-size: 12px;
  font-weight: 500;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.cal-products {
  font-size: 10.5px;
  color: var(--text-tertiary, #8a8699);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.form-input {
  width: 100%;
  height: 36px;
  padding: 0 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  color: var(--text-primary, #23202e);
  font-size: 13px;
  outline: none;
  box-sizing: border-box;
  font-family: inherit;
}
</style>
