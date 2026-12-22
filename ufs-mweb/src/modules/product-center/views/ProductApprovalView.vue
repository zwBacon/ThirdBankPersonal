<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { approvalApi, approvalFlowApi } from '@/modules/product-center/api/product-center'
import { configApi } from '@/modules/config-center/api'
import type {
  ApprovalFlow,
  ApprovalFlowPageQuery,
  ApprovalInstance,
  ApprovalNode,
  ApprovalTask,
} from '@/modules/product-center/types/approval'
import type { ApproverOrgVO } from '@/modules/config-center/types'
import type { AppError, PageResult } from '@/types/api'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import Modal from '@/components/Modal.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import Tabs from '@/components/Tabs.vue'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const { success: toastSuccess, error: toastError, warning: toastWarning } = useMessage()

const bizTypeDict = useDict('APPROVAL_TYPE')
const lifecycleDict = useDict('LIFECYCLE_STAGE')
const approvalStatusDict = useDict('APPROVAL_STATUS')
const changeLevelDict = useDict('CHANGE_LEVEL')

function asTheme(theme: string): StatusTheme {
  return theme as StatusTheme
}

function unwrap<T>(res: unknown): T {
  const body = res as { data?: unknown }
  if (body && typeof body === 'object' && 'data' in body && body.data !== undefined) {
    return body.data as T
  }
  return res as T
}

function toPage<T>(res: unknown): PageResult<T> {
  const body = ((res as { data?: unknown })?.data ?? res) as {
    records?: T[]
    total?: string | number
    pageNum?: string | number
    pageSize?: string | number
  }
  return {
    code: '200',
    success: true,
    pageNum: String(body?.pageNum ?? 1),
    pageSize: String(body?.pageSize ?? 10),
    pages: '0',
    total: String(body?.total ?? 0),
    records: body?.records ?? [],
  }
}

const activeTab = ref<'todo' | 'history' | 'flows'>('todo')
const tabs = [
  { key: 'todo', label: '待审批任务' },
  { key: 'history', label: '审批历史' },
  { key: 'flows', label: '审批流配置' },
]

interface TodoQuery {
  pageNum: number
  pageSize: number
  bizType: string
  lifecycleStage: string
  urgency: string
}

const {
  rows: todoRows, total: todoTotal, pageNum: todoPage, pageSize: todoPageSize,
  loading: todoLoading, error: todoError, query: todoQuery, load: todoLoad,
  search: todoSearch, reset: todoReset,
} = useTable<ApprovalTask, TodoQuery>({
  initialQuery: { pageNum: 1, pageSize: 10, bizType: '', lifecycleStage: '', urgency: '' },
  fetcher: async (q) => toPage<ApprovalTask>(await approvalApi.todoTasks({
    pageNum: q.pageNum,
    pageSize: q.pageSize,
    bizType: q.bizType || undefined,
    lifecycleStage: q.lifecycleStage || undefined,
    urgency: q.urgency || undefined,
  })),
})

const todoColumns: Column[] = [
  { key: 'productName', title: '产品名称', slot: true },
  { key: 'productCode', title: '产品编码', width: 130, slot: true },
  { key: 'bizType', title: '审批类型', width: 110, slot: true },
  { key: 'lifecycleStage', title: '生命周期', width: 110, slot: true },
  { key: 'nodeName', title: '当前节点', width: 130 },
  { key: 'submitterName', title: '提交人', width: 100, slot: true },
  { key: 'submittedAt', title: '提交时间', width: 160, slot: true },
  { key: 'urgency', title: '紧急程度', width: 100, slot: true },
  { key: 'actions', title: '操作', width: 150, slot: true },
]

interface HistoryQuery {
  pageNum: number
  pageSize: number
  bizType: string
  result: string
  startDate: string
  endDate: string
}

const {
  rows: historyRows, total: historyTotal, pageNum: historyPage, pageSize: historyPageSize,
  loading: historyLoading, error: historyError, query: historyQuery, load: historyLoad,
  search: historySearch, reset: historyReset,
} = useTable<ApprovalTask, HistoryQuery>({
  initialQuery: { pageNum: 1, pageSize: 10, bizType: '', result: '', startDate: '', endDate: '' },
  fetcher: async (q) => toPage<ApprovalTask>(await approvalApi.history({
    pageNum: q.pageNum,
    pageSize: q.pageSize,
    bizType: q.bizType || undefined,
    result: q.result || undefined,
    startDate: q.startDate || undefined,
    endDate: q.endDate || undefined,
  })),
})

const historyColumns: Column[] = [
  { key: 'productName', title: '产品名称', slot: true },
  { key: 'bizType', title: '审批类型', width: 110, slot: true },
  { key: 'nodeName', title: '审批节点', width: 130 },
  { key: 'approverName', title: '审批人', width: 100, slot: true },
  { key: 'taskStatus', title: '审批结果', width: 100, slot: true },
  { key: 'commentText', title: '审批意见', slot: true },
  { key: 'handledAt', title: '处理时间', width: 160, slot: true },
  { key: 'actions', title: '操作', width: 80, slot: true },
]

interface FlowQuery {
  pageNum: number
  pageSize: number
  keyword: string
  bizType: string
  status: string
}

