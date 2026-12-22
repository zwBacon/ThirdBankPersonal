<script setup lang="ts">
// [第 2 轮] 产品台账
// 数据：基础行仍走旧分页读接口；当页状态由 POST /v2/products/state-batch 一次取齐（禁止逐行）
// 展示：颜色 / 文案全部来自字典（useDict），动作全部来自 state.allowedActions
// 写动作：统一动作接口 POST /v2/products/{id}/actions/{code}（§2.4），版本取行 state.version
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { useProductStateBatch } from '@/modules/product-center/composables/useProductState'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import { productApi } from '@/modules/product-center/api/product-center'
import { catalogApi } from '@/modules/product-center/api/catalog'
import type { Product, ProductPageQuery } from '@/modules/product-center/types/product'
import type { AllowedAction } from '@/modules/product-center/types/v2'
import type { CatalogNode } from '@/modules/product-center/types/catalog'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'
import { formatDateTime } from '@/utils/format'
import { DICT_KEYS, ROUTE_NAMES } from '@/utils/constants'

const router = useRouter()

/* ==================== 分页列表（旧读接口，本轮不动） ==================== */
const { rows, total, pageNum, pageSize, loading, error, query, load, search, reset } =
  useTable<Product, ProductPageQuery>({
    initialQuery: {
      productName: '',
      productType: '',
      productCatalogId: '',
      currencyCode: '',
      riskLevel: '',
    },
    fetcher: (q) => productApi.page(q),
  })

/* ==================== 整页状态（state-batch 一次覆盖当页） ==================== */
const pageStates = useProductStateBatch()

watch(rows, (list) => {
  void pageStates.load(
    list.map((r) => r.productCode),
    { withIssue: 1, withChannel: 1 },
  )
})

function stateOf(productCode: string) {
  return pageStates.get(productCode)
}

/* ==================== 字典（文案 / 颜色唯一来源） ==================== */
const typeDict = useDict(DICT_KEYS.PRODUCT_TYPE)
const lifecycleDict = useDict('LIFECYCLE_STAGE')
const approvalTypeDict = useDict('APPROVAL_TYPE')
const approvalStatusDict = useDict('APPROVAL_STATUS')
const listingDict = useDict('GLOBAL_LISTING_STATUS')
const salesDict = useDict('SALES_STATUS')
const paramVersionStatusDict = useDict('PARAM_VERSION_STATUS')

/** 字典 theme 为 string，StatusTag 仅接受 5 个语义值 */
function asTheme(theme: string): StatusTheme {
  return theme as StatusTheme
}

/* ==================== 单元格文案（仅拼装，不做状态判断） ==================== */
function approvalText(productCode: string): string {
  const c = stateOf(productCode)?.currentApproval
  if (!c) return ''
  return [approvalTypeDict.labelOf(c.type), approvalStatusDict.labelOf(c.status)]
    .filter(Boolean)
    .join(' · ')
}

function channelText(productCode: string): string {
  const c = stateOf(productCode)?.channelPublishSummary
  if (!c) return '—'
  return `${c.published ?? 0} / ${c.total ?? 0}`
}

function issueText(productCode: string): string {
  const i = stateOf(productCode)?.issueSummary
  if (!i) return '—'
  return `总 ${i.total ?? 0} / 在募 ${i.raising ?? 0} / 已成立 ${i.established ?? 0}`
}

function versionOf(row: Product): number | undefined {
  return stateOf(row.productCode)?.version ?? row.version
}


/* ==================== 产品目录 ==================== */
const catalogOptions = ref<CatalogNode[]>([])
function flattenCatalogs(nodes: CatalogNode[], depth = 0): Array<{ id: string; label: string }> {
  const out: Array<{ id: string; label: string }> = []
  for (const node of nodes) {
    out.push({ id: node.id, label: `${'　'.repeat(depth)}${node.catalogName}` })
    if (node.children?.length) out.push(...flattenCatalogs(node.children, depth + 1))
  }
  return out
}
const flatCatalogOptions = computed(() => flattenCatalogs(catalogOptions.value))

async function loadCatalogs() {
  try {
    const res = await catalogApi.tree()
    catalogOptions.value = res.data ?? []
  } catch {
    catalogOptions.value = []
  }
}

