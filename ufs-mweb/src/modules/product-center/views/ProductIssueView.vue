<script setup lang="ts">
// [重写] P6 发行管理（PAGE_SPEC v1.0.2 P6 / API_CONTRACT v1.0.3 §3.9）
// 第三轮：行内动作统一走 POST /v2/products/{id}/actions/{actionCode}
//   · 动作只来自后端 allowedActions，不再按状态兜底渲染
//   · 成立/失败按契约补齐 issueId + establishedAt/amount、failReason
//   · 失败 P01100 的 guardErrors 由 GuardErrorAlert 渲染
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { issueApi, productApi, approvalFlowApi } from '@/modules/product-center/api/product-center'
import { v2Api } from '@/modules/product-center/api/v2'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import type { ApprovalFlow } from '@/modules/product-center/types/approval'
import type { AllowedAction } from '@/modules/product-center/types/v2'
import type { ProductIssue, ProductIssueSaveReq } from '@/modules/product-center/types/issue'
import type { Product } from '@/modules/product-center/types/product'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'
import DatePicker from '@/components/DatePicker.vue'
import AmountInput from '@/components/AmountInput.vue'
import { formatAmount, formatRate } from '@/utils/format'

/* ==================== 发行前准入（v2.0.0 新增集中入口） ==================== */
const lifecycleDict = useDict('LIFECYCLE_STAGE')
const approvalDict = useDict('APPROVAL_STATUS')
const preIssueProducts = ref<Product[]>([])
const preIssueLoading = ref(false)
const flows = ref<ApprovalFlow[]>([])
const showFlowModal = ref(false)
const pendingProductId = ref('')
const pendingProductName = ref('')

/** 候选产品：不传生命周期条件，改为 state-batch 里下发 submit-pre-issuance 动作的产品 */
async function loadPreIssueProducts() {
  preIssueLoading.value = true
  try {
    const res = await productApi.page({ pageNum: 1, pageSize: 20 } as never)
    const list = res.records ?? []
    const ids = list.map((p) => p.id)
    if (!ids.length) {
      preIssueProducts.value = []
      return
    }
    const stateRes = await v2Api.stateBatch(ids)
    const stateMap = stateRes.data ?? {}
    preIssueProducts.value = list.filter((p) =>
      (stateMap[p.id]?.allowedActions ?? []).some((a) => a.code === 'submit-pre-issuance'),
    )
  } catch {
    preIssueProducts.value = []
  } finally {
    preIssueLoading.value = false
  }
}

async function loadFlows() {
  try {
    const res = await approvalFlowApi.page({ pageNum: '1', pageSize: '100', bizType: 'PRODUCT_ISSUE' })
    flows.value = res.records ?? []
  } catch {
    flows.value = []
  }
}

/** 发行前审批：材料完整性由后端 guard 校验，前端只负责选择审批流 */
function startPreIssueApproval(product: Product) {
  pendingProductId.value = product.id
  pendingProductName.value = product.productName
  showFlowModal.value = true
  if (flows.value.length === 0) void loadFlows()
}

async function submitPreIssueWithFlow(flow: ApprovalFlow) {
  showFlowModal.value = false
  const productId = pendingProductId.value
  if (!productId) return
  const stateRes = await v2Api.state(productId)
  const st = stateRes.data
  const action = st?.allowedActions?.find((a) => a.code === 'submit-pre-issuance')
  if (!st || !action) {
    toastError('当前状态未下发「提交发行前审批」动作')
    return
  }
  const result = await run(productId, action, {
    expectedVersion: st.version,
    params: { flowId: flow.id, paramVersionId: st.currentParamVersion?.versionId },
    silent: true,
  })
  if (!result.ok) return
  const instanceCode = result.response?.approvalInstance?.instanceCode
  toastSuccess(instanceCode ? `已提交发行前审批：${instanceCode}` : '已提交发行前审批')
  await loadPreIssueProducts()
}

/* ==================== 字典 ==================== */
const issueStatusDict = useDict('ISSUE_LIFECYCLE_STATUS')
const complianceDict = useDict('COMPLIANCE_STATUS')
const issueModeDict = useDict('ISSUE_MODE')
const issueTargetDict = useDict('ISSUE_TARGET_TYPE')
const channelDict = useDict('SALE_CHANNEL')