const {
  rows: flowRows, total: flowTotal, pageNum: flowPage, pageSize: flowPageSize,
  loading: flowLoading, error: flowError, query: flowQuery, load: flowLoad,
  search: flowSearch, reset: flowReset,
} = useTable<ApprovalFlow, FlowQuery>({
  initialQuery: { pageNum: 1, pageSize: 10, keyword: '', bizType: '', status: '' },
  fetcher: async (q) => toPage<ApprovalFlow>(await approvalFlowApi.page({
    pageNum: q.pageNum,
    pageSize: q.pageSize,
    keyword: q.keyword || undefined,
    bizType: q.bizType || undefined,
    status: q.status || undefined,
  })),
})

const flowColumns: Column[] = [
  { key: 'flowCode', title: '流编码', width: 170, slot: true },
  { key: 'flowName', title: '流名称' },
  { key: 'bizType', title: '业务类型', width: 110, slot: true },
  { key: 'nodes', title: '节点链路', slot: true },
  { key: 'status', title: '状态', width: 90, slot: true },
  { key: 'actions', title: '操作', width: 190, slot: true },
]

const stats = computed(() => [
  { label: '待审批任务', value: todoTotal.value, tone: 'primary' },
  { label: '审批历史', value: historyTotal.value, tone: 'info' },
  { label: '审批流模板', value: flowTotal.value, tone: 'neutral' },
])

const handleModal = reactive<{
  open: boolean
  task: ApprovalTask | null
  action: 'APPROVE' | 'REJECT' | 'TRANSFER'
  commentText: string
  approverId: string
  approverName: string
  approverRole: string
  submitting: boolean
}>({
  open: false,
  task: null,
  action: 'APPROVE',
  commentText: '',
  approverId: '',
  approverName: '',
  approverRole: '',
  submitting: false,
})

function openHandle(row: ApprovalTask) {
  handleModal.open = true
  handleModal.task = row
  handleModal.action = 'APPROVE'
  handleModal.commentText = ''
  handleModal.approverId = ''
  handleModal.approverName = ''
  handleModal.approverRole = ''
}

async function submitHandle() {
  const task = handleModal.task
  if (!task) return
  if (handleModal.action === 'REJECT' && !handleModal.commentText.trim()) {
    toastWarning('驳回必须填写审批意见')
    return
  }
  if (handleModal.action === 'TRANSFER' && (!handleModal.approverId.trim() || !handleModal.approverName.trim())) {
    toastWarning('转办需填写接收人 ID 与姓名')
    return
  }
  handleModal.submitting = true
  try {
    await approvalApi.handleTask({
      taskId: task.id,
      action: handleModal.action,
      commentText: handleModal.commentText.trim() || undefined,
      approverId: handleModal.approverId.trim() || undefined,
      approverName: handleModal.approverName.trim() || undefined,
      approverRole: handleModal.approverRole.trim() || undefined,
    })
    toastSuccess(handleModal.action === 'APPROVE' ? '审批已通过' : handleModal.action === 'REJECT' ? '已驳回' : '已转办')
    handleModal.open = false
    todoLoad()
    historyLoad()
  } catch (e) {
    toastError((e as AppError).message || '审批处理失败')
  } finally {
    handleModal.submitting = false
  }
}

const detailModal = reactive<{
  open: boolean
  loading: boolean
  error: AppError | null
  instance: ApprovalInstance | null
  tasks: ApprovalTask[]
}>({
  open: false,
  loading: false,
  error: null,
  instance: null,
  tasks: [],
})

async function openDetail(task: ApprovalTask | ApprovalInstance) {
  const instanceId = 'instanceId' in task ? task.instanceId : task.id
  detailModal.open = true
  detailModal.loading = true
  detailModal.error = null
  detailModal.instance = null
  detailModal.tasks = []
  try {
    const res = await approvalApi.instanceDetail(instanceId)
    const detail = unwrap<{ instance: ApprovalInstance; tasks: ApprovalTask[] }>(res)
    detailModal.instance = detail?.instance ?? null
    detailModal.tasks = detail?.tasks ?? []
  } catch (e) {
    detailModal.error = e as AppError
  } finally {
    detailModal.loading = false
  }
}

async function withdrawCurrent() {
  const instance = detailModal.instance
  if (!instance) return
  try {
    await approvalApi.withdraw(instance.id)
    toastSuccess('审批已撤回')
    detailModal.open = false
    todoLoad()
    historyLoad()
  } catch (e) {
    toastError((e as AppError).message || '撤回失败')
  }
}

const confirmModal = reactive<{
  open: boolean
  title: string
  message: string
  action: (() => Promise<void>) | null
  submitting: boolean
}>({
  open: false,
  title: '',
  message: '',
  action: null,
  submitting: false,
})

function openConfirm(title: string, message: string, action: () => Promise<void>) {
  confirmModal.open = true
  confirmModal.title = title
  confirmModal.message = message
  confirmModal.action = action
}

async function runConfirm() {
  if (!confirmModal.action) return
  confirmModal.submitting = true
  try {
    await confirmModal.action()
    confirmModal.open = false
  } finally {
    confirmModal.submitting = false
  }
}

const approverTree = ref<ApproverOrgVO[]>([])