/* ==================== 高级筛选展开 ==================== */
const showAdvanced = ref(false)

/* ==================== 勾选 ==================== */
const selectedIds = ref<string[]>([])

/* ==================== 动作（只消费后端下发的 allowedActions） ==================== */
function rowActions(id: string): AllowedAction[] {
  return stateOf(id)?.allowedActions ?? []
}

/** 整页批量动作：动作码取交集，每行都 enabled 才可点 */
const batchActions = computed<AllowedAction[]>(() => {
  const list = rows.value
  if (!list.length) return []
  const perRow = list.map((row) => stateOf(row.productCode)?.allowedActions ?? [])
  const result: AllowedAction[] = []
  for (const action of perRow[0] ?? []) {
    const sameCode = perRow.map((actions) => actions.find((a) => a.code === action.code))
    if (sameCode.some((a) => !a)) continue
    const allEnabled = sameCode.every((a) => a?.enabled)
    const blocked = sameCode.find((a) => a && !a.enabled)
    result.push({
      ...action,
      enabled: allEnabled,
      message: allEnabled ? action.message : blocked?.message ?? action.message,
      reasonCode: allEnabled ? action.reasonCode : blocked?.reasonCode ?? action.reasonCode,
    })
  }
  return result
})

function actionTitle(action: AllowedAction): string {
  return action.enabled ? '' : action.message || action.reasonCode || ''
}

const { submitting, guardErrors, run } = useProductAction()
const { success: toastSuccess, warning: toastWarning } = useMessage()

/** 动作成功后刷新当页状态与列表（版本号以最新状态为准） */
async function refreshAfterAction() {
  await pageStates.load(
    rows.value.map((r) => r.id),
    { withIssue: 1, withChannel: 1 },
  )
  await load()
}

/** 行内动作：版本号取当前行的 state.version */
async function onAction(productId: string, action: AllowedAction) {
  const result = await run(productId, action, { expectedVersion: stateOf(productId)?.version })
  if (result.ok) await refreshAfterAction()
}

/**
 * 批量动作：对选中行逐个执行（无选中则整个当页），每行各自的 version。
 * reason 只收集一次并复用到每一行，避免逐行弹窗。
 */
async function onBatchAction(action: AllowedAction) {
  if (!action.enabled || submitting.value) return
  const targets = selectedIds.value.length
    ? rows.value.filter((row) => selectedIds.value.includes(row.id))
    : rows.value.slice()
  if (!targets.length) return

  let reason: string | undefined
  if ((action.requiredParams ?? []).includes('reason')) {
    const text = window.prompt(`请填写「${action.label}」原因`)
    if (text === null) return
    if (!text.trim()) {
      toastWarning('请填写原因后再执行')
      return
    }
    reason = text.trim()
  }

  // 批量只确认一次；逐行执行时关闭各自确认框
  if (action.confirm) {
    const confirmText = `确认对 ${targets.length} 个产品执行「${action.label}」？`
    if (!window.confirm(confirmText)) return
  }
  const rowAction: AllowedAction = { ...action, confirm: false }

  let okCount = 0
  let failCount = 0
  for (const row of targets) {
    const result = await run(row.productCode, rowAction, {
      expectedVersion: stateOf(row.productCode)?.version,
      reason,
      silent: true,
    })
    if (result.ok) okCount += 1
    else failCount += 1
  }

  if (okCount > 0) toastSuccess(`${action.label}成功 ${okCount} 个产品`)
  if (failCount > 0) toastWarning(`${failCount} 个产品执行失败，请查看阻断原因后重试`)
  if (okCount > 0) await refreshAfterAction()
}

