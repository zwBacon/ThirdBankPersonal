<script setup lang="ts">
// [第 2–3 轮改造] 上下架管理
// 契约：动作、可用性、阻断原因全部来自 POST /v2/products/state-batch 的 allowedActions
//   · 动作统一走 POST /v2/products/{id}/actions/{actionCode}（useProductAction）
//   · 删除本地状态 Tab / 执行状态 theme 映射 / 前端必填判断
//   · 候选产品状态一次性批量获取，不再 pageSize=200 全量拉取后前端筛
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useProductStateBatch } from '@/modules/product-center/composables/useProductState'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import { shelfApi, productApi } from '@/modules/product-center/api/product-center'
import type { ShelfTask } from '@/modules/product-center/types/shelf'
import type { Product } from '@/modules/product-center/types/product'
import type { AllowedAction } from '@/modules/product-center/types/v2'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import Modal from '@/components/Modal.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import ProductStateCell from '@/modules/product-center/components/ProductStateCell.vue'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'

/* ==================== 字典 ==================== */
const shelfActionDict = useDict('SHELF_ACTION')
const unshelfReasonDict = useDict('UNSHELF_REASON')
const executeStatusDict = useDict('EXECUTE_STATUS')

/* ==================== 列表 ==================== */
const { rows, total, pageNum, pageSize, loading, error, query, load } =
  useTable<ShelfTask, { productId: string; actionType: string; executeStatus: string }>({
    initialQuery: { productId: '', actionType: '', executeStatus: '' },
    fetcher: (q) =>
      shelfApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        productId: q.productId || undefined,
        actionType: q.actionType || undefined,
        executeStatus: q.executeStatus || undefined,
      }),
  })

/* ==================== 行状态（批量） ==================== */
const listStates = useProductStateBatch()

watch(
  rows,
  (list) => {
    void listStates.load(list.map((r) => r.productId))
  },
  { immediate: true },
)

function stateOf(productId: string) {
  return listStates.get(productId) ?? null
}

function actionsOf(productId: string): AllowedAction[] {
  return listStates.get(productId)?.allowedActions ?? []
}

/* ==================== 表格列 ==================== */
const columns: Column[] = [
  { key: 'productCode', title: '产品编码', width: 130 },
  { key: 'productName', title: '产品名称' },
  { key: 'state', title: '产品状态', width: 300, slot: true },
  { key: 'actionType', title: '动作', width: 90, slot: true },
  { key: 'unshelfReason', title: '下架原因', width: 110, slot: true },
  { key: 'channels', title: '渠道', width: 140 },
  { key: 'effectiveDate', title: '生效日', width: 100 },
  { key: 'needApproval', title: '需审批', width: 80, slot: true },
  { key: 'executeStatus', title: '执行状态', width: 90, slot: true },
  { key: 'actions', title: '操作', width: 180, slot: true },
]

function changeFilter() {
  pageNum.value = 1
  load()
}

/* ==================== 产品动作弹窗 ==================== */
const showActionModal = ref(false)
const candidateLoading = ref(false)
const candidateRows = ref<Product[]>([])
const candidateStates = useProductStateBatch()

async function loadCandidates() {
  candidateLoading.value = true
  try {
    const res = await productApi.page({ pageNum: '1', pageSize: '20' })
    candidateRows.value = res.records ?? []
    await candidateStates.load(candidateRows.value.map((p) => p.id))
  } catch {
    candidateRows.value = []
  } finally {
    candidateLoading.value = false
  }
}

function openActionPanel() {
  showActionModal.value = true
  void loadCandidates()
}

/* ==================== 统一动作（§2.4） ==================== */
// 原因类动作（delist / suspend 等）由 composable 依据 requiredParams 自动提示，前端不拼文案
const { submitting, guardErrors, run } = useProductAction()

/**
 * 执行动作：POST /v2/products/{id}/actions/{actionCode}
 * 动作对象来自 allowedActions，expectedVersion 取该产品 state-batch 的 version
 */
async function onAction(productId: string, action: AllowedAction) {
  const expectedVersion =
    listStates.get(productId)?.version ?? candidateStates.get(productId)?.version
  const res = await run(productId, action, { expectedVersion })
  if (!res.ok) return

  // 成功后刷新两份 state-batch 与当页列表；弹窗保留，动作可用性随状态更新
  await Promise.all([
    listStates.load(rows.value.map((r) => r.productId)),
    candidateStates.load(candidateRows.value.map((p) => p.id)),
    load(),
  ])
}

/* ==================== 初始化 ==================== */
const router = useRouter()
</script>