async function loadApproverTree() {
  if (approverTree.value.length) return
  try {
    approverTree.value = await configApi.approverTree()
  } catch {
    approverTree.value = []
  }
}

const flowModal = reactive<{
  open: boolean
  mode: 'create' | 'edit'
  submitting: boolean
  loading: boolean
  id: string
  flowCode: string
  flowName: string
  bizType: string
  status: 'DRAFT' | 'ACTIVE' | 'DISABLED'
  allowCc: number
  allowSelfApprove: number
  instanceTitleTemplate: string
  description: string
  nodes: ApprovalNode[]
}>({
  open: false,
  mode: 'create',
  submitting: false,
  loading: false,
  id: '',
  flowCode: '',
  flowName: '',
  bizType: 'PRODUCT',
  status: 'DRAFT',
  allowCc: 1,
  allowSelfApprove: 0,
  instanceTitleTemplate: '',
  description: '',
  nodes: [],
})

function defaultNode(): ApprovalNode {
  return {
    nodeName: '初审',
    rejectStrategy: 'TO_INITIATOR',
    commentRequired: 1,
    allowCc: 0,
    status: 'ACTIVE',
  }
}

function openCreateFlow() {
  flowModal.open = true
  flowModal.mode = 'create'
  flowModal.loading = false
  flowModal.id = ''
  flowModal.flowCode = ''
  flowModal.flowName = ''
  flowModal.bizType = 'PRODUCT'
  flowModal.status = 'DRAFT'
  flowModal.allowCc = 1
  flowModal.allowSelfApprove = 0
  flowModal.instanceTitleTemplate = '{产品名称}-研发准入审批'
  flowModal.description = ''
  flowModal.nodes = [defaultNode()]
  void loadApproverTree()
}

async function openEditFlow(row: ApprovalFlow) {
  flowModal.open = true
  flowModal.mode = 'edit'
  flowModal.loading = true
  flowModal.id = row.id
  flowModal.flowCode = row.flowCode
  flowModal.flowName = row.flowName
  flowModal.bizType = row.bizType
  flowModal.status = row.status
  flowModal.allowCc = row.allowCc ?? 1
  flowModal.allowSelfApprove = row.allowSelfApprove ?? 0
  flowModal.instanceTitleTemplate = row.instanceTitleTemplate || ''
  flowModal.description = row.description || ''
  flowModal.nodes = []
  void loadApproverTree()
  try {
    const res = await approvalFlowApi.detail(row.id)
    const flow = unwrap<ApprovalFlow>(res)
    flowModal.nodes = flow?.nodes?.length ? flow.nodes.map((n) => ({ ...n })) : [defaultNode()]
  } catch {
    flowModal.nodes = [defaultNode()]
  } finally {
    flowModal.loading = false
  }
}

function addNode() {
  flowModal.nodes.push(defaultNode())
}

function removeNode(index: number) {
  flowModal.nodes.splice(index, 1)
}

function moveNode(index: number, offset: number) {
  const target = index + offset
  if (target < 0 || target >= flowModal.nodes.length) return
  const [item] = flowModal.nodes.splice(index, 1)
  if (item) flowModal.nodes.splice(target, 0, item)
}

function deptOptions(node: ApprovalNode) {
  const org = approverTree.value.find((o) => String(o.id) === String(node.approverOrgId))
  return org?.depts || []
}

function positionOptions(node: ApprovalNode) {
  const dept = deptOptions(node).find((d) => String(d.id) === String(node.approverDeptId))
  return dept?.positions || []
}

function userOptions(node: ApprovalNode) {
  const position = positionOptions(node).find((p) => String(p.id) === String(node.approverPositionId))
  return position?.users || []
}

function onNodeOrgChange(node: ApprovalNode) {
  node.approverDeptId = null
  node.approverPositionId = null
  node.approverUserId = null
  node.approverOrgName = approverTree.value.find((o) => String(o.id) === String(node.approverOrgId))?.orgName || null
}

function onNodeDeptChange(node: ApprovalNode) {
  node.approverPositionId = null
  node.approverUserId = null
  node.approverDeptName = deptOptions(node).find((d) => String(d.id) === String(node.approverDeptId))?.deptName || null
}

function onNodePositionChange(node: ApprovalNode) {
  node.approverUserId = null
  node.approverPositionName = positionOptions(node)
    .find((p) => String(p.id) === String(node.approverPositionId))?.positionName || null
}

function onNodeUserChange(node: ApprovalNode) {
  node.approverUserName = userOptions(node)
    .find((u) => String(u.id) === String(node.approverUserId))?.realName || null
}