/* ==================== 列表 ==================== */
const { rows, total, pageNum, pageSize, loading, error, query, load, search } =
  useTable<ProductIssue, { issueName: string; productId: string; issueStatus: string }>({
    initialQuery: { issueName: '', productId: '', issueStatus: '' },
    fetcher: (q) =>
      issueApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        issueName: q.issueName || undefined,
        productId: q.productId || undefined,
        issueStatus: q.issueStatus || undefined,
      }),
  })

/* ==================== 状态计数 ==================== */
const statusCount = ref<Record<string, string>>({})

async function loadStatusCount() {
  try {
    const res = await issueApi.statusCount()
    statusCount.value = res.data.counts ?? {}
  } catch {
    statusCount.value = {}
  }
}

/** 状态 Tab 完全由 ISSUE_LIFECYCLE_STATUS 字典驱动，计数按字典值取 statusCount */
const statusTabs = computed(() => [
  { key: '', label: '全部', count: statusCount.value['ALL'] || String(total.value) },
  ...issueStatusDict.items.value.map((it) => ({
    key: it.value,
    label: it.label,
    count: statusCount.value[it.value] || '0',
  })),
])

/* ==================== 表格列 ==================== */
const columns: Column[] = [
  { key: 'issueCode', title: '批次编码', width: 130 },
  { key: 'issueName', title: '批次名称' },
  { key: 'productName', title: '关联产品', width: 160 },
  { key: 'issueAmount', title: '发行金额', width: 120, slot: true },
  { key: 'subscribedAmount', title: '已认购', width: 110, slot: true },
  { key: 'rate', title: '利率', width: 80, slot: true },
  { key: 'raisePeriod', title: '募集期', width: 180, slot: true },
  { key: 'issueStatus', title: '状态', width: 90, slot: true },
  { key: 'complianceStatus', title: '合规', width: 90, slot: true },
  { key: 'actions', title: '操作', width: 200, slot: true },
]

/** 字典 theme 为 string，StatusTag 仅接受 5 个语义值 */
function asTheme(theme: string): StatusTheme {
  return theme as StatusTheme
}

/** 行内动作：动作只能来自后端 allowedActions */
function rowActions(row: ProductIssue): AllowedAction[] {
  return (row as ProductIssue & { allowedActions?: AllowedAction[] }).allowedActions ?? []
}

/* ==================== 统一动作（契约 §2.4 / §3） ==================== */
const { submitting, guardErrors, run } = useProductAction()

/** 行数据带 version 时直接使用，否则先查产品 state 取乐观锁版本 */
async function resolveExpectedVersion(row: ProductIssue): Promise<number | null> {
  const version = (row as ProductIssue & { version?: number }).version
  if (typeof version === 'number') return version
  try {
    const res = await v2Api.state(row.productId)
    return res.data?.version ?? null
  } catch (e) {
    toastError((e as Error).message || '获取产品版本失败，请重试')
    return null
  }
}

async function onRowAction(row: ProductIssue, action: AllowedAction) {
  // 期次类动作需带上批次 ID；成立/失败另需日期或原因（契约 §3）
  const params: Record<string, unknown> = {}
  if (action.code.startsWith('issue-')) params.issueId = row.id

  if (action.code === 'issue-establish') {
    const today = new Date().toISOString().slice(0, 10)
    const input = window.prompt('请输入成立日期 yyyy-MM-dd', today)
    if (input === null) return
    const establishedAt = input.trim()
    if (!establishedAt) return
    params.establishedAt = establishedAt
    const amount = window.prompt('请输入成立金额（可选，留空则不传）', row.issueAmount || '')
    if (amount && amount.trim()) params.amount = amount.trim()
  }

  if (action.code === 'issue-fail') {
    const input = window.prompt('请输入发行失败原因')
    if (input === null) return
    const failReason = input.trim()
    if (!failReason) return
    params.failReason = failReason
  }

  const expectedVersion = await resolveExpectedVersion(row)
  if (expectedVersion == null) return

  const res = await run(row.productId, action, { expectedVersion, params })
  if (!res.ok) return
  await load()
  await loadStatusCount()
}

/* ==================== 状态 Tab 切换 ==================== */
function changeStatus(key: string) {
  query.issueStatus = key
  pageNum.value = 1
  load()
}

