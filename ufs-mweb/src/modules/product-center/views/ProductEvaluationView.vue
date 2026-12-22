<script setup lang="ts">
// 产品后评价
// 契约：GET /product-evaluations/page、POST /product-evaluations、POST /product-evaluations/{id}/trigger-action
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { productApi } from '@/modules/product-center/api/product-center'
import { evaluationApi } from '@/modules/product-center/api/evaluation'
import type {
  Evaluation,
  EvaluationConclusion,
  EvaluationPageQuery,
  EvaluationSaveReq,
} from '@/modules/product-center/types/evaluation'
import type { Product } from '@/modules/product-center/types/product'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import { formatDateTime } from '@/utils/format'
import { DICT_KEYS } from '@/utils/constants'

const router = useRouter()
const { success: toastSuccess, error: toastError } = useMessage()

const conclusionDict = useDict(DICT_KEYS.EVALUATION_CONCLUSION)

/* ==================== 列表 ==================== */
const { rows, total, pageNum, pageSize, loading, error, query, load, search, reset } =
  useTable<Evaluation, EvaluationPageQuery>({
    initialQuery: {
      productId: '',
      evaluationConclusion: '',
      evaluatePeriod: '',
    },
    fetcher: (q) => evaluationApi.page(q),
  })

/** useTable 的 rows 为内部断言的 Ref 形状，这里转成表格可展开的数据 */
const tableRows = computed(() => rows.value)

const columns: Column[] = [
  { key: 'productName', title: '产品名称' },
  { key: 'evaluateVersion', title: '评价版本', width: 100, slot: true },
  { key: 'evaluatePeriod', title: '评价期间', width: 110, slot: true },
  { key: 'goalAchievementRate', title: '目标达成率', width: 110, slot: true },
  { key: 'riskAdjustedReturn', title: '风险调整收益', width: 120, slot: true },
  { key: 'complaintRate', title: '投诉率', width: 100, slot: true },
  { key: 'customerFeedbackScore', title: '客户反馈得分', width: 120, slot: true },
  { key: 'evaluationConclusion', title: '评价结论', width: 110, slot: true },
  { key: 'triggerAction', title: '触发动作', width: 120, slot: true },
  { key: 'createdAt', title: '创建时间', width: 160, slot: true },
  { key: 'actions', title: '操作', width: 150, slot: true },
]

function conclusionTheme(conclusion: EvaluationConclusion): StatusTheme {
  if (conclusion === 'CONTINUE') return 'success'
  if (conclusion === 'OPTIMIZE') return 'warning'
  if (conclusion === 'EXIT') return 'danger'
  return 'default'
}

/* ==================== 产品下拉 ==================== */
const productList = ref<Product[]>([])

async function loadProducts() {
  try {
    const res = await productApi.page({ pageNum: 1, pageSize: 200 })
    productList.value = res.records ?? []
  } catch {
    productList.value = []
  }
}

/* ==================== 新增后评价 ==================== */
const showCreate = ref(false)
const creating = ref(false)
const createForm = reactive<{
  productId: string
  evaluatePeriod: string
  goalAchievementRate: string
  riskAdjustedReturn: string
  complaintRate: string
  customerFeedbackScore: string
  evaluationConclusion: string
  evaluationSummary: string
}>({
  productId: '',
  evaluatePeriod: '',
  goalAchievementRate: '',
  riskAdjustedReturn: '',
  complaintRate: '',
  customerFeedbackScore: '',
  evaluationConclusion: '',
  evaluationSummary: '',
})

function openCreate() {
  Object.assign(createForm, {
    productId: '',
    evaluatePeriod: '',
    goalAchievementRate: '',
    riskAdjustedReturn: '',
    complaintRate: '',
    customerFeedbackScore: '',
    evaluationConclusion: '',
    evaluationSummary: '',
  })
  showCreate.value = true
}

async function handleCreate() {
  if (!createForm.productId) {
    toastError('请选择产品')
    return
  }
  if (!createForm.evaluatePeriod) {
    toastError('请填写评价期间')
    return
  }
  if (!createForm.evaluationConclusion) {
    toastError('请选择评价结论')
    return
  }
  creating.value = true
  try {
    const req: EvaluationSaveReq = {
      productId: createForm.productId,
      evaluatePeriod: createForm.evaluatePeriod,
      goalAchievementRate: createForm.goalAchievementRate,
      riskAdjustedReturn: createForm.riskAdjustedReturn,
      complaintRate: createForm.complaintRate,
      customerFeedbackScore: createForm.customerFeedbackScore,
      evaluationConclusion: createForm.evaluationConclusion,
      evaluationSummary: createForm.evaluationSummary,
    }
    await evaluationApi.create(req)
    toastSuccess('后评价已创建')
    showCreate.value = false
    load()
  } catch (e) {
    toastError((e as Error).message || '创建失败')
  } finally {
    creating.value = false
  }
}