async function saveFlow() {
  if (!flowModal.flowCode.trim() || !flowModal.flowName.trim() || !flowModal.bizType) {
    toastWarning('请填写流编码、流名称与业务类型')
    return
  }
  if (!flowModal.nodes.length) {
    toastWarning('至少配置一个审批节点')
    return
  }
  if (flowModal.nodes.some((n) => !n.nodeName.trim())) {
    toastWarning('审批节点名称不能为空')
    return
  }
  if (flowModal.status === 'ACTIVE' && flowModal.nodes.some((n) => !n.approverUserId)) {
    toastWarning('启用流程前需为每个节点指定审批人')
    return
  }
  if (flowModal.status === 'ACTIVE') {
    for (const node of flowModal.nodes) {
      const result = await configApi.validateApprover({
        orgId: node.approverOrgId,
        deptId: node.approverDeptId,
        positionId: node.approverPositionId,
        userId: node.approverUserId,
      })
      if (!result.qualified) {
        toastWarning(`节点「${node.nodeName}」：${result.messages.join('；')}`)
        return
      }
    }
  }
  const payload = {
    flowCode: flowModal.flowCode.trim(),
    flowName: flowModal.flowName.trim(),
    bizType: flowModal.bizType,
    status: flowModal.status,
    allowCc: flowModal.allowCc,
    allowSelfApprove: flowModal.allowSelfApprove,
    instanceTitleTemplate: flowModal.instanceTitleTemplate,
    description: flowModal.description,
    nodes: flowModal.nodes.map((node) => ({
      nodeName: node.nodeName.trim(),
      approverOrgId: node.approverOrgId || null,
      approverOrgName: node.approverOrgName || null,
      approverDeptId: node.approverDeptId || null,
      approverDeptName: node.approverDeptName || null,
      approverPositionId: node.approverPositionId || null,
      approverPositionName: node.approverPositionName || null,
      approverUserId: node.approverUserId || null,
      approverUserName: node.approverUserName || null,
      rejectStrategy: node.rejectStrategy,
      allowCc: node.allowCc ?? 0,
      timeoutHours: node.timeoutHours ?? null,
      timeoutAction: node.timeoutAction || null,
      commentRequired: node.commentRequired ?? 1,
      status: node.status || 'ACTIVE',
      description: node.description || null,
    })),
  }
  flowModal.submitting = true
  try {
    if (flowModal.mode === 'create') {
      await approvalFlowApi.create(payload)
      toastSuccess('审批流已创建')
    } else {
      await approvalFlowApi.update(flowModal.id, payload)
      toastSuccess('审批流已更新')
    }
    flowModal.open = false
    flowLoad()
  } catch (e) {
    toastError((e as AppError).message || '保存失败')
  } finally {
    flowModal.submitting = false
  }
}

function toggleFlow(row: ApprovalFlow) {
  const next: 'ACTIVE' | 'DISABLED' = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  openConfirm(
    next === 'ACTIVE' ? '启用审批流' : '停用审批流',
    `确认${next === 'ACTIVE' ? '启用' : '停用'}「${row.flowName}」？同一业务类型仅保留一条启用中的流程。`,
    async () => {
      try {
        await approvalFlowApi.toggle(row.id, next)
        toastSuccess(next === 'ACTIVE' ? '已启用' : '已停用')
        flowLoad()
      } catch (e) {
        toastError((e as AppError).message || '操作失败')
      }
    },
  )
}

function removeFlow(row: ApprovalFlow) {
  openConfirm('删除审批流', `确认删除「${row.flowName}」？已产生审批实例的流程不可删除。`, async () => {
    try {
      await approvalFlowApi.remove(row.id)
      toastSuccess('审批流已删除')
      flowLoad()
    } catch (e) {
      toastError((e as AppError).message || '删除失败')
    }
  })
}

function nodeChain(row: ApprovalFlow): string {
  return row.nodes?.length
    ? row.nodes.map((n) => `${n.nodeName}${n.approverUserName ? '（' + n.approverUserName + '）' : ''}`).join(' → ')
    : '—'
}

function switchTab(tab: string) {
  activeTab.value = tab as typeof activeTab.value
  if (tab === 'todo') todoLoad()
  else if (tab === 'history') historyLoad()
  else if (tab === 'flows') flowLoad()
}
</script>