/* ==================== 新建/编辑 Modal ==================== */
const showModal = ref(false)
const editingId = ref('')
const saving = ref(false)
const productList = ref<Product[]>([])

const formData = reactive<{
  issueName: string
  productId: string
  issueMode: string
  targetType: string
  issueAmount: string
  rate: string
  raiseStartDate: string
  raiseEndDate: string
  maturityDate: string
  channelCodes: string[]
}>({
  issueName: '',
  productId: '',
  issueMode: 'PUBLIC',
  targetType: 'ALL',
  issueAmount: '',
  rate: '',
  raiseStartDate: '',
  raiseEndDate: '',
  maturityDate: '',
  channelCodes: [],
})

async function loadProducts() {
  try {
    // TODO(第三轮：候选产品改由 /v2/products/state-batch 过滤，前端不再传生命周期条件)
    const res = await productApi.page({ pageNum: '1', pageSize: '200' })
    productList.value = res.records ?? []
  } catch {
    productList.value = []
  }
}

function openCreate() {
  editingId.value = ''
  Object.assign(formData, {
    issueName: '',
    productId: '',
    issueMode: 'PUBLIC',
    targetType: 'ALL',
    issueAmount: '',
    rate: '',
    raiseStartDate: '',
    raiseEndDate: '',
    maturityDate: '',
    channelCodes: [],
  })
  showModal.value = true
  void loadProducts()
}

async function handleSave() {
  if (!formData.issueName || !formData.productId || !formData.issueAmount) {
    toastError('请填写批次名称、选择产品并填写金额')
    return
  }
  saving.value = true
  try {
    const req: ProductIssueSaveReq = {
      issueName: formData.issueName,
      productId: formData.productId,
      issueMode: formData.issueMode,
      targetType: formData.targetType,
      issueAmount: formData.issueAmount,
      rate: formData.rate,
      raiseStartDate: formData.raiseStartDate,
      raiseEndDate: formData.raiseEndDate,
      maturityDate: formData.maturityDate,
      channelCodes: formData.channelCodes,
    }
    if (editingId.value) {
      await issueApi.update(editingId.value, req)
      toastSuccess('更新成功')
    } else {
      await issueApi.create(req)
      toastSuccess('创建成功')
    }
    showModal.value = false
    load()
    loadStatusCount()
  } catch (e) {
    toastError((e as Error).message || '保存失败')
  } finally {
    saving.value = false
  }
}

function toggleChannel(code: string) {
  const idx = formData.channelCodes.indexOf(code)
  if (idx >= 0) formData.channelCodes.splice(idx, 1)
  else formData.channelCodes.push(code)
}

/* ==================== 初始化 ==================== */
const router = useRouter()
const { success: toastSuccess, error: toastError } = useMessage()

onMounted(() => {
  void loadStatusCount()
  void loadProducts()
  void loadPreIssueProducts()
})

watch(() => query.issueStatus, () => {
  load()
})
</script>