/* ==================== 表格列 ==================== */
const columns: Column[] = [
  { key: 'productCode', title: '产品编码', width: 130 },
  { key: 'productName', title: '产品名称', width: 170 },
  { key: 'productCatalogName', title: '所属目录', width: 130, slot: true },
  { key: 'productType', title: '类型', width: 80, slot: true },
  { key: 'lifecycleStage', title: '生命周期阶段', width: 110, slot: true },
  { key: 'currentApproval', title: '当前审批', width: 110, slot: true },
  { key: 'listingSales', title: '上下架 / 销售', width: 150, slot: true },
  { key: 'channelPublish', title: '渠道发布', width: 100, slot: true },
  { key: 'issueSummary', title: '期次汇总', width: 200, slot: true },
  { key: 'blockingNode', title: '阻塞环节', width: 220, slot: true },
  { key: 'paramVersion', title: '当前参数版本', width: 40, slot: true },
  { key: 'lastOperatedAt', title: '最近操作时间', width: 160, slot: true },
  { key: 'actions', title: '操作', width: 220, slot: true },
]

/* ==================== 导航 ==================== */
function goCreate() {
  router.push({ name: ROUTE_NAMES.PRODUCT_CREATE })
}

function goDetail(row: Product) {
  router.push({ name: ROUTE_NAMES.PRODUCT_DETAIL, params: { id: row.id } })
}

/** 编辑草稿：按原编码回到新建页继续编辑，直到正式提交 */
function goEditDraft(row: Product) {
  router.push({ name: ROUTE_NAMES.PRODUCT_CREATE, query: { id: row.id } })
}

/** 是否草稿产品（productStatus=DRAFT，兼容三维状态 approvalStatus=DRAFT） */
function isDraftRow(row: Product): boolean {
  return row.productStatus === 'DRAFT' || String(row.approvalStatus ?? '') === 'DRAFT'
}

function onRowDblClick(row: Product) {
  goDetail(row)
}

/* ==================== 查询 / 重置 ==================== */
function onSearch() {
  search()
}

function onReset() {
  reset()
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  void loadCatalogs()
})
</script>

