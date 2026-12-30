<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  approvalTaskApi,
  type HistoryVO,
  type InstanceDetailVO,
  type InstanceVO,
  type TimeoutStatVO,
} from '@/common/api/approval'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import {
  YdDialog,
  YdSelect,
  YdTag,
  YdTimeline,
  type ControlStatus,
  type SelectOption,
  type SelectValue,
  type TimelineItem,
} from '@/common/components'
import { formatDateTime } from '@/common/utils/format'

/**
 * 审批历史（《产品中心》11.1「审批中心」复用《平台能力》10.3）。
 * 展示当前用户提交的产品中心审批实例，行内查看审批轨迹与任务清单；超时统计容量与明细由后端返回。
 */
const MODULE_CODE = 'PRODUCT'

/** 业务类型：与 product-service 提交审批时的 bizType 一致 */
const BIZ_TYPE_LABELS: Record<string, string> = {
  PRODUCT_DECLARE: '产品申报',
  PRODUCT_ISSUE: '产品发行',
  PRODUCT_CHANGE: '产品变更',
}

/** 实例状态：plt_approval_instance.status */
const INSTANCE_STATUS_LABELS: Record<string, string> = {
  PENDING_SUBMIT: '待提交',
  APPROVING: '审批中',
  APPROVED: '已通过',
  REJECTED: '已拒绝',
  TIMEOUT_RETURNED: '审批超时退回',
  TERMINATED: '已终止',
}

/** 审批留痕动作：plt_approval_history.action */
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

/** 任务状态：plt_approval_task.status */
const TASK_STATUS_LABELS: Record<string, string> = {
  PENDING: '待审批',
  APPROVED: '已通过',
  REJECTED: '已拒绝',
  RETURNED: '已退回',
  TIMEOUT_RETURNED: '审批超时退回',
  TRANSFERRED: '已转办',
}

const BIZ_TYPE_OPTIONS: SelectOption[] = Object.entries(BIZ_TYPE_LABELS).map(([value, label]) => ({
  value,
  label,
}))

const INSTANCE_STATUS_OPTIONS: SelectOption[] = Object.entries(INSTANCE_STATUS_LABELS).map(
  ([value, label]) => ({ value, label }),
)

function textOf(map: Record<string, string>, code: string | null | undefined): string {
  if (!code) return '—'
  return map[code] ?? code
}

function instanceStatusType(status: string): ControlStatus {
  if (status === 'APPROVED') return 'success'
  if (status === 'APPROVING') return 'warning'
  if (status === 'REJECTED' || status === 'TIMEOUT_RETURNED') return 'danger'
  if (status === 'PENDING_SUBMIT') return 'info'
  return 'default'
}

function taskStatusType(status: string): ControlStatus {
  if (status === 'APPROVED') return 'success'
  if (status === 'PENDING' || status === 'RETURNED') return 'warning'
  if (status === 'REJECTED' || status === 'TIMEOUT_RETURNED') return 'danger'
  if (status === 'TRANSFERRED') return 'info'
  return 'default'
}

function actionType(action: string): ControlStatus {
  if (action === 'APPROVE') return 'success'
  if (action === 'SUBMIT') return 'primary'
  if (action === 'REJECT' || action === 'TERMINATE' || action === 'TIMEOUT_RETURN') return 'danger'
  if (action === 'RETURN') return 'warning'
  if (action === 'TRANSFER') return 'info'
  return 'default'
}

function stayText(minutes: number | null): string {
  return minutes === null ? '—' : `${minutes} 分钟`
}