<template>
  <div class="au-page issue-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">发行与准入管理</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 个发行批次</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-ghost" type="button" @click="router.push({ name: 'product-approval' })">
          审批中心
        </button>
        <button class="au-btn-primary" type="button" @click="openCreate">+ 新建批次</button>
      </div>
    </header>

    <!-- 发行前准入（发行准备期产品集中提交发行前审批） -->
    <section class="pre-issue">
      <div class="pre-issue__head">
        <h2 class="pre-issue__title">发行前准入</h2>
        <span class="pre-issue__hint">
          仅发行准备期产品可提交；提交前由后端校验参数、1 份说明书 + 9 大附件、额度与合规材料
        </span>
      </div>
      <div v-if="preIssueLoading" class="pre-issue__empty">加载中…</div>
      <div v-else-if="preIssueProducts.length === 0" class="pre-issue__empty">
        暂无发行准备期的产品
      </div>
      <ul v-else class="pre-issue__list">
        <li v-for="p in preIssueProducts" :key="p.id" class="pre-issue__item">
          <div class="pre-issue__name">
            <b>{{ p.productName }}</b>
            <span class="pre-issue__code">{{ p.productCode }}</span>
          </div>
          <span class="pre-issue__state">
            {{ lifecycleDict.labelOf(p.lifecycleStage) || p.lifecycleStage }}
            · 审批 {{ approvalDict.labelOf(p.approvalStatus) || p.approvalStatus }}
          </span>
          <button class="au-btn-ghost" type="button" @click="startPreIssueApproval(p)">
            提交发行前审批
          </button>
        </li>
      </ul>
    </section>

    <!-- 状态 Tab -->
    <nav class="status-tabs">
      <button v-for="tab in statusTabs" :key="tab.key" class="status-tab"
        :class="{ active: query.issueStatus === tab.key }" type="button" @click="changeStatus(tab.key)">
        {{ tab.label }}<span class="status-tab__count">{{ tab.count }}</span>
      </button>
    </nav>

    <form class="filter-bar" @submit.prevent="search">
      <div class="filter-bar__field filter-bar__field--grow">
        <input v-model="query.issueName" class="filter-input" placeholder="搜索批次名称" />
      </div>
      <div class="filter-bar__actions">
        <button class="au-btn-primary" type="submit">查询</button>
      </div>
    </form>

    <!-- 动作前置条件未满足：只渲染后端 guardErrors -->
    <GuardErrorAlert
      v-if="guardErrors.length"
      :errors="guardErrors"
      title="动作前置条件未满足"
      compact
    />

    <DataTable :loading="loading" :error="error" :columns="columns" :data="rows" empty-text="暂无发行批次" @retry="load">
      <template #cell-issueAmount="{ row }">{{ formatAmount(row.issueAmount) }}</template>
      <template #cell-subscribedAmount="{ row }">{{ formatAmount(row.subscribedAmount) }}</template>
      <template #cell-rate="{ row }">{{ formatRate(row.rate) }}</template>
      <template #cell-raisePeriod="{ row }">
        <span class="cell-mono">{{ row.raiseStartDate }} ~ {{ row.raiseEndDate }}</span>
      </template>
      <template #cell-issueStatus="{ row }">
        <StatusTag :theme="asTheme(issueStatusDict.themeOf(row.issueStatus))">
          {{ issueStatusDict.labelOf(row.issueStatus) || '—' }}
        </StatusTag>
      </template>
      <template #cell-complianceStatus="{ row }">
        <StatusTag :theme="asTheme(complianceDict.themeOf(row.complianceStatus))">
          {{ complianceDict.labelOf(row.complianceStatus) || '—' }}
        </StatusTag>
      </template>
      <template #cell-actions="{ row }">
        <div class="row-actions">
          <template v-if="rowActions(row).length">
            <button v-for="a in rowActions(row)" :key="a.code" class="link-btn" type="button"
              :disabled="!a.enabled || submitting" :title="a.enabled ? '' : (a.message || a.reasonCode || '')"
              @click="onRowAction(row, a)">
              {{ a.label }}
            </button>
          </template>
          <span v-else>—</span>
        </div>
      </template>
    </DataTable>

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>

    <!-- 新建/编辑弹窗 -->
    <Modal v-model:open="showModal" :title="editingId ? '编辑发行批次' : '新建发行批次'" width="720px">
      <div class="form-grid">
        <FormItem label="批次名称" required>
          <input v-model="formData.issueName" class="form-input" placeholder="如 2026Q1 定期存款批次" />
        </FormItem>
        <FormItem label="关联产品" required>
          <select v-model="formData.productId" class="form-input">
            <option value="">请选择产品</option>
            <option v-for="p in productList" :key="p.id" :value="p.id">
              {{ p.productName }}（{{ p.productCode }}）
            </option>
          </select>
        </FormItem>
        <FormItem label="发行方式">
          <DictSelect v-model="formData.issueMode" dict-code="ISSUE_MODE" placeholder="请选择" />
        </FormItem>
        <FormItem label="发行对象">
          <DictSelect v-model="formData.targetType" dict-code="ISSUE_TARGET_TYPE" placeholder="请选择" />
        </FormItem>
        <FormItem label="发行金额（元）" required>
          <AmountInput v-model="formData.issueAmount" placeholder="0.00" />
        </FormItem>
        <FormItem label="执行利率（%）">
          <input v-model="formData.rate" class="form-input" type="number" step="0.01" />
        </FormItem>
        <FormItem label="募集开始日">
          <DatePicker v-model="formData.raiseStartDate" />
        </FormItem>
        <FormItem label="募集结束日">
          <DatePicker v-model="formData.raiseEndDate" />
        </FormItem>
        <FormItem label="到期日">
          <DatePicker v-model="formData.maturityDate" />
        </FormItem>
        <FormItem label="销售渠道" class="full">
          <div class="checkbox-row">
            <label v-for="c in channelDict.items.value" :key="c.value || c.code" class="checkbox-item">
              <input type="checkbox" :checked="formData.channelCodes.includes(c.value || c.code)"
                @change="toggleChannel(c.value || c.code)" />
              {{ c.label }}
            </label>
          </div>
        </FormItem>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="saving" @click="handleSave">
          {{ saving ? '保存中…' : '保存' }}
        </button>
      </template>
    </Modal>

    <!-- 发行前审批流程选择 -->
    <Modal v-model:open="showFlowModal" title="提交发行前审批" width="520px">
      <p class="flow-modal__tip">
        产品：<b>{{ pendingProductName }}</b>。请选择发行前审批流程。
      </p>
      <div v-if="flows.length === 0" class="flow-modal__empty">暂无可用审批流程，请先在审批流程中配置</div>
      <ul v-else class="flow-modal__list">
        <li v-for="flow in flows" :key="flow.id" class="flow-modal__item">
          <div>
            <b>{{ flow.flowName }}</b>
            <span class="flow-modal__code">{{ flow.flowCode }}</span>
          </div>
          <button class="au-btn-primary" type="button" @click="submitPreIssueWithFlow(flow)">提交</button>
        </li>
      </ul>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showFlowModal = false">取消</button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.issue-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}