<template>
  <div class="au-page list-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">产品台账</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 个产品</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-ghost" type="button" @click="showAdvanced = !showAdvanced">
          {{ showAdvanced ? '收起筛选' : '展开筛选' }}
        </button>
        <button class="au-btn-primary" type="button" @click="goCreate">新建产品</button>
      </div>
    </header>

    <!-- 基础筛选 -->
    <form class="filter-bar" @submit.prevent="onSearch">
      <div class="filter-bar__field filter-bar__field--grow">
        <input v-model="query.productName" class="filter-input" type="text" placeholder="搜索产品名称 / 产品编码"
          autocomplete="off" />
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.productType" :dict-code="DICT_KEYS.PRODUCT_TYPE" placeholder="产品类型" clearable />
      </div>
      <div class="filter-bar__field">
        <select v-model="query.productStatus" class="filter-input filter-select">
          <option value="">全部状态</option>
          <option value="DRAFT">草稿</option>
          <option value="PENDING_REVIEW">待审核</option>
          <option value="REVIEWED">已审核</option>
          <option value="PENDING_ISSUE">待发行</option>
          <option value="ISSUING">发行中</option>
          <option value="ON_SALE">在售</option>
          <option value="SUSPENDED">暂停</option>
          <option value="OFF_SHELF">已下架</option>
          <option value="ARCHIVED">已归档</option>
        </select>
      </div>
      <div class="filter-bar__field">
        <select v-model="query.productCatalogId" class="filter-input filter-select">
          <option value="">全部目录</option>
          <option v-for="opt in flatCatalogOptions" :key="opt.id" :value="opt.id">{{ opt.label }}</option>
        </select>
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.currencyCode" dict-code="CURRENCY" placeholder="币种" clearable />
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.riskLevel" :dict-code="DICT_KEYS.RISK_LEVEL" placeholder="风险等级" clearable />
      </div>
      <div class="filter-bar__actions">
        <button class="au-btn-primary" type="submit">查询</button>
        <button class="au-btn-ghost" type="button" @click="onReset">重置</button>
      </div>
    </form>

    <!-- 高级筛选 -->
    <div v-if="showAdvanced" class="filter-bar filter-bar--advanced">
      <div class="filter-bar__field">
        <input v-model="query.minAmountMin" class="filter-input" placeholder="起存金额下限" />
      </div>
      <div class="filter-bar__field">
        <input v-model="query.minAmountMax" class="filter-input" placeholder="起存金额上限" />
      </div>
      <div class="filter-bar__field">
        <input v-model="query.salesRegion" class="filter-input" placeholder="销售区域" />
      </div>
      <div class="filter-bar__field">
        <input v-model="query.customerSegment" class="filter-input" placeholder="客群定位" />
      </div>
      <div class="filter-bar__actions">
        <button class="au-btn-primary" type="button" @click="onSearch">应用筛选</button>
      </div>
    </div>

    <!-- 批量操作栏（按钮与可用性全部来自整页 allowedActions 交集） -->
    <div v-if="selectedIds.length > 0" class="batch-bar">
      <span class="batch-bar__info">已选 <b>{{ selectedIds.length }}</b> 项</span>
      <div class="batch-bar__actions">
        <button v-for="action in batchActions" :key="action.code" class="au-btn-ghost" type="button"
          :disabled="!action.enabled || submitting" :title="actionTitle(action)" @click="onBatchAction(action)">
          {{ action.label }}
        </button>
        <button class="au-btn-text" type="button" @click="selectedIds = []">清空选择</button>
      </div>
      <!-- 批量执行被阻断原因（P01100 guardErrors），只渲染后端文案 -->
      <GuardErrorAlert v-if="guardErrors.length" class="batch-bar__guard" :errors="guardErrors" title="执行被阻断" compact />
    </div>

    <!-- 行内动作被阻断原因；批量栏展示时由批量栏承担，避免重复 -->
    <GuardErrorAlert v-if="guardErrors.length && !selectedIds.length" class="list-guard" :errors="guardErrors"
      title="执行被阻断" compact />

    <!-- 数据表 -->
    <div class="table-wrap">
      <DataTable :loading="loading" :error="error" :columns="columns" :data="rows" :selection="selectedIds"
        empty-text="暂无产品数据" @update:selection="(v) => (selectedIds = v)" @row-dblclick="onRowDblClick" @retry="load">
        <template #cell-productName="{ row }">
          <span class="cell-name-wrap">
            <button class="cell-name" type="button" @click="goDetail(row)">{{ row.productName }}</button>
            <span v-if="isDraftRow(row)" class="draft-tag">草稿</span>
          </span>
        </template>
        <template #cell-productCatalogName="{ row }">
          <span class="cell-soft">{{ row.productCatalogName || '—' }}</span>
        </template>
        <template #cell-productType="{ row }">
          <span class="cell-soft">{{ typeDict.labelOf(row.productType) || '—' }}</span>
        </template>
        <template #cell-lifecycleStage="{ row }">
          <StatusTag v-if="stateOf(row.productCode)?.lifecycleStage"
            :theme="asTheme(lifecycleDict.themeOf(stateOf(row.productCode)?.lifecycleStage))">
            {{ lifecycleDict.labelOf(stateOf(row.productCode)?.lifecycleStage) }}
          </StatusTag>
          <span v-else class="cell-soft">—</span>
        </template>
        <template #cell-currentApproval="{ row }">
          <StatusTag v-if="stateOf(row.productCode)?.currentApproval"
            :theme="asTheme(approvalStatusDict.themeOf(stateOf(row.productCode)?.currentApproval?.status))">
            {{ approvalText(row.productCode) }}
          </StatusTag>
          <span v-else class="cell-soft">—</span>
        </template>
        <template #cell-listingSales="{ row }">
          <div class="state-inline">
            <StatusTag v-if="stateOf(row.productCode)?.globalListingStatus"
              :theme="asTheme(listingDict.themeOf(stateOf(row.productCode)?.globalListingStatus))">
              {{ listingDict.labelOf(stateOf(row.productCode)?.globalListingStatus) }}
            </StatusTag>
            <StatusTag v-if="stateOf(row.productCode)?.salesStatus"
              :theme="asTheme(salesDict.themeOf(stateOf(row.productCode)?.salesStatus))">
              {{ salesDict.labelOf(stateOf(row.productCode)?.salesStatus) }}
            </StatusTag>
            <StatusTag v-if="stateOf(row.productCode)?.suspendFlag" theme="warning">暂停销售</StatusTag>
            <span v-if="!stateOf(row.productCode)?.globalListingStatus && !stateOf(row.productCode)?.salesStatus"
              class="cell-soft">—</span>
          </div>
        </template>
        <template #cell-channelPublish="{ row }">
          <span class="cell-soft">{{ channelText(row.productCode) }}</span>
        </template>
        <template #cell-issueSummary="{ row }">
          <span class="cell-soft">{{ issueText(row.productCode) }}</span>
        </template>
        <template #cell-blockingNode="{ row }">
          <span class="cell-soft">{{ row.blockingNode || '—' }}</span>
        </template>
        <template #cell-paramVersion="{ row }">
          <span v-if="versionOf(row) != null" class="cell-soft">V{{ versionOf(row) }}</span>
          <span v-else class="cell-soft">—</span>
        </template>
        <template #cell-lastOperatedAt="{ row }">
          <span class="cell-date">{{ formatDateTime(row.lastOperatedAt) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <button v-if="isDraftRow(row)" class="link-btn" type="button" :disabled="submitting" title="编辑草稿"
              @click="goEditDraft(row)">
              编辑草稿
            </button>
            <button v-for="action in rowActions(row.id)" :key="action.code" class="link-btn" type="button"
              :disabled="!action.enabled || submitting" :title="actionTitle(action)" @click="onAction(row.id, action)">
              {{ action.label }}
            </button>
            <span v-if="rowActions(row.id).length === 0 && !isDraftRow(row)" class="cell-soft">—</span>
          </div>
        </template>
      </DataTable>
    </div>

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>
  </div>
</template>

<style scoped>
.list-view {
  padding: 32px 36px 40px;
  max-width: 1440px;
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  margin-bottom: 12px;
}

.filter-bar--advanced {
  padding: 12px;
  margin-top: 8px;
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-radius: 8px;
  border-bottom: none;
}

.filter-bar__field {
  flex: 0 0 auto;
}

.filter-bar__field--grow {
  flex: 1 1 260px;
  min-width: 220px;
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
  min-width: 140px;
  font-family: inherit;
}

.filter-input::placeholder {
  color: var(--text-tertiary, #a5a1b3);
}

.filter-input:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.filter-select {
  min-width: 160px;
  padding-right: 28px;
  cursor: pointer;
}

.filter-bar__actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

/* 批量栏 */
.batch-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 16px;
  margin-bottom: 12px;
  background: var(--primary-soft, rgba(108, 92, 231, 0.06));
  border: 1px solid var(--primary, #6c5ce7);
  border-radius: 8px;
  flex-wrap: wrap;
}

.batch-bar__info {
  font-size: 12px;
  color: var(--text-secondary, #5a5a7a);
}

.batch-bar__info b {
  color: var(--primary, #6c5ce7);
  font-weight: 600;
}

.batch-bar__actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

/* 批量栏内的阻断原因占满整行 */
.batch-bar__guard {
  flex: 1 1 100%;
}

.list-guard {
  margin-bottom: 12px;
}

.batch-bar .au-btn-ghost:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* 表格 */
.table-wrap {
  margin-top: 4px;
}

.cell-soft {
  color: var(--text-secondary, #5f5b70);
}

.cell-date {
  font-variant-numeric: tabular-nums;
  color: var(--text-tertiary, #8a8699);
  font-size: 11.5px;
}

.cell-name {
  border: 0;
  background: transparent;
  padding: 0;
  font-size: inherit;
  font-family: inherit;
  text-align: left;
  color: var(--text-primary, #23202e);
  cursor: pointer;
}

.cell-name:hover {
  color: var(--primary, #6c5ce7);
}

.cell-name-wrap {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.draft-tag {
  flex-shrink: 0;
  padding: 1px 6px;
  font-size: 10px;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.06));
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 4px;
}

.state-inline {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.row-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.link-btn {
  border: 0;
  background: transparent;
  padding: 0;
  font-size: 12.5px;
  color: var(--primary, #6c5ce7);
  cursor: pointer;
  font-family: inherit;
}

.link-btn:hover {
  color: var(--primary-hover, #5a4dbb);
}

.link-btn:disabled {
  color: var(--text-tertiary, #a5a1b3);
  cursor: not-allowed;
}

.link-btn:disabled:hover {
  color: var(--text-tertiary, #a5a1b3);
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}
</style>
