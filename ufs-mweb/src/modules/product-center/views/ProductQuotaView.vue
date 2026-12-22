<script setup lang="ts">
// [重写 v2.1.0] 额度管理 · 冻结记录模型
// 变更：
//   ① 顶部操作区保留「调整额度」「冻结」；「释放」「确认占用」移入冻结记录行
//   ② 新增「冻结记录」区块，数据源 GET /product-quotas/{id}/freeze-records
//   ③ 四操作入参变更 + 统一响应 QuotaBalanceResp 用于刷新页面金额
//   ④ 视觉暂按现有风格，后续样式打磨（用户明示"样式那边会一起处理"）
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import { quotaApi, issueApi } from '@/modules/product-center/api/product-center'
import type { ProductIssue } from '@/modules/product-center/types/issue'
import type {
  QuotaDetail,
  QuotaAlloc,
  QuotaChangeLog,
  FreezeRecord,
  QuotaBalanceResp,
  AdjustReasonType,
} from '@/modules/product-center/types/quota'
import type { AppError } from '@/types/api'
import Loading from '@/components/Loading.vue'
import ErrorState from '@/components/ErrorState.vue'
import EmptyState from '@/components/EmptyState.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import AmountInput from '@/components/AmountInput.vue'
import { formatAmount, formatDateTime } from '@/utils/format'

