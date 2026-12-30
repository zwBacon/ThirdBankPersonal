<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  approvalTaskApi,
  type HistoryVO,
  type InstanceDetailVO,
  type TaskVO,
} from '@/common/api/approval'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdConfirmDialog,
  YdDialog,
  YdNumberInput,
  YdSelect,
  YdTag,
  YdTextarea,
  YdTimeline,
  type SelectOption,
  type SelectValue,
  type TimelineItem,
} from '@/common/components'
import { formatDateTime } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 待审批任务（《产品中心》11.11 审批中心，复用《平台能力》10.2、10.3）。
 * 默认视图为「待我审批」；顶部角标仅在存在轮到当前用户审批的任务时出现；
 * 产品中心复用平台审批能力，查询与动作一律携带 moduleCode=PRODUCT。
 */
const MODULE_CODE = 'PRODUCT'

const TASK_STATUS_OPTIONS: SelectOption[] = [
  { label: '待审批', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已拒绝', value: 'REJECTED' },
  { label: '已退回', value: 'RETURNED' },
  { label: '超时退回', value: 'TIMEOUT_RETURNED' },
  { label: '已转办', value: 'TRANSFERRED' },
]

const URGENCY_OPTIONS: SelectOption[] = [
  { label: '普通', value: 'NORMAL' },
  { label: '重要', value: 'IMPORTANT' },
  { label: '紧急', value: 'URGENT' },
]

/** 业务类型文案：产品中心审批业务类型 */
const BIZ_TYPE_LABELS: Record<string, string> = {
  PRODUCT_DECLARE: '产品申报',
  PRODUCT_ISSUE: '产品发行',
  PRODUCT_CHANGE: '产品变更',
}

/** 审批实例状态文案 */
const INSTANCE_STATUS_LABELS: Record<string, string> = {
  PENDING_SUBMIT: '待提交',
  APPROVING: '审批中',
  APPROVED: '已通过',
  REJECTED: '已拒绝',
  TIMEOUT_RETURNED: '超时退回',
  TERMINATED: '已终止',
}

/** 审批动作文案 */
const ACTION_LABELS: Record<string, string> = {
  SUBMIT: '提交',
  APPROVE: '通过',
  REJECT: '拒绝',
  RETURN: '退回',
  TIMEOUT_RETURN: '超时退回',
  TRANSFER: '转办',
  TERMINATE: '终止',
  REMIND: '提醒',
}

function urgencyText(urgency: string | null): string {
  return urgency === null ? '—' : URGENCY_OPTIONS.find((option) => option.value === urgency)?.label ?? urgency
}

function urgencyType(urgency: string | null): 'default' | 'warning' | 'danger' {
  if (urgency === 'URGENT') return 'danger'
  if (urgency === 'IMPORTANT') return 'warning'
  return 'default'
}

function taskStatusText(status: string): string {
  return TASK_STATUS_OPTIONS.find((option) => option.value === status)?.label ?? status
}

function actionTimelineType(action: string): 'default' | 'primary' | 'success' | 'warning' | 'danger' | 'info' {
  if (action === 'APPROVE') return 'success'
  if (action === 'REJECT' || action === 'TERMINATE') return 'danger'
  if (action === 'RETURN' || action === 'TIMEOUT_RETURN') return 'warning'
  if (action === 'TRANSFER') return 'info'
  if (action === 'SUBMIT') return 'primary'
  return 'default'
}

/* ==================== 待我审批列表 ==================== */
const query = reactive({
  status: 'PENDING' as SelectValue | null,
  urgency: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<TaskVO[]>([])
const total = ref(0)
const pendingCount = ref(0)

async function load() {
  loading.value = true
  try {
    const page = await approvalTaskApi.page({
      status: query.status === null ? undefined : String(query.status),
      urgency: query.urgency === null ? undefined : String(query.urgency),
      moduleCode: MODULE_CODE,
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    })
    rows.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}

/** 顶部待审角标：契约未声明模块入参，产品中心仍随查询参数携带 moduleCode */
async function loadPendingCount() {
  pendingCount.value = await approvalTaskApi.pendingCount(MODULE_CODE)
}

async function refreshAll() {
  await Promise.all([load(), loadPendingCount()])
}

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.status = 'PENDING'
  query.urgency = null
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/* ==================== 通过 / 拒绝 / 退回 ==================== */
type ActionMode = 'approve' | 'reject' | 'return'

const actionVisible = ref(false)
const actionMode = ref<ActionMode>('approve')
const actionTask = ref<TaskVO | null>(null)
const actionSubmitting = ref(false)
const actionFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)
const actionForm = reactive({ opinion: '' })

const actionTitle = computed(() => {
  if (actionMode.value === 'approve') return '审批通过'
  if (actionMode.value === 'reject') return '审批拒绝'
  return '审批退回'
})

const actionGroups = [{ key: 'base', title: '审批意见' }]

const actionRules = computed<FormRules>(() => ({
  opinion: actionMode.value === 'reject' ? [{ required: true, message: '请填写拒绝原因' }] : [],
}))

function openAction(row: TaskVO, mode: ActionMode) {
  actionTask.value = row
  actionMode.value = mode
  actionForm.opinion = ''
  actionVisible.value = true
}

async function handleActionSubmit() {
  const result = actionFormRef.value?.validate({ opinion: actionForm.opinion })
  if (!result?.valid || !actionTask.value) return

  const taskId = actionTask.value.id
  actionSubmitting.value = true
  try {
    if (actionMode.value === 'approve') {
      await approvalTaskApi.approve(taskId, actionForm.opinion || undefined)
      message.success('审批已通过')
    } else if (actionMode.value === 'reject') {
      await approvalTaskApi.reject(taskId, actionForm.opinion)
      message.success('审批已拒绝')
    } else {
      await approvalTaskApi.returnBack(taskId, actionForm.opinion || undefined)
      message.success('任务已退回')
    }
    actionVisible.value = false
    await refreshAll()
  } finally {
    actionSubmitting.value = false
  }
}

/* ==================== 转办 ==================== */
const transferVisible = ref(false)
const transferTask = ref<TaskVO | null>(null)
const transferSubmitting = ref(false)
const transferFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)
const transferForm = reactive({
  targetUserId: null as number | null,
  opinion: '',
})

const transferGroups = [{ key: 'base', title: '转办信息' }]

const transferRules: FormRules = {
  targetUserId: [{ required: true, message: '请填写目标用户 ID' }],
}

function openTransfer(row: TaskVO) {
  transferTask.value = row
  transferForm.targetUserId = null
  transferForm.opinion = ''
  transferVisible.value = true
}

async function handleTransferSubmit() {
  const result = transferFormRef.value?.validate({ targetUserId: transferForm.targetUserId })
  if (!result?.valid || !transferTask.value || transferForm.targetUserId === null) return

  transferSubmitting.value = true
  try {
    await approvalTaskApi.transfer(
      transferTask.value.id,
      transferForm.targetUserId,
      transferForm.opinion || undefined,
    )
    message.success('任务已转办')
    transferVisible.value = false
    await refreshAll()
  } finally {
    transferSubmitting.value = false
  }
}

/* ==================== 实例详情 ==================== */
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<InstanceDetailVO | null>(null)

const historyItems = computed<TimelineItem[]>(() =>
  (detail.value?.histories ?? []).map((item: HistoryVO) => ({
    title: `${ACTION_LABELS[item.action] ?? item.action} · ${item.nodeName ?? '—'} · ${item.operatorName ?? '—'}`,
    content: item.opinion ?? undefined,
    time: formatDateTime(item.actionTime),
    type: actionTimelineType(item.action),
  })),
)

async function reloadDetail(instanceId: number) {
  detail.value = await approvalTaskApi.instance(instanceId)
}

async function openDetail(row: TaskVO) {
  detail.value = null
  detailVisible.value = true
  detailLoading.value = true
  try {
    await reloadDetail(row.instanceId)
  } finally {
    detailLoading.value = false
  }
}

/* ==================== 终止流程 ==================== */
const confirmVisible = ref(false)
const confirming = ref(false)
let terminateInstanceId: number | null = null

function askTerminate() {
  if (!detail.value) return
  terminateInstanceId = detail.value.id
  confirmVisible.value = true
}

async function handleConfirm() {
  if (terminateInstanceId === null) return
  confirming.value = true
  try {
    await approvalTaskApi.terminate(terminateInstanceId)
    message.success('审批流程已终止')
    confirmVisible.value = false
    await refreshAll()
    if (detail.value) await reloadDetail(detail.value.id)
  } finally {
    confirming.value = false
  }
}

onMounted(refreshAll)
</script>

<template>
  <StandardListPage
    title="待审批任务"
    :total="total"
    :page-num="query.pageNum"
    :page-size="query.pageSize"
    :loading="loading"
    @search="handleSearch"
    @reset="handleReset"
    @page-change="handlePageChange"
  >
    <template #query>
      <label class="yd-field">
        <span class="yd-field__label">任务状态</span>
        <YdSelect v-model="query.status" :options="TASK_STATUS_OPTIONS" clearable placeholder="待我审批" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">紧急程度</span>
        <YdSelect v-model="query.urgency" :options="URGENCY_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdTag v-if="pendingCount > 0" :text="`待我审批 ${pendingCount}`" type="danger" round />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>审批实例编号</th>
            <th>审批标题</th>
            <th>业务类型</th>
            <th>当前节点</th>
            <th>审批人</th>
            <th>紧急程度</th>
            <th>任务状态</th>
            <th>开始时间</th>
            <th>截止时间</th>
            <th>已停留（分钟）</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.instanceNo }}</td>
            <td>{{ row.title }}</td>
            <td>{{ BIZ_TYPE_LABELS[row.bizType] ?? row.bizType }}</td>
            <td>{{ row.nodeName }}</td>
            <td>{{ row.approverName ?? '—' }}</td>
            <td>
              <YdTag :text="urgencyText(row.urgency)" :type="urgencyType(row.urgency)" />
            </td>
            <td>{{ taskStatusText(row.status) }}</td>
            <td>{{ formatDateTime(row.startTime) }}</td>
            <td>{{ formatDateTime(row.deadline) }}</td>
            <td>{{ row.stayMinutes ?? '—' }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_PLATFORM_APPROVAL_TASK_QUERY'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openDetail(row)"
              >
                详情
              </button>
              <template v-if="row.status === 'PENDING'">
                <button
                  v-permission="'CONFIG_PLATFORM_APPROVAL_TASK_APPROVE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openAction(row, 'approve')"
                >
                  通过
                </button>
                <button
                  v-permission="'CONFIG_PLATFORM_APPROVAL_TASK_APPROVE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openAction(row, 'reject')"
                >
                  拒绝
                </button>
                <button
                  v-permission="'CONFIG_PLATFORM_APPROVAL_TASK_APPROVE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openAction(row, 'return')"
                >
                  退回
                </button>
                <button
                  v-permission="'CONFIG_PLATFORM_APPROVAL_TASK_TRANSFER'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openTransfer(row)"
                >
                  转办
                </button>
              </template>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="11" class="yd-list-page__empty-cell">暂无待审批任务</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog v-model:visible="actionVisible" :title="actionTitle" :width="560" :show-footer="false">
    <StandardFormPage
      ref="actionFormRef"
      :groups="actionGroups"
      :rules="actionRules"
      :submitting="actionSubmitting"
      :show-draft="false"
      :show-cancel="true"
      :submit-text="actionMode === 'reject' ? '确认拒绝' : actionMode === 'approve' ? '确认通过' : '确认退回'"
      @submit="handleActionSubmit"
      @cancel="actionVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <p class="yd-approval-task__meta">
            审批实例：{{ actionTask?.instanceNo ?? '—' }} · 当前节点：{{ actionTask?.nodeName ?? '—' }}
          </p>
          <label class="yd-field">
            <span class="yd-field__label">
              审批意见<span v-if="actionMode === 'reject'" class="yd-field__required">*</span>
            </span>
            <YdTextarea
              v-model="actionForm.opinion"
              :rows="3"
              :maxlength="500"
              :placeholder="actionMode === 'reject' ? '拒绝必须填写原因' : '选填'"
            />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdDialog v-model:visible="transferVisible" title="转办" :width="560" :show-footer="false">
    <StandardFormPage
      ref="transferFormRef"
      :groups="transferGroups"
      :rules="transferRules"
      :submitting="transferSubmitting"
      :show-draft="false"
      :show-cancel="true"
      submit-text="确认转办"
      @submit="handleTransferSubmit"
      @cancel="transferVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <p class="yd-approval-task__meta">
            审批实例：{{ transferTask?.instanceNo ?? '—' }} · 当前节点：{{ transferTask?.nodeName ?? '—' }}
          </p>
          <label class="yd-field">
            <span class="yd-field__label">目标用户 ID<span class="yd-field__required">*</span></span>
            <YdNumberInput v-model="transferForm.targetUserId" :min="1" placeholder="填写接收转办的 userId" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">转办说明</span>
            <YdTextarea v-model="transferForm.opinion" :rows="3" :maxlength="500" placeholder="选填" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdDialog v-model:visible="detailVisible" title="审批实例详情" :width="1080">
    <div v-if="detailLoading" class="yd-approval-task__hint">加载中…</div>
    <div v-else-if="detail" class="yd-approval-task__detail">
      <section class="yd-card yd-approval-task__block">
        <h4 class="yd-approval-task__block-title">审批实例基本信息</h4>
        <div class="yd-approval-task__grid">
          <p><span>实例编号</span>{{ detail.instanceNo }}</p>
          <p><span>审批标题</span>{{ detail.title }}</p>
          <p><span>审批流</span>{{ detail.flowName }}</p>
          <p><span>业务类型</span>{{ BIZ_TYPE_LABELS[detail.bizType] ?? detail.bizType }}</p>
          <p><span>业务编号</span>{{ detail.bizNo ?? '—' }}</p>
          <p><span>紧急程度</span>{{ urgencyText(detail.urgency) }}</p>
          <p><span>提交人</span>{{ detail.submitUserName ?? '—' }}</p>
          <p><span>提交时间</span>{{ formatDateTime(detail.submitTime) }}</p>
          <p><span>当前节点</span>{{ detail.currentNodeName ?? '—' }}</p>
          <p><span>实例状态</span>{{ INSTANCE_STATUS_LABELS[detail.status] ?? detail.status }}</p>
          <p><span>流程截止</span>{{ formatDateTime(detail.deadline) }}</p>
          <p><span>超时次数</span>{{ detail.timeoutCount ?? '—' }}</p>
          <p><span>完成时间</span>{{ formatDateTime(detail.finishTime) }}</p>
        </div>
      </section>

      <section class="yd-card yd-approval-task__block">
        <h4 class="yd-approval-task__block-title">任务清单</h4>
        <table class="yd-table">
          <thead>
            <tr>
              <th>节点名称</th>
              <th>顺序</th>
              <th>审批人</th>
              <th>紧急程度</th>
              <th>任务状态</th>
              <th>开始时间</th>
              <th>结束时间</th>
              <th>已停留（分钟）</th>
              <th>审批意见</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="task in detail.tasks" :key="task.id">
              <td>{{ task.nodeName }}</td>
              <td>{{ task.nodeSeq ?? '—' }}</td>
              <td>{{ task.approverName ?? '—' }}</td>
              <td>
                <YdTag :text="urgencyText(task.urgency)" :type="urgencyType(task.urgency)" />
              </td>
              <td>{{ taskStatusText(task.status) }}</td>
              <td>{{ formatDateTime(task.startTime) }}</td>
              <td>{{ formatDateTime(task.endTime) }}</td>
              <td>{{ task.stayMinutes ?? '—' }}</td>
              <td>{{ task.opinion ?? '—' }}</td>
            </tr>
            <tr v-if="detail.tasks.length === 0">
              <td colspan="9" class="yd-list-page__empty-cell">暂无审批任务</td>
            </tr>
          </tbody>
        </table>
      </section>

      <section class="yd-card yd-approval-task__block">
        <h4 class="yd-approval-task__block-title">审批历史</h4>
        <YdTimeline v-if="historyItems.length > 0" :items="historyItems" />
        <p v-else class="yd-approval-task__hint">暂无审批历史</p>
      </section>
    </div>

    <template #footer>
      <button
        v-if="detail && detail.status === 'APPROVING'"
        v-permission="'CONFIG_PLATFORM_APPROVAL_TASK_APPROVE'"
        type="button"
        class="yd-btn yd-btn--danger"
        @click="askTerminate"
      >
        终止流程
      </button>
      <button type="button" class="yd-btn" @click="detailVisible = false">关闭</button>
    </template>
  </YdDialog>

  <YdConfirmDialog
    v-model:visible="confirmVisible"
    title="终止审批流程"
    content="确认终止该审批流程？终止后流程不可恢复，业务单据需重新提交审批。"
    type="danger"
    :loading="confirming"
    @confirm="handleConfirm"
  />
</template>

<style scoped>
.yd-list-page__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
}

.yd-list-page__empty-cell,
.yd-approval-task__hint {
  padding: 12px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-approval-task__detail {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-approval-task__block {
  padding: 14px 16px;
}

.yd-approval-task__block-title {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 600;
}

.yd-approval-task__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 8px 16px;
  font-size: 12px;
}

.yd-approval-task__grid > p {
  display: flex;
  gap: 8px;
}

.yd-approval-task__grid > p > span:first-child {
  min-width: 84px;
  color: var(--yd-text-tertiary);
}

.yd-approval-task__meta {
  grid-column: 1 / -1;
  color: var(--yd-text-secondary);
  font-size: 12px;
}

.yd-form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 14px;
}
</style>
