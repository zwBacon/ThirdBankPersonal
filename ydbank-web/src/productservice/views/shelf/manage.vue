<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ledgerApi, type ProductVO } from '@/productservice/api/ledger'
import {
  shelfApi,
  type ShelfPlanVO,
  type ShelfRecordVO,
  type ShelfStatusVO,
} from '@/productservice/api/shelf'
import {
  SHELF_OPERATE_LABELS,
  SHELF_PLAN_STATUS_LABELS,
  labelOf,
  productStatusText,
  productStatusType,
} from '@/productservice/constant/product'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdConfirmDialog,
  YdDatePicker,
  YdDialog,
  YdSelect,
  YdTag,
  YdTextarea,
  YdTimePicker,
  type ControlStatus,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDateTime } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 上下架管理（《产品中心》11.8、R-034、R-035）。
 * 上架/下架、定时上下架、状态查询与操作记录；上架前的渠道、可售机构与发行日期校验由后端执行。
 */
const route = useRoute()

const productId = ref<number | null>(route.query.productId ? Number(route.query.productId) : null)
const selectorValue = ref<SelectValue | null>(productId.value)
const products = ref<ProductVO[]>([])

const productOptions = computed<SelectOption[]>(() =>
  products.value.map((item) => ({ label: `${item.prodName}（${item.prodCode}）`, value: item.id })),
)

/* ==================== 状态概览 ==================== */
const status = ref<ShelfStatusVO | null>(null)
const statusLoading = ref(false)

/* ==================== 定时计划 ==================== */
const plans = ref<ShelfPlanVO[]>([])

const PLAN_ACTION_LABELS: Record<string, string> = {
  SHELF: '上架',
  UNSHELF: '下架',
}

const PLAN_ACTION_OPTIONS: SelectOption[] = Object.entries(PLAN_ACTION_LABELS).map(([value, label]) => ({
  value,
  label,
}))

const pendingPlanCount = computed(() => plans.value.filter((item) => item.status === 'PENDING').length)

function planStatusType(value: string): ControlStatus {
  if (value === 'EXECUTED') return 'success'
  if (value === 'FAILED') return 'danger'
  if (value === 'PENDING') return 'warning'
  return 'default'
}