/* 发行前准入 */
.pre-issue {
  margin-top: 8px;
  padding: 14px 18px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-panel, 6px);
}

.pre-issue__head {
  display: flex;
  align-items: baseline;
  gap: 12px;
  flex-wrap: wrap;
}

.pre-issue__title {
  margin: 0;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.pre-issue__hint {
  font-size: 11.5px;
  color: var(--text-tertiary, #8a8699);
}

.pre-issue__empty {
  padding: 14px 0 4px;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.pre-issue__list {
  margin: 10px 0 0;
  padding: 0;
  list-style: none;
}

.pre-issue__item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 9px 0;
  border-top: 1px dashed var(--border, rgba(124, 92, 220, 0.12));
  flex-wrap: wrap;
}

.pre-issue__name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: var(--text-primary, #23202e);
}

.pre-issue__code {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.pre-issue__state {
  flex: 1;
  font-size: 11.5px;
  color: var(--text-secondary, #5a5a7a);
}

.flow-modal__tip {
  margin: 0 0 12px;
  font-size: 12.5px;
  color: var(--text-secondary, #5a5a7a);
}

.flow-modal__empty {
  padding: 12px 0;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.flow-modal__list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.flow-modal__item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-top: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  font-size: 12.5px;
}

.flow-modal__code {
  margin-left: 8px;
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}


.status-tabs {
  display: flex;
  gap: 2px;
  padding: 3px;
  background: rgba(107, 63, 191, 0.04);
  border-radius: 9px;
  margin: 20px 0 12px;
  overflow-x: auto;
}

.status-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 14px;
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

.status-tab.active {
  background: var(--bg-panel, #fff);
  color: var(--primary, #6c5ce7);
  font-weight: 600;
  border-color: var(--border-strong, #d5cfe3);
}

.status-tab__count {
  font-size: 10px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.status-tab.active .status-tab__count {
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
  color: var(--primary, #6c5ce7);
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.filter-bar__field--grow {
  flex: 1 1 260px;
  min-width: 220px;
}

.filter-input {
  width: 100%;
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

.filter-bar__actions {
  display: flex;
  gap: 8px;
}

.cell-mono {
  font-variant-numeric: tabular-nums;
  font-size: 11.5px;
  color: var(--text-secondary, #5a5a7a);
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

.link-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

/* 弹窗表单 */
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.form-grid .full {
  grid-column: 1 / -1;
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

.checkbox-row {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  padding: 6px 0;
}

.checkbox-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  color: var(--text-secondary, #5a5a7a);
  cursor: pointer;
}
</style>