/* ==================== 查看详情 ==================== */
const showDetail = ref(false)
const detailRow = ref<Evaluation | null>(null)

function openDetail(row: Evaluation) {
  detailRow.value = row
  showDetail.value = true
}

/* ==================== 发起动作 ==================== */
const triggeringId = ref('')

async function handleTrigger(row: Evaluation) {
  if (!window.confirm(`确认对「${row.productName || row.productId}」发起动作？`)) return
  triggeringId.value = row.id
  try {
    const res = await evaluationApi.triggerAction(row.id)
    toastSuccess(res.data.triggerAction)
    load()
  } catch (e) {
    toastError((e as Error).message || '发起动作失败')
  } finally {
    triggeringId.value = ''
  }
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
  void loadProducts()
})
</script>

<template>
  <div class="au-page evaluation-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">产品后评价</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 条评价</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-primary" type="button" @click="openCreate">+ 新增后评价</button>
      </div>
    </header>

    <form class="filter-bar" @submit.prevent="onSearch">
      <div class="filter-bar__field">
        <select v-model="query.productId" class="filter-input filter-select">
          <option value="">全部产品</option>
          <option v-for="p in productList" :key="p.id" :value="p.id">
            {{ p.productCode }} · {{ p.productName }}
          </option>
        </select>
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.evaluationConclusion" :dict-code="DICT_KEYS.EVALUATION_CONCLUSION"
          placeholder="评价结论" clearable />
      </div>
      <div class="filter-bar__field">
        <input v-model="query.evaluatePeriod" class="filter-input" type="text" placeholder="评价期间"
          autocomplete="off" />
      </div>
      <div class="filter-bar__actions">
        <button class="au-btn-primary" type="submit">查询</button>
        <button class="au-btn-ghost" type="button" @click="onReset">重置</button>
      </div>
    </form>

    <div class="table-wrap">
      <DataTable :loading="loading" :error="error" :columns="columns" :data="tableRows" empty-text="暂无后评价数据"
        @retry="load">
        <template #cell-productName="{ row }">
          <span class="cell-soft">{{ row.productName || '—' }}</span>
        </template>
        <template #cell-evaluateVersion="{ row }">
          <span class="cell-soft">{{ row.evaluateVersion || '—' }}</span>
        </template>
        <template #cell-evaluatePeriod="{ row }">
          <span class="cell-soft">{{ row.evaluatePeriod || '—' }}</span>
        </template>
        <template #cell-goalAchievementRate="{ row }">
          <span class="cell-num">{{ row.goalAchievementRate || '—' }}</span>
        </template>
        <template #cell-riskAdjustedReturn="{ row }">
          <span class="cell-num">{{ row.riskAdjustedReturn || '—' }}</span>
        </template>
        <template #cell-complaintRate="{ row }">
          <span class="cell-num">{{ row.complaintRate || '—' }}</span>
        </template>
        <template #cell-customerFeedbackScore="{ row }">
          <span class="cell-num">{{ row.customerFeedbackScore || '—' }}</span>
        </template>
        <template #cell-evaluationConclusion="{ row }">
          <StatusTag :theme="conclusionTheme(row.evaluationConclusion)">
            {{ conclusionDict.labelOf(row.evaluationConclusion) || row.evaluationConclusion }}
          </StatusTag>
        </template>
        <template #cell-triggerAction="{ row }">
          <span class="cell-soft">{{ row.triggerAction }}</span>
        </template>
        <template #cell-createdAt="{ row }">
          <span class="cell-date">{{ formatDateTime(row.createdAt) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <button class="link-btn" type="button" @click="openDetail(row)">查看详情</button>
            <span class="link-sep" />
            <button class="link-btn" type="button" :disabled="triggeringId === row.id" @click="handleTrigger(row)">
              {{ triggeringId === row.id ? '发起中…' : '发起动作' }}
            </button>
          </div>
        </template>
      </DataTable>
    </div>

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>

    <!-- 新增后评价 -->
    <Modal v-model:open="showCreate" title="新增后评价" width="720px">
      <div class="form-grid">
        <FormItem label="产品" required>
          <select v-model="createForm.productId" class="form-input">
            <option value="">请选择产品</option>
            <option v-for="p in productList" :key="p.id" :value="p.id">
              {{ p.productCode }} · {{ p.productName }}
            </option>
          </select>
        </FormItem>
        <FormItem label="评价期间" required>
          <input v-model="createForm.evaluatePeriod" class="form-input" placeholder="如 2026Q3" />
        </FormItem>
        <FormItem label="目标达成率">
          <input v-model="createForm.goalAchievementRate" class="form-input" placeholder="后端口径数值" />
        </FormItem>
        <FormItem label="风险调整收益">
          <input v-model="createForm.riskAdjustedReturn" class="form-input" placeholder="后端口径数值" />
        </FormItem>
        <FormItem label="投诉率">
          <input v-model="createForm.complaintRate" class="form-input" placeholder="后端口径数值" />
        </FormItem>
        <FormItem label="客户反馈得分">
          <input v-model="createForm.customerFeedbackScore" class="form-input" placeholder="后端口径数值" />
        </FormItem>
        <FormItem label="评价结论" required>
          <DictSelect v-model="createForm.evaluationConclusion" :dict-code="DICT_KEYS.EVALUATION_CONCLUSION"
            placeholder="请选择评价结论" />
        </FormItem>
        <FormItem label="评价总结" class="full">
          <textarea v-model="createForm.evaluationSummary" class="form-input" rows="3"
            placeholder="请输入评价总结"></textarea>
        </FormItem>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showCreate = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="creating" @click="handleCreate">
          {{ creating ? '保存中…' : '保存' }}
        </button>
      </template>
    </Modal>

    <!-- 查看详情 -->
    <Modal v-model:open="showDetail" title="后评价详情" width="720px">
      <div v-if="detailRow" class="detail-grid">
        <div class="detail-item">
          <span class="detail-label">产品名称</span>
          <span class="detail-value">{{ detailRow.productName || '—' }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">评价版本</span>
          <span class="detail-value">{{ detailRow.evaluateVersion || '—' }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">评价期间</span>
          <span class="detail-value">{{ detailRow.evaluatePeriod || '—' }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">目标达成率</span>
          <span class="detail-value">{{ detailRow.goalAchievementRate || '—' }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">风险调整收益</span>
          <span class="detail-value">{{ detailRow.riskAdjustedReturn || '—' }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">投诉率</span>
          <span class="detail-value">{{ detailRow.complaintRate || '—' }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">客户反馈得分</span>
          <span class="detail-value">{{ detailRow.customerFeedbackScore || '—' }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">评价结论</span>
          <span class="detail-value">
            {{ conclusionDict.labelOf(detailRow.evaluationConclusion) || detailRow.evaluationConclusion }}
          </span>
        </div>
        <div class="detail-item">
          <span class="detail-label">触发动作</span>
          <span class="detail-value">{{ detailRow.triggerAction }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">触发时间</span>
          <span class="detail-value">{{ formatDateTime(detailRow.triggeredAt) }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">创建时间</span>
          <span class="detail-value">{{ formatDateTime(detailRow.createdAt) }}</span>
        </div>
        <div class="detail-item full">
          <span class="detail-label">评价总结</span>
          <span class="detail-value">{{ detailRow.evaluationSummary || '—' }}</span>
        </div>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showDetail = false">关闭</button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.evaluation-view {
  padding: 32px 36px 40px;
  max-width: 1600px;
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

.filter-bar__field {
  flex: 0 0 auto;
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
  min-width: 200px;
  padding-right: 28px;
  cursor: pointer;
}

.filter-bar__actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.table-wrap {
  margin-top: 4px;
}

.cell-soft {
  color: var(--text-secondary, #5f5b70);
}

.cell-num {
  font-variant-numeric: tabular-nums;
  color: var(--text-secondary, #5f5b70);
}

.cell-date {
  font-variant-numeric: tabular-nums;
  color: var(--text-tertiary, #8a8699);
  font-size: 11.5px;
}

.row-actions {
  display: flex;
  align-items: center;
  gap: 10px;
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
  color: var(--text-tertiary, #b8b2c7);
  cursor: not-allowed;
}

.link-sep {
  width: 1px;
  height: 12px;
  background: var(--border, rgba(124, 92, 220, 0.12));
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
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

textarea.form-input {
  height: auto;
  padding: 8px 12px;
  resize: vertical;
  line-height: 1.5;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px 24px;
}

.detail-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.detail-item.full {
  grid-column: 1 / -1;
}

.detail-label {
  font-size: 11.5px;
  color: var(--text-tertiary, #8a8699);
}

.detail-value {
  font-size: 13px;
  color: var(--text-primary, #23202e);
  word-break: break-all;
}
</style>