/* ==================== 操作记录 ==================== */
const recordQuery = reactive({
  operateType: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const records = ref<ShelfRecordVO[]>([])
const recordTotal = ref(0)
const recordLoading = ref(false)

const operateTypeOptions: SelectOption[] = Object.entries(SHELF_OPERATE_LABELS).map(([value, label]) => ({
  value,
  label,
}))

/* ==================== 数据加载 ==================== */
async function loadStatus() {
  if (productId.value === null) return
  statusLoading.value = true
  try {
    status.value = await shelfApi.status(productId.value)
  } finally {
    statusLoading.value = false
  }
}

async function loadPlans() {
  if (productId.value === null) return
  plans.value = await shelfApi.plans(productId.value)
}

async function loadRecords() {
  if (productId.value === null) {
    records.value = []
    recordTotal.value = 0
    return
  }
  recordLoading.value = true
  try {
    const page = await shelfApi.records(productId.value, {
      operateType: recordQuery.operateType === null ? undefined : String(recordQuery.operateType),
      pageNum: recordQuery.pageNum,
      pageSize: recordQuery.pageSize,
    })
    records.value = page.records
    recordTotal.value = page.total
  } finally {
    recordLoading.value = false
  }
}

async function refreshAll() {
  await Promise.all([loadStatus(), loadPlans(), loadRecords()])
}

function handleProductChange() {
  productId.value = selectorValue.value === null ? null : Number(selectorValue.value)
  status.value = null
  plans.value = []
  records.value = []
  recordTotal.value = 0
  recordQuery.operateType = null
  recordQuery.pageNum = 1
  if (productId.value !== null) refreshAll()
}

function handleRecordSearch() {
  recordQuery.pageNum = 1
  loadRecords()
}

function handleRecordReset() {
  recordQuery.operateType = null
  recordQuery.pageNum = 1
  loadRecords()
}

function handleRecordPageChange(pageNum: number, pageSize: number) {
  recordQuery.pageNum = pageNum
  recordQuery.pageSize = pageSize
  loadRecords()
}

/* ==================== 上架 / 下架 ==================== */
function handleShelf() {
  const id = productId.value
  if (id === null) return
  askConfirm(
    '产品上架',
    '确认上架该产品？上架前将校验渠道配置、可售机构与发行日期，任一校验不通过时上架失败。',
    false,
    async () => {
      await shelfApi.shelf(id)
      message.success('产品已上架')
      await refreshAll()
    },
  )
}

function handleUnshelf() {
  const id = productId.value
  if (id === null) return
  askConfirm('产品下架', '确认下架该产品？下架后不可再售，存量持有不受影响。', true, async () => {
    await shelfApi.unshelf(id)
    message.success('产品已下架')
    await refreshAll()
  })
}

/* ==================== 定时计划 ==================== */
const planVisible = ref(false)
const planSubmitting = ref(false)
const planFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const planForm = reactive({
  planAction: 'SHELF' as SelectValue,
  planDate: '',
  planTime: '',
  remark: '',
})

const planGroups = [{ key: 'plan', title: '定时上下架计划' }]

const planRules: FormRules = {
  planAction: [{ required: true, message: '请选择计划动作' }],
  planDate: [{ required: true, message: '请选择执行日期' }],
  planTime: [{ required: true, message: '请选择执行时间' }],
}

function openPlan() {
  planForm.planAction = 'SHELF'
  planForm.planDate = ''
  planForm.planTime = ''
  planForm.remark = ''
  planVisible.value = true
}

/** 日期与时间组合为后端约定的 yyyy-MM-ddTHH:mm:ss */
function buildPlanTime(): string {
  const time = planForm.planTime.length === 5 ? `${planForm.planTime}:00` : planForm.planTime
  return `${planForm.planDate}T${time}`
}

async function handleCreatePlan() {
  const id = productId.value
  if (id === null) return
  const result = planFormRef.value?.validate({
    planAction: planForm.planAction,
    planDate: planForm.planDate,
    planTime: planForm.planTime,
  })
  if (!result?.valid) return

  planSubmitting.value = true
  try {
    await shelfApi.schedule(id, {
      planAction: String(planForm.planAction),
      planTime: buildPlanTime(),
      remark: planForm.remark || undefined,
    })
    message.success('定时计划已创建')
    planVisible.value = false
    await refreshAll()
  } finally {
    planSubmitting.value = false
  }
}

function cancelPlan(plan: ShelfPlanVO) {
  askConfirm(
    '取消定时计划',
    `确认取消 ${formatDateTime(plan.planTime)} 执行的「${labelOf(PLAN_ACTION_LABELS, plan.planAction)}」计划？`,
    true,
    async () => {
      await shelfApi.cancelPlan(plan.id)
      message.success('定时计划已取消')
      await refreshAll()
    },
  )
}

/* ==================== 确认弹窗 ==================== */
const confirmVisible = ref(false)
const confirmTitle = ref('操作确认')
const confirmContent = ref('')
const confirmDanger = ref(false)
const confirming = ref(false)
let confirmAction: (() => Promise<void>) | null = null

function askConfirm(title: string, content: string, danger: boolean, action: () => Promise<void>) {
  confirmTitle.value = title
  confirmContent.value = content
  confirmDanger.value = danger
  confirmAction = action
  confirmVisible.value = true
}

async function handleConfirm() {
  if (!confirmAction) return
  confirming.value = true
  try {
    await confirmAction()
    confirmVisible.value = false
  } finally {
    confirming.value = false
  }
}

onMounted(async () => {
  const page = await ledgerApi.page({ pageNum: 1, pageSize: 200 })
  products.value = page.records
  if (productId.value !== null) await refreshAll()
})
</script>

<template>
  <div class="yd-shelf">
    <section class="yd-card yd-shelf__head">
      <div>
        <h2 class="yd-shelf__title">上下架管理</h2>
        <p class="yd-shelf__desc">
          仅发行审批通过的产品可上架；上架前校验渠道配置、可售机构与发行日期，下架后不可再售、存量持有不受影响。
        </p>
      </div>
      <div class="yd-shelf__selector">
        <YdSelect
          v-model="selectorValue"
          :options="productOptions"
          placeholder="选择产品"
          @change="handleProductChange"
        />
      </div>
    </section>

    <template v-if="status">
      <section class="yd-card yd-shelf__block">
        <div class="yd-shelf__section-head">
          <h3 class="yd-shelf__section-title">{{ status.prodName }}（{{ status.prodCode }}）</h3>
          <div class="yd-shelf__actions">
            <button
              v-permission="'PRODUCT_SHELF_STATUS'"
              type="button"
              class="yd-btn"
              :disabled="statusLoading"
              @click="refreshAll"
            >
              {{ statusLoading ? '查询中…' : '状态查询' }}
            </button>
            <button
              v-permission="'PRODUCT_SHELF_ON'"
              type="button"
              class="yd-btn yd-btn--primary"
              @click="handleShelf"
            >
              上架
            </button>
            <button
              v-permission="'PRODUCT_SHELF_OFF'"
              type="button"
              class="yd-btn yd-btn--danger"
              @click="handleUnshelf"
            >
              下架
            </button>
          </div>
        </div>
        <div class="yd-shelf__grid">
          <p>
            <span>产品状态</span>
            <YdTag :text="productStatusText(status.prodStatus)" :type="productStatusType(status.prodStatus)" />
          </p>
          <p>
            <span>上下架状态</span>
            <YdTag :text="productStatusText(status.shelfStatus)" :type="productStatusType(status.shelfStatus)" />
          </p>
          <p><span>发行起始日</span>{{ status.saleStartDate ?? '—' }}</p>
          <p><span>发行结束日</span>{{ status.saleEndDate ?? '—' }}</p>
          <p><span>已配置渠道</span>{{ status.channels.length }}</p>
          <p><span>可售机构</span>{{ status.saleOrgs.length }}</p>
        </div>
      </section>

      <section v-permission="'PRODUCT_SHELF_PLAN_LIST'" class="yd-card yd-shelf__block">
        <div class="yd-shelf__section-head">
          <h3 class="yd-shelf__section-title">定时计划</h3>
          <div class="yd-shelf__actions">
            <span class="yd-shelf__hint">待执行 {{ pendingPlanCount }} 条</span>
            <button
              v-permission="'PRODUCT_SHELF_PLAN_CREATE'"
              type="button"
              class="yd-btn yd-btn--primary"
              @click="openPlan"
            >
              创建计划
            </button>
          </div>
        </div>
        <table class="yd-table">
          <thead>
            <tr>
              <th>计划动作</th>
              <th>计划执行时间</th>
              <th>计划状态</th>
              <th>实际执行时间</th>
              <th>失败原因</th>
              <th>备注</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="plan in plans" :key="plan.id">
              <td>{{ labelOf(PLAN_ACTION_LABELS, plan.planAction) }}</td>
              <td>{{ formatDateTime(plan.planTime) }}</td>
              <td>
                <YdTag
                  :text="labelOf(SHELF_PLAN_STATUS_LABELS, plan.status)"
                  :type="planStatusType(plan.status)"
                />
              </td>
              <td>{{ formatDateTime(plan.executedTime) }}</td>
              <td>{{ plan.failReason ?? '—' }}</td>
              <td>{{ plan.remark ?? '—' }}</td>
              <td>
                <button
                  v-if="plan.status === 'PENDING'"
                  v-permission="'PRODUCT_SHELF_PLAN_CANCEL'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="cancelPlan(plan)"
                >
                  取消计划
                </button>
              </td>
            </tr>
            <tr v-if="plans.length === 0">
              <td colspan="7" class="yd-shelf__empty">暂无定时计划</td>
            </tr>
          </tbody>
        </table>
      </section>

      <div v-permission="'PRODUCT_SHELF_RECORD'">
        <StandardListPage
          title="上下架操作记录"
          :total="recordTotal"
          :page-num="recordQuery.pageNum"
          :page-size="recordQuery.pageSize"
          :loading="recordLoading"
          @search="handleRecordSearch"
          @reset="handleRecordReset"
          @page-change="handleRecordPageChange"
        >
          <template #query>
            <label class="yd-field">
              <span class="yd-field__label">操作类型</span>
              <YdSelect
                v-model="recordQuery.operateType"
                :options="operateTypeOptions"
                clearable
                placeholder="全部"
              />
            </label>
          </template>

          <template #table>
            <table class="yd-table">
              <thead>
                <tr>
                  <th>操作类型</th>
                  <th>变更前状态</th>
                  <th>变更后状态</th>
                  <th>渠道范围</th>
                  <th>生效时间</th>
                  <th>计划时间</th>
                  <th>操作人 ID</th>
                  <th>操作时间</th>
                  <th>备注</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in records" :key="row.id">
                  <td>{{ labelOf(SHELF_OPERATE_LABELS, row.operateType) }}</td>
                  <td>{{ productStatusText(row.beforeStatus) }}</td>
                  <td>{{ productStatusText(row.afterStatus) }}</td>
                  <td>{{ row.channelScope ?? '—' }}</td>
                  <td>{{ formatDateTime(row.effectiveTime) }}</td>
                  <td>{{ formatDateTime(row.planTime) }}</td>
                  <td>{{ row.operatorId ?? '—' }}</td>
                  <td>{{ formatDateTime(row.createTime) }}</td>
                  <td>{{ row.remark ?? '—' }}</td>
                </tr>
                <tr v-if="records.length === 0">
                  <td colspan="9" class="yd-shelf__empty">暂无操作记录</td>
                </tr>
              </tbody>
            </table>
          </template>
        </StandardListPage>
      </div>
    </template>

    <section v-else-if="!statusLoading" class="yd-shelf__placeholder">
      请选择需要管理上下架的产品；也可从产品台账的「上架 / 下架」入口进入。
    </section>

    <YdDialog v-model:visible="planVisible" title="创建定时上下架计划" :width="640" :show-footer="false">
      <StandardFormPage
        ref="planFormRef"
        :groups="planGroups"
        :rules="planRules"
        :submitting="planSubmitting"
        :show-draft="false"
        :show-cancel="true"
        submit-text="创建计划"
        @submit="handleCreatePlan"
        @cancel="planVisible = false"
      >
        <template #group-plan>
          <div class="yd-form-grid yd-shelf__plan-form">
            <label class="yd-field">
              <span class="yd-field__label">计划动作<span class="yd-field__required">*</span></span>
              <YdSelect v-model="planForm.planAction" :options="PLAN_ACTION_OPTIONS" placeholder="请选择动作" />
            </label>
            <label class="yd-field">
              <span class="yd-field__label">执行日期<span class="yd-field__required">*</span></span>
              <YdDatePicker v-model="planForm.planDate" placeholder="请选择日期" />
            </label>
            <label class="yd-field">
              <span class="yd-field__label">执行时间<span class="yd-field__required">*</span></span>
              <YdTimePicker v-model="planForm.planTime" :step="1" placeholder="请选择时间" />
              <span class="yd-field__desc">按 yyyy-MM-ddTHH:mm:ss 提交，由后端定时任务执行</span>
            </label>
            <label class="yd-field">
              <span class="yd-field__label">备注</span>
              <YdTextarea v-model="planForm.remark" :rows="2" :maxlength="200" placeholder="计划说明" />
            </label>
          </div>
        </template>
      </StandardFormPage>
    </YdDialog>

    <YdConfirmDialog
      v-model:visible="confirmVisible"
      :title="confirmTitle"
      :content="confirmContent"
      :type="confirmDanger ? 'danger' : 'warning'"
      :loading="confirming"
      @confirm="handleConfirm"
    />
  </div>
</template>

<style scoped>
.yd-shelf {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-shelf__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
}

.yd-shelf__title {
  font-size: 15px;
  font-weight: 600;
}

.yd-shelf__desc {
  margin-top: 4px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-shelf__selector {
  width: 280px;
}

.yd-shelf__block {
  padding: 14px 16px;
}

.yd-shelf__section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.yd-shelf__section-title {
  font-size: 13px;
  font-weight: 600;
}

.yd-shelf__actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.yd-shelf__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 8px 16px;
  font-size: 12px;
}

.yd-shelf__grid > p {
  display: flex;
  align-items: center;
  gap: 8px;
}

.yd-shelf__grid > p > span:first-child {
  min-width: 84px;
  color: var(--yd-text-tertiary);
}

.yd-shelf__hint {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-shelf__empty {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-shelf__placeholder {
  padding: 40px;
  border: 1px dashed var(--yd-border);
  border-radius: var(--yd-radius-lg);
  color: var(--yd-text-tertiary);
  font-size: 13px;
  text-align: center;
}

.yd-shelf__plan-form {
  grid-column: 1 / -1;
}
</style>