/* ==================== 实例清单 ==================== */
const query = reactive({
  status: null as SelectValue | null,
  bizType: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<InstanceVO[]>([])
const total = ref(0)

async function load() {
  loading.value = true
  try {
    const page = await approvalTaskApi.submitted({
      moduleCode: MODULE_CODE,
      status: query.status === null ? undefined : String(query.status),
      bizType: query.bizType === null ? undefined : String(query.bizType),
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    })
    rows.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.status = null
  query.bizType = null
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/* ==================== 审批轨迹 ==================== */
const traceVisible = ref(false)
const traceLoading = ref(false)
const traceTitle = ref('审批轨迹')
const traceInstance = ref<InstanceDetailVO | null>(null)
const traceHistory = ref<HistoryVO[]>([])

const timelineItems = computed<TimelineItem[]>(() =>
  traceHistory.value.map((item) => ({
    title: `${item.nodeName ?? '—'} · ${textOf(ACTION_LABELS, item.action)}`,
    time: formatDateTime(item.actionTime),
    content: `操作人：${item.operatorName ?? '—'}　意见：${item.opinion ?? '—'}　停留时长：${stayText(item.stayMinutes)}`,
    type: actionType(item.action),
  })),
)

async function openTrace(row: InstanceVO) {
  traceTitle.value = `审批轨迹 · ${row.instanceNo}`
  traceInstance.value = null
  traceHistory.value = []
  traceVisible.value = true
  traceLoading.value = true
  try {
    const [instance, history] = await Promise.all([
      approvalTaskApi.instance(row.id),
      approvalTaskApi.history(row.id),
    ])
    traceInstance.value = instance
    traceHistory.value = history
  } finally {
    traceLoading.value = false
  }
}

/* ==================== 超时统计 ==================== */
const timeoutStat = ref<TimeoutStatVO | null>(null)

async function loadTimeoutStat() {
  timeoutStat.value = await approvalTaskApi.timeoutStatistics(MODULE_CODE)
}

onMounted(async () => {
  await Promise.all([load(), loadTimeoutStat()])
})
</script>

<template>
  <StandardListPage
    title="审批历史"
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
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="INSTANCE_STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">业务类型</span>
        <YdSelect v-model="query.bizType" :options="BIZ_TYPE_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>实例编号</th>
            <th>标题</th>
            <th>业务类型</th>
            <th>业务编号</th>
            <th>提交人</th>
            <th>提交时间</th>
            <th>当前节点</th>
            <th>状态</th>
            <th>超时次数</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.instanceNo }}</td>
            <td>{{ row.title }}</td>
            <td>{{ textOf(BIZ_TYPE_LABELS, row.bizType) }}</td>
            <td>{{ row.bizNo ?? '—' }}</td>
            <td>{{ row.submitUserName ?? '—' }}</td>
            <td>{{ formatDateTime(row.submitTime) }}</td>
            <td>{{ row.currentNodeName ?? '—' }}</td>
            <td>
              <YdTag :text="textOf(INSTANCE_STATUS_LABELS, row.status)" :type="instanceStatusType(row.status)" />
            </td>
            <td>{{ row.timeoutCount ?? '—' }}</td>
            <td class="yd-approval__row-actions">
              <button
                v-permission="'CONFIG_PLATFORM_APPROVAL_TASK_QUERY'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openTrace(row)"
              >
                审批轨迹
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="10" class="yd-approval__empty">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <section v-permission="'CONFIG_PLATFORM_APPROVAL_TASK_QUERY'" class="yd-card yd-approval__stat">
    <h3 class="yd-approval__stat-title">超时统计</h3>
    <p class="yd-approval__stat-total">超时总量：{{ timeoutStat ? timeoutStat.total : '—' }}</p>
    <table v-if="timeoutStat" class="yd-table">
      <thead>
        <tr>
          <th>审批人</th>
          <th>超时任务数</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in timeoutStat.items" :key="item.approverId">
          <td>{{ item.approverName ?? item.approverId }}</td>
          <td>{{ item.total }}</td>
        </tr>
        <tr v-if="timeoutStat.items.length === 0">
          <td colspan="2" class="yd-approval__empty">暂无超时任务</td>
        </tr>
      </tbody>
    </table>
    <p class="yd-approval__hint">统计口径由后端按任务所属模块工作日计算。</p>
  </section>

  <YdDialog v-model:visible="traceVisible" :title="traceTitle" :width="980" :show-footer="true">
    <div v-if="traceLoading" class="yd-approval__hint">加载中…</div>
    <div v-else class="yd-approval__trace">
      <section v-if="traceInstance" class="yd-approval__block">
        <h4 class="yd-approval__block-title">实例详情</h4>
        <div class="yd-approval__grid">
          <p><span>实例编号</span>{{ traceInstance.instanceNo }}</p>
          <p><span>标题</span>{{ traceInstance.title }}</p>
          <p><span>审批流模板</span>{{ traceInstance.flowName }}</p>
          <p><span>业务类型</span>{{ textOf(BIZ_TYPE_LABELS, traceInstance.bizType) }}</p>
          <p><span>业务编号</span>{{ traceInstance.bizNo ?? '—' }}</p>
          <p><span>提交人</span>{{ traceInstance.submitUserName ?? '—' }}</p>
          <p><span>提交时间</span>{{ formatDateTime(traceInstance.submitTime) }}</p>
          <p><span>当前节点</span>{{ traceInstance.currentNodeName ?? '—' }}</p>
          <p><span>状态</span>{{ textOf(INSTANCE_STATUS_LABELS, traceInstance.status) }}</p>
          <p><span>超时次数</span>{{ traceInstance.timeoutCount ?? '—' }}</p>
          <p><span>最晚结束</span>{{ formatDateTime(traceInstance.deadline) }}</p>
          <p><span>实际结束</span>{{ formatDateTime(traceInstance.finishTime) }}</p>
        </div>
      </section>

      <section class="yd-approval__block">
        <h4 class="yd-approval__block-title">节点流转</h4>
        <YdTimeline :items="timelineItems" />
        <p v-if="timelineItems.length === 0" class="yd-approval__empty">暂无审批记录</p>
      </section>

      <section v-if="traceInstance" class="yd-approval__block">
        <h4 class="yd-approval__block-title">任务清单</h4>
        <table class="yd-table">
          <thead>
            <tr>
              <th>节点</th>
              <th>审批人</th>
              <th>状态</th>
              <th>开始时间</th>
              <th>结束时间</th>
              <th>最晚结束</th>
              <th>停留时长</th>
              <th>意见</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="task in traceInstance.tasks" :key="task.id">
              <td>{{ task.nodeName }}</td>
              <td>{{ task.approverName ?? '—' }}</td>
              <td>
                <YdTag :text="textOf(TASK_STATUS_LABELS, task.status)" :type="taskStatusType(task.status)" />
              </td>
              <td>{{ formatDateTime(task.startTime) }}</td>
              <td>{{ formatDateTime(task.endTime) }}</td>
              <td>{{ formatDateTime(task.deadline) }}</td>
              <td>{{ stayText(task.stayMinutes) }}</td>
              <td>{{ task.opinion ?? '—' }}</td>
            </tr>
            <tr v-if="traceInstance.tasks.length === 0">
              <td colspan="8" class="yd-approval__empty">暂无审批任务</td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>

    <template #footer>
      <button type="button" class="yd-btn" @click="traceVisible = false">关闭</button>
    </template>
  </YdDialog>
</template>

<style scoped>
.yd-approval__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
}

.yd-approval__empty,
.yd-approval__hint {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-approval__stat {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 12px;
  padding: 14px 16px;
}

.yd-approval__stat-title {
  font-size: 13px;
  font-weight: 600;
}

.yd-approval__stat-total {
  color: var(--yd-text-secondary);
  font-size: 12px;
}

.yd-approval__trace {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.yd-approval__block-title {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 600;
}

.yd-approval__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 8px 16px;
  font-size: 12px;
}

.yd-approval__grid > p {
  display: flex;
  gap: 8px;
}

.yd-approval__grid > p > span:first-child {
  min-width: 84px;
  color: var(--yd-text-tertiary);
}
</style>