<template>
  <div class="au-page shelf-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">上下架管理</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 个任务</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-primary" type="button" @click="openActionPanel">产品动作</button>
      </div>
    </header>

    <p class="rule-note">
      本页只控制产品<b>全局</b>状态；可执行动作、可用性与阻断原因均由后端 allowedActions 下发，
      前端不做状态判断。渠道可见性请在「渠道发布」中配置。
    </p>

    <div class="filter-bar">
      <DictSelect v-model="query.actionType" dict-code="SHELF_ACTION" placeholder="动作" clearable
        @change="changeFilter" />
      <DictSelect v-model="query.executeStatus" dict-code="EXECUTE_STATUS" placeholder="执行状态" clearable
        @change="changeFilter" />
    </div>

    <DataTable :loading="loading" :error="error" :columns="columns" :data="rows" empty-text="暂无任务"
      @retry="load">
      <template #cell-state="{ row }">
        <ProductStateCell dense :state="stateOf(row.productId)" />
      </template>
      <template #cell-actionType="{ row }">
        <StatusTag :theme="shelfActionDict.themeOf(row.actionType) as StatusTheme">
          {{ shelfActionDict.labelOf(row.actionType) || row.actionType }}
        </StatusTag>
      </template>
      <template #cell-unshelfReason="{ row }">
        <span class="cell-soft">
          {{ row.unshelfReason ? unshelfReasonDict.labelOf(row.unshelfReason) : '—' }}
        </span>
      </template>
      <template #cell-needApproval="{ row }">
        <span>{{ row.needApproval === 'TRUE' ? '是' : '否' }}</span>
      </template>
      <template #cell-executeStatus="{ row }">
        <StatusTag :theme="executeStatusDict.themeOf(row.executeStatus) as StatusTheme">
          {{ executeStatusDict.labelOf(row.executeStatus) || row.executeStatus }}
        </StatusTag>
      </template>
      <template #cell-actions="{ row }">
        <div class="row-actions">
          <button v-for="a in actionsOf(row.productId)" :key="a.code" class="link-btn" type="button"
            :disabled="!a.enabled || submitting" :title="a.enabled ? '' : (a.message || a.reasonCode || '')"
            @click="onAction(row.productId, a)">
            {{ a.label }}
          </button>
        </div>
      </template>
    </DataTable>

    <!-- 动作阻断原因：只渲染后端 guardErrors -->
    <GuardErrorAlert v-if="guardErrors.length" :errors="guardErrors" title="动作前置条件未满足"
      compact class="list-guard" />

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>

    <!-- 产品动作弹窗：动作与可用性全部来自 allowedActions -->
    <Modal v-model:open="showActionModal" title="产品动作" width="760px">
      <p class="modal-note">可执行动作与可用性由后端 allowedActions 下发，禁用项展示后端返回的原因。</p>
      <GuardErrorAlert v-if="guardErrors.length" :errors="guardErrors" title="动作前置条件未满足"
        class="modal-guard" />
      <div v-if="candidateLoading" class="modal-loading">加载中…</div>
      <div v-else class="candidate-list">
        <div v-for="p in candidateRows" :key="p.id" class="candidate-row">
          <div class="candidate-main">
            <div class="candidate-name">
              {{ p.productName }}<span class="candidate-code">{{ p.productCode }}</span>
            </div>
            <ProductStateCell dense :state="candidateStates.get(p.id) ?? null" />
          </div>
          <div class="row-actions">
            <button v-for="a in candidateStates.get(p.id)?.allowedActions ?? []" :key="a.code" class="link-btn"
              type="button" :disabled="!a.enabled || submitting"
              :title="a.enabled ? '' : (a.message || a.reasonCode || '')" @click="onAction(p.id, a)">
              {{ a.label }}
            </button>
          </div>
        </div>
        <div v-if="candidateRows.length === 0" class="modal-loading">暂无产品</div>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showActionModal = false">关闭</button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.shelf-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}

.rule-note {
  margin: 0 0 14px;
  padding: 9px 14px;
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--text-secondary, #5a5a7a);
  background: var(--primary-soft, rgba(108, 92, 231, 0.05));
  border-left: 3px solid var(--primary, #6c5ce7);
  border-radius: 4px;
}

.rule-note b {
  color: var(--text-primary, #23202e);
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin: 20px 0 12px;
}

.cell-soft {
  color: var(--text-secondary, #5f5b70);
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

.link-btn:disabled {
  color: var(--text-tertiary, #8a8699);
  cursor: not-allowed;
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

.list-guard {
  margin-top: 12px;
}

.modal-guard {
  margin-bottom: 12px;
}

.modal-note {
  margin: 0 0 12px;
  font-size: 12px;
  color: var(--text-secondary, #5f5b70);
}

.modal-loading {
  padding: 20px 0;
  text-align: center;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.candidate-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 420px;
  overflow-y: auto;
}

.candidate-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.14));
  border-radius: 6px;
}

.candidate-main {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.candidate-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.candidate-code {
  margin-left: 8px;
  font-size: 11px;
  font-weight: 400;
  color: var(--text-tertiary, #8a8699);
  font-family: monospace;
}
</style>