<template>
  <div class="au-page approval-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">审批中心</span>
      </nav>
    </header>

    <section class="stat-grid">
      <div v-for="item in stats" :key="item.label" class="stat-card" :class="`stat-card--${item.tone}`">
        <span class="stat-card__label">{{ item.label }}</span>
        <span class="stat-card__value">{{ item.value }}</span>
      </div>
    </section>

    <Tabs :model-value="activeTab" :tabs="tabs" @change="switchTab" />

    <div v-if="activeTab === 'todo'" class="tab-content">
      <form class="filter-bar" @submit.prevent="todoSearch">
        <div class="filter-bar__field">
          <DictSelect v-model="todoQuery.bizType" dict-code="APPROVAL_TYPE" placeholder="审批类型" clearable />
        </div>
        <div class="filter-bar__field">
          <DictSelect v-model="todoQuery.lifecycleStage" dict-code="LIFECYCLE_STAGE" placeholder="生命周期" clearable />
        </div>
        <div class="filter-bar__field">
          <DictSelect v-model="todoQuery.urgency" dict-code="CHANGE_LEVEL" placeholder="紧急程度" clearable />
        </div>
        <div class="filter-bar__actions">
          <button class="au-btn-primary" type="submit">查询</button>
          <button class="au-btn-ghost" type="button" @click="todoReset">重置</button>
        </div>
      </form>

      <DataTable :loading="todoLoading" :error="todoError" :columns="todoColumns" :data="todoRows" empty-text="暂无待审批任务"
        @retry="todoLoad">
        <template #cell-productName="{ row }">
          <b class="cell-strong">{{ row.productName || row.bizTitle || '—' }}</b>
        </template>
        <template #cell-productCode="{ row }">
          <span class="cell-mono">{{ row.productCode || '—' }}</span>
        </template>
        <template #cell-bizType="{ row }">
          {{ bizTypeDict.labelOf(row.bizType) || row.bizType || '—' }}
        </template>
        <template #cell-lifecycleStage="{ row }">
          <StatusTag v-if="row.lifecycleStage" :theme="asTheme(lifecycleDict.themeOf(row.lifecycleStage))">
            {{ lifecycleDict.labelOf(row.lifecycleStage) || row.lifecycleStage }}
          </StatusTag>
          <span v-else>—</span>
        </template>
        <template #cell-submitterName="{ row }">{{ row.submitterName || '—' }}</template>
        <template #cell-submittedAt="{ row }">
          <span class="cell-mono">{{ formatDateTime(row.submittedAt) }}</span>
        </template>
        <template #cell-urgency="{ row }">
          <StatusTag :theme="asTheme(changeLevelDict.themeOf(row.urgency))">
            {{ changeLevelDict.labelOf(row.urgency) || '—' }}
          </StatusTag>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <button class="link-btn" type="button" @click="openHandle(row)">处理</button>
            <button class="link-btn" type="button" @click="openDetail(row)">详情</button>
          </div>
        </template>
      </DataTable>
      <div class="pager-wrap">
        <Pagination v-model:page="todoPage" v-model:page-size="todoPageSize" :total="todoTotal" @change="todoLoad" />
      </div>
    </div>

    <div v-else-if="activeTab === 'history'" class="tab-content">
      <form class="filter-bar" @submit.prevent="historySearch">
        <div class="filter-bar__field">
          <DictSelect v-model="historyQuery.bizType" dict-code="APPROVAL_TYPE" placeholder="审批类型" clearable />
        </div>
        <div class="filter-bar__field">
          <DictSelect v-model="historyQuery.result" dict-code="APPROVAL_STATUS" placeholder="审批结果" clearable />
        </div>
        <div class="filter-bar__field">
          <input v-model="historyQuery.startDate" class="filter-input" type="date" />
        </div>
        <div class="filter-bar__field">
          <input v-model="historyQuery.endDate" class="filter-input" type="date" />
        </div>
        <div class="filter-bar__actions">
          <button class="au-btn-primary" type="submit">查询</button>
          <button class="au-btn-ghost" type="button" @click="historyReset">重置</button>
        </div>
      </form>

      <DataTable :loading="historyLoading" :error="historyError" :columns="historyColumns" :data="historyRows"
        empty-text="暂无审批历史" @retry="historyLoad">
        <template #cell-productName="{ row }">
          <b class="cell-strong">{{ row.productName || row.bizTitle || '—' }}</b>
        </template>
        <template #cell-bizType="{ row }">
          {{ bizTypeDict.labelOf(row.bizType) || row.bizType || '—' }}
        </template>
        <template #cell-approverName="{ row }">{{ row.approverName || '—' }}</template>
        <template #cell-taskStatus="{ row }">
          <StatusTag :theme="asTheme(approvalStatusDict.themeOf(row.taskStatus))">
            {{ approvalStatusDict.labelOf(row.taskStatus) || '—' }}
          </StatusTag>
        </template>
        <template #cell-commentText="{ row }">
          <span class="cell-soft">{{ row.commentText || '—' }}</span>
        </template>
        <template #cell-handledAt="{ row }">
          <span class="cell-mono">{{ formatDateTime(row.handledAt) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <button class="link-btn" type="button" @click="openDetail(row)">详情</button>
        </template>
      </DataTable>
      <div class="pager-wrap">
        <Pagination v-model:page="historyPage" v-model:page-size="historyPageSize" :total="historyTotal"
          @change="historyLoad" />
      </div>
    </div>

    <div v-else-if="activeTab === 'flows'" class="tab-content">
      <form class="filter-bar" @submit.prevent="flowSearch">
        <div class="filter-bar__field">
          <input v-model="flowQuery.keyword" class="filter-input" type="text" placeholder="流编码 / 流名称" />
        </div>
        <div class="filter-bar__field">
          <DictSelect v-model="flowQuery.bizType" dict-code="APPROVAL_TYPE" placeholder="业务类型" clearable />
        </div>
        <div class="filter-bar__field">
          <select v-model="flowQuery.status" class="filter-input">
            <option value="">全部状态</option>
            <option value="DRAFT">草稿</option>
            <option value="ACTIVE">启用</option>
            <option value="DISABLED">停用</option>
          </select>
        </div>
        <div class="filter-bar__actions">
          <button class="au-btn-primary" type="submit">查询</button>
          <button class="au-btn-ghost" type="button" @click="flowReset">重置</button>
          <button class="au-btn-primary" type="button" @click="openCreateFlow">新建审批流</button>
        </div>
      </form>

      <DataTable :loading="flowLoading" :error="flowError" :columns="flowColumns" :data="flowRows" empty-text="暂无审批流模板"
        @retry="flowLoad">
        <template #cell-flowCode="{ row }">
          <span class="cell-mono">{{ row.flowCode }}</span>
        </template>
        <template #cell-bizType="{ row }">
          {{ bizTypeDict.labelOf(row.bizType) || row.bizType || '—' }}
        </template>
        <template #cell-nodes="{ row }">
          <span class="cell-soft">{{ nodeChain(row) }}</span>
        </template>
        <template #cell-status="{ row }">
          <StatusTag :theme="row.status === 'ACTIVE' ? 'success' : row.status === 'DRAFT' ? 'default' : 'warning'">
            {{ row.status === 'ACTIVE' ? '启用中' : row.status === 'DRAFT' ? '草稿' : '已停用' }}
          </StatusTag>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <button class="link-btn" type="button" @click="openEditFlow(row)">编辑</button>
            <button class="link-btn" type="button" @click="toggleFlow(row)">
              {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
            </button>
            <button class="link-btn link-btn--danger" type="button" @click="removeFlow(row)">删除</button>
          </div>
        </template>
      </DataTable>
      <div class="pager-wrap">
        <Pagination v-model:page="flowPage" v-model:page-size="flowPageSize" :total="flowTotal" @change="flowLoad" />
      </div>
    </div>

    <Modal v-model:open="handleModal.open" title="审批处理" width="560px">
      <div v-if="handleModal.task" class="form-stack">
        <div class="form-row">
          <span class="form-label">产品</span>
          <span class="form-value">
            {{ handleModal.task.productName || handleModal.task.bizTitle || '—' }}
            <span class="cell-mono">（{{ handleModal.task.productCode || handleModal.task.instanceCode || '—' }}）</span>
          </span>
        </div>
        <div class="form-row">
          <span class="form-label">当前节点</span>
          <span class="form-value">{{ handleModal.task.nodeName || '—' }}</span>
        </div>
        <div class="form-row">
          <span class="form-label">审批动作</span>
          <div class="action-group">
            <label class="action-option" :class="{ active: handleModal.action === 'APPROVE' }">
              <input v-model="handleModal.action" type="radio" value="APPROVE" /> 通过
            </label>
            <label class="action-option" :class="{ active: handleModal.action === 'REJECT' }">
              <input v-model="handleModal.action" type="radio" value="REJECT" /> 驳回
            </label>
            <label class="action-option" :class="{ active: handleModal.action === 'TRANSFER' }">
              <input v-model="handleModal.action" type="radio" value="TRANSFER" /> 转办
            </label>
          </div>
        </div>
        <div v-if="handleModal.action === 'TRANSFER'" class="form-row">
          <span class="form-label">接收人</span>
          <div class="inline-inputs">
            <input v-model="handleModal.approverId" class="filter-input" type="text" placeholder="接收人 ID" />
            <input v-model="handleModal.approverName" class="filter-input" type="text" placeholder="接收人姓名" />
            <input v-model="handleModal.approverRole" class="filter-input" type="text" placeholder="角色（可选）" />
          </div>
        </div>
        <div class="form-row form-row--block">
          <span class="form-label">审批意见</span>
          <textarea v-model="handleModal.commentText" class="form-textarea" rows="3"
            :placeholder="handleModal.action === 'REJECT' ? '驳回必须填写意见' : '选填'" />
        </div>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="handleModal.open = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="handleModal.submitting" @click="submitHandle">
          {{ handleModal.submitting ? '提交中…' : '确认提交' }}
        </button>
      </template>
    </Modal>

    <Modal v-model:open="detailModal.open" title="审批详情" width="760px">
      <div v-if="detailModal.loading" class="detail-hint">加载中…</div>
      <div v-else-if="detailModal.error" class="detail-hint is-error">{{ detailModal.error.message || '加载失败' }}</div>
      <div v-else-if="!detailModal.instance" class="detail-hint">暂无审批详情</div>
      <div v-else class="detail">
        <section class="detail__section">
          <h4 class="detail__title">审批实例</h4>
          <dl class="detail__grid">
            <div>
              <dt>实例编码</dt>
              <dd class="cell-mono">{{ detailModal.instance.instanceCode || '—' }}</dd>
            </div>
            <div>
              <dt>审批类型</dt>
              <dd>{{ bizTypeDict.labelOf(detailModal.instance.bizType) || detailModal.instance.bizType || '—' }}</dd>
            </div>
            <div>
              <dt>审批状态</dt>
              <dd>
                <StatusTag :theme="asTheme(approvalStatusDict.themeOf(detailModal.instance.status))">
                  {{ approvalStatusDict.labelOf(detailModal.instance.status) || '—' }}
                </StatusTag>
              </dd>
            </div>
            <div>
              <dt>业务标题</dt>
              <dd>{{ detailModal.instance.bizTitle || '—' }}</dd>
            </div>
            <div>
              <dt>提交人</dt>
              <dd>{{ detailModal.instance.submitterName || '—' }}</dd>
            </div>
            <div>
              <dt>提交时间</dt>
              <dd class="cell-mono">{{ formatDateTime(detailModal.instance.submittedAt) }}</dd>
            </div>
            <div>
              <dt>紧急程度</dt>
              <dd>{{ changeLevelDict.labelOf(detailModal.instance.urgency) || '—' }}</dd>
            </div>
            <div>
              <dt>完成时间</dt>
              <dd class="cell-mono">{{ formatDateTime(detailModal.instance.completedAt) }}</dd>
            </div>
          </dl>
        </section>

        <section class="detail__section">
          <h4 class="detail__title">审批节点</h4>
          <ol class="timeline">
            <li v-for="task in detailModal.tasks" :key="task.id" class="timeline__item"
              :class="`timeline__item--${(task.taskStatus || '').toLowerCase()}`">
              <div class="timeline__head">
                <span class="timeline__node">{{ task.nodeName || '—' }}</span>
                <StatusTag :theme="asTheme(approvalStatusDict.themeOf(task.taskStatus))">
                  {{ approvalStatusDict.labelOf(task.taskStatus) || task.taskStatus }}
                </StatusTag>
              </div>
              <div class="timeline__meta">
                <span>审批人：{{ task.approverName || '待指派' }}</span>
                <span v-if="task.handledAt">处理时间：{{ formatDateTime(task.handledAt) }}</span>
              </div>
              <div v-if="task.commentText" class="timeline__comment">{{ task.commentText }}</div>
            </li>
            <li v-if="!detailModal.tasks.length" class="detail__empty">—</li>
          </ol>
        </section>
      </div>
      <template #footer>
        <button v-if="detailModal.instance?.status === 'PENDING'" class="au-btn-ghost" type="button"
          @click="withdrawCurrent">撤回审批</button>
        <button class="au-btn-ghost" type="button" @click="detailModal.open = false">关闭</button>
      </template>
    </Modal>

    <Modal v-model:open="flowModal.open" :title="flowModal.mode === 'create' ? '新建审批流' : '编辑审批流'" width="980px">
      <div v-if="flowModal.loading" class="detail-hint">加载中…</div>
      <div v-else class="form-stack">
        <div class="form-row">
          <span class="form-label">流编码</span>
          <input v-model="flowModal.flowCode" class="filter-input" type="text" />
          <span class="form-label">流名称</span>
          <input v-model="flowModal.flowName" class="filter-input" type="text" />
        </div>
        <div class="form-row">
          <span class="form-label">业务类型</span>
          <DictSelect v-model="flowModal.bizType" dict-code="APPROVAL_TYPE" placeholder="请选择业务类型" />
          <span class="form-label">状态</span>
          <select v-model="flowModal.status" class="filter-input">
            <option value="DRAFT">草稿</option>
            <option value="ACTIVE">启用</option>
            <option value="DISABLED">停用</option>
          </select>
        </div>
        <div class="form-row">
          <span class="form-label">允许抄送</span>
          <select v-model.number="flowModal.allowCc" class="filter-input">
            <option :value="1">是</option>
            <option :value="0">否</option>
          </select>
          <span class="form-label">允许自审</span>
          <select v-model.number="flowModal.allowSelfApprove" class="filter-input">
            <option :value="1">是</option>
            <option :value="0">否</option>
          </select>
        </div>
        <div class="form-row">
          <span class="form-label">标题模板</span>
          <input v-model="flowModal.instanceTitleTemplate" class="filter-input" type="text"
            placeholder="如 {产品名称}-研发准入审批" />
        </div>
        <div class="form-row">
          <span class="form-label">流程说明</span>
          <input v-model="flowModal.description" class="filter-input" type="text" />
        </div>
        <div class="form-row form-row--block">
          <div class="node-editor">
            <div v-for="(node, index) in flowModal.nodes" :key="index" class="node-row node-row--wide">
              <span class="node-index">{{ index + 1 }}</span>
              <input v-model="node.nodeName" class="filter-input node-name" type="text" placeholder="节点名称" />
              <select v-model="node.approverOrgId" class="filter-input" @change="onNodeOrgChange(node)">
                <option value="">选择机构</option>
                <option v-for="o in approverTree" :key="o.id" :value="o.id">{{ o.orgName }}</option>
              </select>
              <select v-model="node.approverDeptId" class="filter-input" @change="onNodeDeptChange(node)">
                <option value="">选择部门</option>
                <option v-for="d in deptOptions(node)" :key="d.id" :value="d.id">{{ d.deptName }}</option>
              </select>
              <select v-model="node.approverPositionId" class="filter-input" @change="onNodePositionChange(node)">
                <option value="">选择岗位</option>
                <option v-for="p in positionOptions(node)" :key="p.id" :value="p.id">{{ p.positionName }}</option>
              </select>
              <select v-model="node.approverUserId" class="filter-input" @change="onNodeUserChange(node)">
                <option value="">选择审批人</option>
                <option v-for="u in userOptions(node)" :key="u.id" :value="u.id">{{ u.realName }}</option>
              </select>
              <select v-model="node.rejectStrategy" class="filter-input">
                <option value="TO_INITIATOR">退回发起人</option>
                <option value="TO_PREV">退回上一节点</option>
                <option value="TO_NODE">退回指定节点</option>
                <option value="TERMINATE">终止流程</option>
              </select>
              <select v-model.number="node.commentRequired" class="filter-input">
                <option :value="1">意见必填</option>
                <option :value="0">意见选填</option>
              </select>
              <button class="link-btn" type="button" :disabled="index === 0" @click="moveNode(index, -1)">上移</button>
              <button class="link-btn" type="button" :disabled="index === flowModal.nodes.length - 1"
                @click="moveNode(index, 1)">下移</button>
              <button class="link-btn link-btn--danger" type="button" @click="removeNode(index)">删除</button>
            </div>
            <button class="node-add" type="button" @click="addNode">+ 添加节点</button>
            <p class="detail__empty">
              审批人仅展示启用且开放审批资格的机构、部门、岗位与用户；启用流程前逐个节点校验审批资格。
            </p>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="flowModal.open = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="flowModal.submitting" @click="saveFlow">
          {{ flowModal.submitting ? '保存中…' : '保存' }}
        </button>
      </template>
    </Modal>

    <Modal v-model:open="confirmModal.open" :title="confirmModal.title" width="420px">
      <p class="confirm-text">{{ confirmModal.message }}</p>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="confirmModal.open = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="confirmModal.submitting" @click="runConfirm">
          {{ confirmModal.submitting ? '处理中…' : '确认' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.approval-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 8px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 16px 18px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 10px;
  background: var(--bg-panel, #fff);
}

.stat-card__label {
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.stat-card__value {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.stat-card--primary .stat-card__value {
  color: var(--primary, #6c5ce7);
}

.stat-card--info .stat-card__value {
  color: #0ea5e9;
}

.tab-content {
  margin-top: 20px;
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  margin-bottom: 12px;
}

.filter-bar__actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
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
  min-width: 150px;
  font-family: inherit;
}

.cell-strong {
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.cell-soft {
  color: var(--text-secondary, #5a5a7a);
}

.cell-mono {
  font-variant-numeric: tabular-nums;
  color: var(--text-secondary, #5a5a7a);
  font-size: 11.5px;
}

.row-actions {
  display: flex;
  gap: 10px;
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
  opacity: 0.4;
  cursor: not-allowed;
}

.link-btn--danger {
  color: #dc2626;
}

.form-stack {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.form-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.form-row--block {
  align-items: flex-start;
  flex-direction: column;
  gap: 8px;
}

.form-label {
  width: 76px;
  flex-shrink: 0;
  font-size: 12.5px;
  color: var(--text-tertiary, #8a8699);
}

.form-value {
  font-size: 13px;
  color: var(--text-primary, #23202e);
}

.form-row .filter-input,
.form-row .au-select {
  flex: 1;
}

.form-textarea {
  width: 100%;
  padding: 8px 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  font-size: 13px;
  font-family: inherit;
  color: var(--text-primary, #23202e);
  resize: vertical;
  outline: none;
}

.action-group {
  display: flex;
  gap: 10px;
}

.action-option {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 14px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  font-size: 12.5px;
  color: var(--text-secondary, #5a5a7a);
  cursor: pointer;
}

.action-option.active {
  border-color: var(--primary, #6c5ce7);
  color: var(--primary, #6c5ce7);
  background: rgba(108, 92, 231, 0.06);
}

.action-option input {
  accent-color: var(--primary, #6c5ce7);
}

.inline-inputs {
  display: flex;
  gap: 8px;
  flex: 1;
}

.node-editor {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.node-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.node-row--wide {
  flex-wrap: wrap;
  padding: 10px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
  background: var(--bg-subtle, #faf9fd);
}

.node-row--wide .filter-input {
  min-width: 120px;
  flex: 0 1 140px;
}

.node-row--wide .node-name {
  flex: 0 1 150px;
}

.node-index {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: rgba(108, 92, 231, 0.1);
  color: var(--primary, #6c5ce7);
  font-size: 11.5px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.node-add {
  align-self: flex-start;
  border: 1px dashed var(--border, rgba(124, 92, 220, 0.3));
  background: transparent;
  border-radius: 6px;
  padding: 6px 14px;
  font-size: 12.5px;
  color: var(--primary, #6c5ce7);
  cursor: pointer;
  font-family: inherit;
}

.detail {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.detail-hint {
  padding: 24px 0;
  text-align: center;
  font-size: 12.5px;
  color: var(--text-tertiary, #8a8699);
}

.detail-hint.is-error {
  color: #dc2626;
}

.detail__title {
  margin: 0 0 10px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.detail__grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px 16px;
  margin: 0;
}

.detail__grid dt {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}

.detail__grid dd {
  margin: 3px 0 0;
  font-size: 12.5px;
  color: var(--text-primary, #23202e);
}

.timeline {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.timeline__item {
  padding: 10px 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-left: 3px solid var(--border, rgba(124, 92, 220, 0.3));
  border-radius: 6px;
  background: var(--bg-subtle, #f9f8fc);
}

.timeline__item--approved {
  border-left-color: #16a34a;
}

.timeline__item--rejected {
  border-left-color: #dc2626;
}

.timeline__item--cancelled {
  border-left-color: #9ca3af;
}

.timeline__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.timeline__node {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.timeline__meta {
  display: flex;
  gap: 16px;
  margin-top: 4px;
  font-size: 11.5px;
  color: var(--text-tertiary, #8a8699);
}

.timeline__comment {
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--text-secondary, #5a5a7a);
}

.detail__empty {
  padding: 8px 0;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.confirm-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--text-secondary, #5a5a7a);
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}
</style>