const { success: toastSuccess, warning: toastWarning, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()

/* ==================== 状态 ==================== */
const selectedIssueId = ref('')
const issueList = ref<ProductIssue[]>([])
const quotaList = ref<QuotaDetail[]>([])
const selectedQuotaId = ref('')
const loading = ref(false)
const error = ref<AppError | null>(null)
const changeLogs = ref<QuotaChangeLog[]>([])

/* 冻结记录 */
const freezeRecords = ref<FreezeRecord[]>([])
const freezeLoading = ref(false)

/* ==================== 幂等号（requestNo） ==================== */
function genRequestNo(): string {
  return `req-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

/* ==================== 加载发行批次 ==================== */
async function loadIssues() {
  try {
    const res = await issueApi.page({ pageNum: '1', pageSize: '200' })
    issueList.value = res.records ?? []
    if (issueList.value.length > 0 && !selectedIssueId.value) {
      selectedIssueId.value = issueList.value[0]!.id
    }
  } catch {
    issueList.value = []
  }
}

/* ==================== 加载额度 ==================== */
async function loadQuotas() {
  if (!selectedIssueId.value) {
    quotaList.value = []
    return
  }
  loading.value = true
  error.value = null
  try {
    const res = await quotaApi.listByIssue(selectedIssueId.value)
    quotaList.value = res.data ?? []
    if (quotaList.value.length > 0 && !selectedQuotaId.value) {
      selectedQuotaId.value = quotaList.value[0]!.quota.id
      await loadChangeLogs()
      await loadFreezeRecords()
    }
  } catch (e) {
    error.value = e as AppError
    quotaList.value = []
  } finally {
    loading.value = false
  }
}

/* ==================== 加载变更日志 ==================== */
async function loadChangeLogs() {
  if (!selectedQuotaId.value) {
    changeLogs.value = []
    return
  }
  try {
    const res = await quotaApi.changeLogsByQuota(selectedQuotaId.value)
    changeLogs.value = res.data ?? []
  } catch {
    changeLogs.value = []
  }
}

/* ==================== 加载冻结记录 ==================== */
async function loadFreezeRecords() {
  if (!selectedQuotaId.value) {
    freezeRecords.value = []
    return
  }
  freezeLoading.value = true
  try {
    const res = await quotaApi.freezeRecords(selectedQuotaId.value)
    freezeRecords.value = res.data ?? []
  } catch {
    freezeRecords.value = []
  } finally {
    freezeLoading.value = false
  }
}

watch(selectedIssueId, () => {
  selectedQuotaId.value = ''
  void loadQuotas()
})

watch(selectedQuotaId, () => {
  void loadChangeLogs()
  void loadFreezeRecords()
})

/* ==================== 当前额度 ==================== */
const currentQuota = computed<QuotaDetail | null>(() => {
  return quotaList.value.find((q) => q.quota.id === selectedQuotaId.value) ?? null
})

const isWarning = computed(() => currentQuota.value?.warning === 'TRUE')

/* ==================== 统一刷新：接口返回最新余额 ==================== */
function applyBalance(resp: QuotaBalanceResp) {
  const hit = quotaList.value.find((q) => q.quota.id === resp.quotaId)
  if (!hit) return
  hit.quota.totalAmount = resp.totalAmount
  hit.quota.soldAmount = resp.soldAmount
  hit.quota.frozenAmount = resp.frozenAmount
  hit.remainingAmount = resp.remainingAmount
  // 预警标记由后端返回或前端重算，这里按 frozenAmount+总占比简单更新
  const total = Number(resp.totalAmount)
  const remain = Number(resp.remainingAmount)
  const warn = currentQuota.value?.quota.warnThreshold ?? '0'
  if (total > 0) {
    const remainPct = (remain / total) * 100
    hit.warning = remainPct < Number(warn) ? 'TRUE' : 'FALSE'
  }
}

/* ==================== 弹窗 1：调整额度 ==================== */
const showAdjustModal = ref(false)
const adjustForm = reactive<{
  adjustAmount: string
  reasonType: AdjustReasonType
  reason: string
}>({
  adjustAmount: '',
  reasonType: 'MARKETING',
  reason: '',
})

const adjustReasonOptions: { value: AdjustReasonType; label: string }[] = [
  { value: 'MARKETING', label: '营销' },
  { value: 'RISK', label: '风控' },
  { value: 'REGULATORY', label: '监管' },
  { value: 'OTHER', label: '其他' },
]

function openAdjust() {
  adjustForm.adjustAmount = ''
  adjustForm.reasonType = 'MARKETING'
  adjustForm.reason = ''
  showAdjustModal.value = true
}

async function handleAdjust() {
  if (!selectedQuotaId.value) return
  if (!adjustForm.adjustAmount) {
    toastWarning('请输入调整金额')
    return
  }
  if (adjustForm.reason.trim().length < 5 || adjustForm.reason.trim().length > 200) {
    toastWarning('原因需 5~200 字')
    return
  }
  await withSubmit(async () => {
    const res = await quotaApi.adjust(selectedQuotaId.value, {
      adjustAmount: adjustForm.adjustAmount,
      reasonType: adjustForm.reasonType,
      reason: adjustForm.reason.trim(),
      requestNo: genRequestNo(),
    })
    applyBalance(res.data)
    toastSuccess('额度调整成功')
    showAdjustModal.value = false
    await loadChangeLogs()
  })
}

/* ==================== 弹窗 2：冻结（occupy） ==================== */
const showOccupyModal = ref(false)
const occupyForm = reactive<{ amount: string; bizNo: string; reason: string }>({
  amount: '',
  bizNo: '',
  reason: '',
})

function openOccupy() {
  occupyForm.amount = ''
  occupyForm.bizNo = ''
  occupyForm.reason = ''
  showOccupyModal.value = true
}

async function handleOccupy() {
  if (!selectedQuotaId.value) return
  if (!occupyForm.amount) {
    toastWarning('请输入冻结金额')
    return
  }
  if (!occupyForm.bizNo.trim()) {
    toastWarning('请输入业务单号 bizNo')
    return
  }
  await withSubmit(async () => {
    const res = await quotaApi.occupy(selectedQuotaId.value, {
      amount: occupyForm.amount,
      bizNo: occupyForm.bizNo.trim(),
      reason: occupyForm.reason.trim() || undefined,
    })
    applyBalance(res.data)
    toastSuccess('冻结成功')
    showOccupyModal.value = false
    await loadFreezeRecords()
    await loadChangeLogs()
  })
}

/* ==================== 弹窗 3：释放（行内触发） ==================== */
const showReleaseModal = ref(false)
const releaseRecord = ref<FreezeRecord | null>(null)
const releaseForm = reactive<{ amount: string; reason: string }>({
  amount: '',
  reason: '',
})

function openRelease(row: FreezeRecord) {
  releaseRecord.value = row
  releaseForm.amount = row.remainingAmount
  releaseForm.reason = ''
  showReleaseModal.value = true
}

async function handleRelease() {
  if (!selectedQuotaId.value || !releaseRecord.value) return
  if (!releaseForm.amount) {
    toastWarning('请输入释放金额')
    return
  }
  if (!releaseForm.reason.trim()) {
    toastWarning('请输入释放原因')
    return
  }
  await withSubmit(async () => {
    const res = await quotaApi.release(selectedQuotaId.value, {
      amount: releaseForm.amount,
      bizNo: releaseRecord.value!.bizNo,
      reason: releaseForm.reason.trim(),
    })
    applyBalance(res.data)
    toastSuccess('释放成功')
    showReleaseModal.value = false
    await loadFreezeRecords()
    await loadChangeLogs()
  })
}

/* ==================== 弹窗 4：确认占用（行内触发） ==================== */
const showConfirmModal = ref(false)
const confirmRecord = ref<FreezeRecord | null>(null)
const confirmForm = reactive<{ amount: string; saleOrderNo: string; reason: string }>({
  amount: '',
  saleOrderNo: '',
  reason: '',
})

function openConfirm(row: FreezeRecord) {
  confirmRecord.value = row
  confirmForm.amount = row.remainingAmount
  confirmForm.saleOrderNo = ''
  confirmForm.reason = ''
  showConfirmModal.value = true
}

async function handleConfirm() {
  if (!selectedQuotaId.value || !confirmRecord.value) return
  if (!confirmForm.amount) {
    toastWarning('请输入确认金额')
    return
  }
  await withSubmit(async () => {
    const res = await quotaApi.confirm(selectedQuotaId.value, {
      amount: confirmForm.amount,
      bizNo: confirmRecord.value!.bizNo,
      saleOrderNo: confirmForm.saleOrderNo.trim() || undefined,
      reason: confirmForm.reason.trim() || undefined,
    })
    applyBalance(res.data)
    toastSuccess('确认占用成功')
    showConfirmModal.value = false
    await loadFreezeRecords()
    await loadChangeLogs()
  })
}

/* ==================== 冻结记录状态映射 ==================== */
function freezeStatusLabel(status: string): string {
  if (status === 'FROZEN') return '冻结中'
  if (status === 'PARTIAL') return '部分处理'
  if (status === 'CLOSED') return '已关闭'
  return status
}

/* ==================== 分配明细 ==================== */
const allocs = computed<QuotaAlloc[]>(() => currentQuota.value?.allocs ?? [])

/* ==================== 初始化 ==================== */
onMounted(async () => {
  await loadIssues()
  if (selectedIssueId.value) await loadQuotas()
})
</script>

<template>
  <div class="au-page quota-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="$router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">额度管理</span>
        <span class="au-breadcrumb-meta">按发行批次查看额度分配与使用情况</span>
      </nav>
      <div class="au-actions">
        <select v-model="selectedIssueId" class="filter-input" style="width: 260px">
          <option value="">请选择发行批次</option>
          <option v-for="i in issueList" :key="i.id" :value="i.id">
            {{ i.issueName }}（{{ i.issueCode }}）
          </option>
        </select>
      </div>
    </header>

    <Loading v-if="loading" text="加载额度数据…" />
    <ErrorState v-else-if="error" :error="error" @retry="loadQuotas" />
    <EmptyState v-else-if="quotaList.length === 0" title="该发行批次暂无额度配置" />

    <template v-else>
      <!-- 批次切换（多额度时） -->
      <nav v-if="quotaList.length > 1" class="quota-tabs">
        <button v-for="q in quotaList" :key="q.quota.id" class="quota-tab"
          :class="{ active: selectedQuotaId === q.quota.id }" type="button" @click="selectedQuotaId = q.quota.id">
          额度 #{{ q.quota.id.slice(-4) }}
          <span class="quota-tab__count">¥{{ formatAmount(q.quota.totalAmount) }}</span>
        </button>
      </nav>

      <template v-if="currentQuota">
        <!-- 3 大数字 -->
        <section class="quota-kpi" :class="{ 'is-warning': isWarning }">
          <div class="quota-kpi__item">
            <div class="quota-kpi__label">总额度</div>
            <div class="quota-kpi__value">{{ formatAmount(currentQuota.quota.totalAmount) }}</div>
          </div>
          <div class="quota-kpi__item">
            <div class="quota-kpi__label">已售 + 冻结</div>
            <div class="quota-kpi__value quota-kpi__value--warn">
              {{ formatAmount(currentQuota.quota.soldAmount) }}
              <span class="quota-kpi__sub">+ {{ formatAmount(currentQuota.quota.frozenAmount) }}</span>
            </div>
          </div>
          <div class="quota-kpi__item">
            <div class="quota-kpi__label">
              剩余可用
              <span v-if="isWarning" class="quota-kpi__alert">⚠ 低于预警线</span>
            </div>
            <div class="quota-kpi__value" :class="{ 'quota-kpi__value--danger': isWarning }">
              {{ formatAmount(currentQuota.remainingAmount) }}
            </div>
            <div class="quota-kpi__hint">预警阈值：{{ currentQuota.quota.warnThreshold }}%</div>
          </div>
        </section>

        <!-- 操作区（v2.1.0：仅留 adjust + occupy） -->
        <div class="quota-actions">
          <button class="au-btn-ghost" type="button" @click="openAdjust">调整额度</button>
          <button class="au-btn-ghost" type="button" @click="openOccupy">冻结</button>
        </div>

        <!-- 冻结记录（v2.1.0 新增） -->
        <section class="section-block">
          <div class="section-block__head">
            <h2 class="section-title">冻结记录</h2>
            <span class="section-hint">共 {{ freezeRecords.length }} 条 · 仅显示未关闭</span>
          </div>
          <Loading v-if="freezeLoading" />
          <EmptyState v-else-if="freezeRecords.length === 0" title="暂无冻结记录" />
          <table v-else class="data-table">
            <thead>
              <tr>
                <th>业务单号</th>
                <th style="text-align: right">冻结金额</th>
                <th style="text-align: right">已确认</th>
                <th style="text-align: right">已释放</th>
                <th style="text-align: right">剩余可操作</th>
                <th>状态</th>
                <th>原因</th>
                <th>创建时间</th>
                <th style="width: 160px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in freezeRecords" :key="r.id">
                <td class="cell-mono">{{ r.bizNo }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatAmount(r.freezeAmount) }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatAmount(r.confirmedAmount) }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatAmount(r.releasedAmount) }}</td>
                <td class="cell-mono" style="text-align: right; font-weight: 600">
                  {{ formatAmount(r.remainingAmount) }}
                </td>
                <td>
                  <span class="freeze-tag" :class="`is-${r.status.toLowerCase()}`">
                    {{ freezeStatusLabel(r.status) }}
                  </span>
                </td>
                <td class="cell-soft">{{ r.reason || '-' }}</td>
                <td class="cell-mono">{{ formatDateTime(r.createdAt) }}</td>
                <td>
                  <div class="row-actions">
                    <button class="link-btn" type="button" @click="openRelease(r)">释放</button>
                    <button class="link-btn success" type="button" @click="openConfirm(r)">确认占用</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </section>

        <!-- 分配明细 -->
        <section class="section-block">
          <div class="section-block__head">
            <h2 class="section-title">分配明细</h2>
          </div>
          <EmptyState v-if="allocs.length === 0" title="暂无分配记录" />
          <table v-else class="data-table">
            <thead>
              <tr>
                <th>类型</th>
                <th>对象编码</th>
                <th>对象名称</th>
                <th style="text-align: right">总额度</th>
                <th style="text-align: right">已售</th>
                <th style="text-align: right">冻结</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="a in allocs" :key="a.id">
                <td>{{ a.allocType === 'CHANNEL' ? '渠道' : '分行' }}</td>
                <td class="cell-mono">{{ a.allocTargetCode }}</td>
                <td>{{ a.allocTargetName }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatAmount(a.totalAmount) }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatAmount(a.soldAmount) }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatAmount(a.frozenAmount) }}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <!-- 变更日志 -->
        <section class="section-block">
          <div class="section-block__head">
            <h2 class="section-title">额度变更日志</h2>
          </div>
          <EmptyState v-if="changeLogs.length === 0" title="暂无变更记录" />
          <table v-else class="data-table">
            <thead>
              <tr>
                <th>变更描述</th>
                <th style="text-align: right">原总额</th>
                <th style="text-align: right">新总额</th>
                <th style="text-align: right">变更金额</th>
                <th>审批状态</th>
                <th>操作人</th>
                <th>时间</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="log in changeLogs" :key="log.id">
                <td>{{ log.changeDesc }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatAmount(log.oldTotal) }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatAmount(log.newTotal) }}</td>
                <td class="cell-mono" style="text-align: right">{{ formatAmount(log.changeAmount) }}</td>
                <td>{{ log.approvalStatus }}</td>
                <td>{{ log.createdBy }}</td>
                <td class="cell-mono">{{ formatDateTime(log.createdAt) }}</td>
              </tr>
            </tbody>
          </table>
        </section>
      </template>
    </template>

    <!-- ========== 弹窗 1：调整额度 ========== -->
    <Modal v-model:open="showAdjustModal" title="调整额度" width="480px">
      <FormItem label="调整金额（元）" required>
        <AmountInput v-model="adjustForm.adjustAmount" placeholder="正数上调，负数下调" />
      </FormItem>
      <FormItem label="原因类型" required>
        <select v-model="adjustForm.reasonType" class="form-input">
          <option v-for="opt in adjustReasonOptions" :key="opt.value" :value="opt.value">
            {{ opt.label }}
          </option>
        </select>
      </FormItem>
      <FormItem label="原因（5~200 字）" required>
        <textarea v-model="adjustForm.reason" class="form-input" rows="3" placeholder="如：市场利率下行，需上调额度应对竞争"></textarea>
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showAdjustModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleAdjust">
          {{ submitting ? '提交中…' : '确认' }}
        </button>
      </template>
    </Modal>

    <!-- ========== 弹窗 2：冻结 ========== -->
    <Modal v-model:open="showOccupyModal" title="冻结额度" width="480px">
      <FormItem label="冻结金额（元）" required>
        <AmountInput v-model="occupyForm.amount" placeholder="0.00" />
      </FormItem>
      <FormItem label="业务单号 bizNo" required>
        <input v-model="occupyForm.bizNo" class="form-input" placeholder="幂等键，唯一即可" />
      </FormItem>
      <FormItem label="原因（可选）">
        <textarea v-model="occupyForm.reason" class="form-input" rows="2" placeholder="如：大客户认购冻结"></textarea>
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showOccupyModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleOccupy">
          {{ submitting ? '提交中…' : '确认冻结' }}
        </button>
      </template>
    </Modal>

    <!-- ========== 弹窗 3：释放 ========== -->
    <Modal v-model:open="showReleaseModal" title="释放额度" width="480px">
      <FormItem label="业务单号 bizNo（只读）">
        <input :value="releaseRecord?.bizNo" class="form-input" readonly />
      </FormItem>
      <FormItem :label="`释放金额（上限 ${formatAmount(releaseRecord?.remainingAmount)}）`" required>
        <AmountInput v-model="releaseForm.amount" :max="releaseRecord?.remainingAmount" />
      </FormItem>
      <FormItem label="释放原因" required>
        <textarea v-model="releaseForm.reason" class="form-input" rows="2" placeholder="请输入释放原因"></textarea>
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showReleaseModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleRelease">
          {{ submitting ? '提交中…' : '确认释放' }}
        </button>
      </template>
    </Modal>

    <!-- ========== 弹窗 4：确认占用 ========== -->
    <Modal v-model:open="showConfirmModal" title="确认占用" width="480px">
      <FormItem label="业务单号 bizNo（只读）">
        <input :value="confirmRecord?.bizNo" class="form-input" readonly />
      </FormItem>
      <FormItem :label="`确认金额（上限 ${formatAmount(confirmRecord?.remainingAmount)}）`" required>
        <AmountInput v-model="confirmForm.amount" :max="confirmRecord?.remainingAmount" />
      </FormItem>
      <FormItem label="销售单号（可选）">
        <input v-model="confirmForm.saleOrderNo" class="form-input" placeholder="可选" />
      </FormItem>
      <FormItem label="备注（可选）">
        <textarea v-model="confirmForm.reason" class="form-input" rows="2" placeholder="可选"></textarea>
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showConfirmModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleConfirm">
          {{ submitting ? '提交中…' : '确认占用' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
/* v2.1.0：新增区块头 + 状态标签 + 行内按钮；其余沿用 v1.0 样式 */
.quota-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}

.page-title {
  margin: 0;
  font-size: 22px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.page-sub {
  margin: 6px 0 0;
  font-size: 12.5px;
  color: var(--text-tertiary, #8a8699);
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

.quota-tabs {
  display: flex;
  gap: 4px;
  padding: 3px;
  margin-bottom: 16px;
  background: rgba(107, 63, 191, 0.04);
  border-radius: 9px;
  overflow-x: auto;
}

.quota-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 14px;
  border-radius: 7px;
  font-size: 11.5px;
  font-weight: 500;
  color: var(--text-secondary, #5a5a7a);
  background: none;
  border: 1px solid transparent;
  cursor: pointer;
  white-space: nowrap;
  font-family: inherit;
}

.quota-tab.active {
  background: var(--bg-panel, #fff);
  color: var(--primary, #6c5ce7);
  border-color: var(--border-strong, #d5cfe3);
  font-weight: 600;
}

.quota-tab__count {
  font-size: 10.5px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

/* KPI */
.quota-kpi {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
  margin-bottom: 20px;
  padding: 20px 24px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
}

.quota-kpi.is-warning {
  border-color: rgba(220, 38, 38, 0.35);
  background: rgba(220, 38, 38, 0.02);
}

.quota-kpi__item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.quota-kpi__label {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary, #5a5a7a);
}

.quota-kpi__alert {
  padding: 1px 6px;
  font-size: 10px;
  background: rgba(220, 38, 38, 0.12);
  color: #dc2626;
  border-radius: 4px;
}

.quota-kpi__value {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
  line-height: 1.1;
}

.quota-kpi__value--warn {
  color: #d97706;
}

.quota-kpi__value--danger {
  color: #dc2626;
}

.quota-kpi__sub {
  font-size: 13px;
  font-weight: 400;
  color: var(--text-tertiary, #8a8699);
  margin-left: 4px;
}

.quota-kpi__hint {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}

.quota-actions {
  display: flex;
  gap: 8px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

/* 区块 */
.section-block {
  margin-bottom: 24px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
  padding: 16px 20px;
}

.section-block__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 14px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.08));
}

.section-title {
  margin: 0;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.section-hint {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.data-table th {
  text-align: left;
  padding: 8px 10px;
  font-size: 11px;
  font-weight: 600;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  white-space: nowrap;
}

.data-table td {
  padding: 8px 10px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.06));
  color: var(--text-primary, #23202e);
}

.cell-mono {
  font-variant-numeric: tabular-nums;
  color: var(--text-secondary, #5a5a7a);
}

.cell-soft {
  color: var(--text-tertiary, #8a8699);
  font-size: 11.5px;
}

/* 冻结记录状态标签 */
.freeze-tag {
  display: inline-block;
  padding: 1px 8px;
  border-radius: 10px;
  font-size: 10.5px;
  font-weight: 600;
}

.freeze-tag.is-frozen {
  background: rgba(217, 119, 6, 0.10);
  color: #d97706;
}

.freeze-tag.is-partial {
  background: rgba(108, 92, 231, 0.10);
  color: var(--primary, #6c5ce7);
}

.freeze-tag.is-closed {
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #8a8699);
}

/* 行内按钮 */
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

.link-btn.success {
  color: #16a34a;
}

/* 弹窗内表单 */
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

.form-input:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

textarea.form-input {
  height: auto;
  padding: 8px 12px;
  resize: vertical;
  line-height: 1.5;
}

.form-input[readonly] {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: default;
}
</style>
