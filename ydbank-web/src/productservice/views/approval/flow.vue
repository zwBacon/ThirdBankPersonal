<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { approvalFlowApi, type FlowVO } from '@/common/api/approval'
import { orgOptionApi, type OrgOptionVO } from '@/configservice/api/org'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import UserCascadeSelect from '@/productservice/components/UserCascadeSelect.vue'
import type { UserCascadeValue } from '@/productservice/components/types'
import {
  YdAddButton,
  YdConfirmDialog,
  YdDialog,
  YdIconButton,
  YdMultiSelect,
  YdRadioGroup,
  YdSelect,
  YdTag,
  YdTextarea,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { message } from '@/common/utils/message'

/**
 * 审批流模板配置（《产品中心》11.11 审批中心，复用《平台能力》10.1）。
 * 产品中心复用平台审批能力：查询与写入一律携带 moduleCode=PRODUCT；
 * 固定三节点（初审 → 复审 → 终审）名称与顺序由后端维护，自定义节点仅可追加在终审之后。
 */
const MODULE_CODE = 'PRODUCT'

const MODULE_LABEL = 'PRODUCT · 产品中心'

const TITLE_PREFIX = '${bizTitle}-'

const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const BIZ_TYPE_OPTIONS: SelectOption[] = [
  { label: '产品申报', value: 'PRODUCT_DECLARE' },
  { label: '产品发行', value: 'PRODUCT_ISSUE' },
  { label: '产品变更', value: 'PRODUCT_CHANGE' },
]

const BACK_STRATEGY_OPTIONS: SelectOption[] = [
  { label: '退回上一节点', value: 'PREV_NODE' },
  { label: '退回指定节点', value: 'SPECIFIED_NODE' },
  { label: '终止流程', value: 'TERMINATE' },
]

/** 首节点没有上一节点，退回上一节点与退回指定节点均无目标可退，只剩终止流程 */
const FIRST_NODE_BACK_STRATEGY_OPTIONS: SelectOption[] = BACK_STRATEGY_OPTIONS.filter(
  (option) => option.value === 'TERMINATE',
)

const TIMEOUT_STRATEGY_OPTIONS: SelectOption[] = [
  { label: '提醒', value: 'REMIND' },
  { label: '上升上级', value: 'ESCALATE' },
  { label: '退回提交人', value: 'BACK_SUBMITTER' },
  { label: '终止流程', value: 'TERMINATE' },
]

const OPINION_REQUIRED_OPTIONS: SelectOption[] = [
  { label: '必填', value: 1 },
  { label: '选填', value: 0 },
]

/** 固定三节点：名称与顺序锁定，仅允许删除，自定义节点只能追加在其后（R-014） */
const FIXED_NODES = [
  { nodeCode: 'INIT_APPROVE_1', nodeName: '初审' },
  { nodeCode: 'INIT_APPROVE_2', nodeName: '复审' },
  { nodeCode: 'INIT_FINAL', nodeName: '终审' },
]

/** 节点编排草稿 */
interface NodeDraft {
  nodeCode: string
  nodeName: string
  fixed: boolean
  approver: UserCascadeValue
  delegate: UserCascadeValue
  backStrategy: string
  backTargetNodeCode: string | null
  opinionRequired: number
  timeoutStrategy: string
}

function emptyCascade(): UserCascadeValue {
  return { orgId: null, deptId: null, positionId: null, userId: null }
}

function optionLabel(options: SelectOption[], value: SelectValue | null | undefined): string {
  if (value === null || value === undefined) return '—'
  return options.find((option) => option.value === value)?.label ?? String(value)
}

/* ==================== 模板列表 ==================== */
const query = reactive({
  flowName: '',
  bizType: null as SelectValue | null,
  status: null as SelectValue | null,
})

const loading = ref(false)
const rows = ref<FlowVO[]>([])

const orgOptions = ref<SelectOption[]>([])
const allUsers = ref<OrgOptionVO[]>([])

const ccOptions = computed<SelectOption[]>(() =>
  allUsers.value.map((user) => ({ label: user.path || user.name, value: user.id })),
)

const userPathMap = computed(() => {
  const map = new Map<string, string>()
  allUsers.value.forEach((user) => map.set(user.id, user.name))
  return map
})

async function ensureOptions() {
  if (orgOptions.value.length === 0) {
    try {
      const orgs = await orgOptionApi.orgs()
      orgOptions.value = orgs.map((org) => ({ label: org.name, value: org.id }))
    } catch {
      // 选项接口不可用时由请求层提示，不影响模板列表浏览
    }
  }
  if (allUsers.value.length === 0) {
    try {
      allUsers.value = await orgOptionApi.users()
    } catch {
      // 同上
    }
  }
}

async function load() {
  loading.value = true
  try {
    rows.value = await approvalFlowApi.list({
      flowName: query.flowName || undefined,
      bizType: query.bizType === null ? undefined : String(query.bizType),
      status: query.status === null ? undefined : String(query.status),
      moduleCode: MODULE_CODE,
    })
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  load()
}

function handleReset() {
  query.flowName = ''
  query.bizType = null
  query.status = null
  load()
}

/** 抄送人 ID 清单为逗号分隔字符串，按字符串透传不做数值转换 */
function parseIds(text: string | null): string[] {
  if (!text) return []
  return text
    .split(',')
    .map((item) => item.trim())
    .filter((item) => item.length > 0)
}

function ccText(row: FlowVO): string {
  const ids = parseIds(row.ccUserIds)
  if (ids.length === 0) return '—'
  return ids.map((id) => userPathMap.value.get(id) ?? id).join('、')
}

/* ==================== 新增 / 修改 / 详情 ==================== */
type DialogMode = 'create' | 'edit' | 'detail'

const formVisible = ref(false)
const dialogMode = ref<DialogMode>('create')
const editingFlowId = ref<string | null>(null)
const editingRemark = ref('')
const formLoading = ref(false)
const formSubmitting = ref(false)

const form = reactive({
  flowName: '',
  bizType: null as SelectValue | null,
  titleSuffix: '',
  flowDesc: '',
  ccUserIds: [] as SelectValue[],
})

const nodeDraft = ref<NodeDraft[]>([])

const readonly = computed(() => dialogMode.value === 'detail')

/** 自定义节点仅可在终审之后追加，终审被删除后禁止新增 */
const canAddCustom = computed(() => nodeDraft.value.some((node) => node.nodeCode === 'INIT_FINAL'))

const dialogTitle = computed(() => {
  if (dialogMode.value === 'create') return '新增审批流模板'
  return dialogMode.value === 'edit' ? '修改审批流模板' : '审批流模板详情'
})

function createFixedNode(def: { nodeCode: string; nodeName: string }, index: number): NodeDraft {
  return {
    nodeCode: def.nodeCode,
    nodeName: def.nodeName,
    fixed: true,
    approver: emptyCascade(),
    delegate: emptyCascade(),
    backStrategy: index === 0 ? 'TERMINATE' : 'PREV_NODE',
    backTargetNodeCode: null,
    opinionRequired: 1,
    timeoutStrategy: 'REMIND',
  }
}

function resetForm() {
  form.flowName = ''
  form.bizType = null
  form.titleSuffix = ''
  form.flowDesc = ''
  form.ccUserIds = []
  editingRemark.value = ''
  nodeDraft.value = FIXED_NODES.map(createFixedNode)
}

async function openCreate() {
  dialogMode.value = 'create'
  editingFlowId.value = null
  resetForm()
  formVisible.value = true
  await ensureOptions()
}

async function openDetail(row: FlowVO, mode: 'edit' | 'detail') {
  dialogMode.value = mode
  editingFlowId.value = row.id
  resetForm()
  formVisible.value = true
  formLoading.value = true
  try {
    await ensureOptions()
    const detail = await approvalFlowApi.detail(row.id, MODULE_CODE)
    form.flowName = detail.flowName
    form.bizType = detail.bizType
    form.titleSuffix = detail.titleSuffix ?? ''
    form.flowDesc = detail.flowDesc ?? ''
    form.ccUserIds = parseIds(detail.ccUserIds)
    editingRemark.value = detail.remark ?? ''
    nodeDraft.value = detail.nodes.map((node, index) => ({
      nodeCode: node.nodeCode,
      nodeName: node.nodeName,
      fixed: FIXED_NODES.some((item) => item.nodeCode === node.nodeCode),
      approver: {
        orgId: node.orgId,
        deptId: node.deptId,
        positionId: node.positionId,
        userId: node.approverId,
      },
      delegate: {
        orgId: node.delegateOrgId ?? node.orgId,
        deptId: node.delegateDeptId ?? node.deptId,
        positionId: node.delegatePositionId ?? node.positionId,
        userId: node.delegateUserId,
      },
      backStrategy: node.backStrategy ?? (index === 0 ? 'TERMINATE' : 'PREV_NODE'),
      backTargetNodeCode: node.backTargetNodeCode ?? null,
      opinionRequired: node.opinionRequired ?? 0,
      timeoutStrategy: node.timeoutStrategy === 'REMIND_BACK' ? 'REMIND' : node.timeoutStrategy ?? 'REMIND',
    }))
  } finally {
    formLoading.value = false
  }
}

/** 按节点位置给出合法退回策略：其它节点可退回上一节点/指定节点，首节点只剩终止流程 */
function backStrategyOptions(index: number): SelectOption[] {
  return index === 0 ? FIRST_NODE_BACK_STRATEGY_OPTIONS : BACK_STRATEGY_OPTIONS
}

function backTargetOptions(index: number): SelectOption[] {
  return nodeDraft.value.slice(0, index).map((node) => ({ label: node.nodeName, value: node.nodeCode }))
}

function delegateError(node: NodeDraft): string {
  const approverId = node.approver.userId
  const delegateId = node.delegate.userId
  if (approverId !== null && delegateId !== null && approverId === delegateId) {
    return '⚠ 代理人不能与审批人相同'
  }
  return ''
}

function removeNode(index: number) {
  if (nodeDraft.value.length <= 1) {
    message.warning('审批流至少保留一个节点')
    return
  }
  const removed = nodeDraft.value[index]
  if (removed.nodeCode === 'INIT_FINAL' && nodeDraft.value.some((node) => !node.fixed)) {
    message.warning('存在自定义节点时不可删除终审节点')
    return
  }
  nodeDraft.value.splice(index, 1)
  nodeDraft.value.forEach((node) => {
    if (node.backTargetNodeCode === removed.nodeCode) {
      node.backTargetNodeCode = null
    }
  })
  // 删除后新首节点没有上一节点，退回策略回落到唯一合法值
  const firstNode = nodeDraft.value[0]
  if (firstNode.backStrategy !== 'TERMINATE') {
    firstNode.backStrategy = 'TERMINATE'
    firstNode.backTargetNodeCode = null
  }
}

/* ==================== 自定义节点 ==================== */
const customVisible = ref(false)
const customName = ref('')
let customSeed = 0

function openCustomNode() {
  customName.value = ''
  customVisible.value = true
}

function confirmCustomNode() {
  const name = customName.value.trim()
  if (!name) {
    message.error('请输入自定义节点名称')
    return
  }
  if (nodeDraft.value.some((node) => node.nodeName === name)) {
    message.error('节点名称已存在')
    return
  }
  customSeed += 1
  nodeDraft.value.push({
    nodeCode: `CUSTOM_${Date.now()}_${customSeed}`,
    nodeName: name,
    fixed: false,
    approver: emptyCascade(),
    delegate: emptyCascade(),
    backStrategy: 'PREV_NODE',
    backTargetNodeCode: null,
    opinionRequired: 1,
    timeoutStrategy: 'REMIND',
  })
  customVisible.value = false
}

/* ==================== 保存校验 ==================== */
const validationVisible = ref(false)
const validationMessage = ref('')

function validateNodes(): string | null {
  const nodes = nodeDraft.value
  for (let index = 0; index < nodes.length; index++) {
    const node = nodes[index]
    const label = `节点「${node.nodeName}」`
    if (node.approver.userId === null) {
      return `${label}请选择审批人`
    }
    if (node.delegate.userId === null) {
      return `${label}请选择代理人`
    }
    if (node.approver.userId === node.delegate.userId) {
      return `${label}代理人不能与审批人相同`
    }
    if (index === 0) {
      if (node.backStrategy !== 'TERMINATE') {
        return `${label}是首节点，没有上一节点，退回策略只能为终止流程`
      }
      continue
    }
    if (node.backStrategy === 'SPECIFIED_NODE') {
      if (!node.backTargetNodeCode) {
        return `${label}请选择退回目标节点`
      }
      if (!backTargetOptions(index).some((option) => option.value === node.backTargetNodeCode)) {
        return `${label}退回目标节点只能是其之前的节点`
      }
    }
  }
  return null
}

function toNodePayload(node: NodeDraft) {
  return {
    nodeCode: node.nodeCode,
    nodeName: node.nodeName,
    resolverType: 'SPECIFIED',
    orgId: node.approver.orgId,
    deptId: node.approver.deptId,
    positionId: node.approver.positionId,
    approverId: node.approver.userId,
    delegateUserId: node.delegate.userId,
    delegateOrgId: node.delegate.orgId,
    delegateDeptId: node.delegate.deptId,
    delegatePositionId: node.delegate.positionId,
    backTargetNodeCode: node.backStrategy === 'SPECIFIED_NODE' ? node.backTargetNodeCode : null,
    backStrategy: node.backStrategy,
    opinionRequired: node.opinionRequired,
    timeoutStrategy: node.timeoutStrategy,
  }
}

async function handleSave() {
  if (!form.flowName.trim()) {
    message.error('请输入审批流名称')
    return
  }
  if (form.bizType === null) {
    message.error('请选择业务类型')
    return
  }
  const nodeError = validateNodes()
  if (nodeError) {
    validationMessage.value = nodeError
    validationVisible.value = true
    return
  }

  const payload = {
    moduleCode: MODULE_CODE,
    flowName: form.flowName.trim(),
    bizType: String(form.bizType),
    titleSuffix: form.titleSuffix || undefined,
    flowDesc: form.flowDesc || undefined,
    ccUserIds: form.ccUserIds.length > 0 ? form.ccUserIds.map((id) => String(id)).join(',') : undefined,
    remark: editingRemark.value || undefined,
  }

  formSubmitting.value = true
  try {
    let flowId = editingFlowId.value
    if (flowId === null) {
      flowId = await approvalFlowApi.add(payload)
      editingFlowId.value = flowId
    } else {
      await approvalFlowApi.update(flowId, payload)
    }
    await approvalFlowApi.saveNodes(flowId, nodeDraft.value.map(toNodePayload), MODULE_CODE)
    // 保存即启用：模板默认状态为启用
    await approvalFlowApi.enable(flowId, MODULE_CODE)
    message.success('审批流模板已保存并启用')
    formVisible.value = false
    await load()
  } finally {
    formSubmitting.value = false
  }
}

/* ==================== 启停 / 复制 / 删除 ==================== */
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

function toggleStatus(row: FlowVO) {
  const enable = row.status !== 'ENABLED'
  askConfirm(
    enable ? '启用模板' : '停用模板',
    enable
      ? `确认启用「${row.flowName}」？同模块同业务类型仅允许一条启用中的模板。`
      : `确认停用「${row.flowName}」？停用后新的业务提交将不再匹配该模板。`,
    !enable,
    async () => {
      if (enable) {
        await approvalFlowApi.enable(row.id, MODULE_CODE)
      } else {
        await approvalFlowApi.disable(row.id, MODULE_CODE)
      }
      message.success(enable ? '模板已启用' : '模板已停用')
      await load()
    },
  )
}

function handleCopy(row: FlowVO) {
  askConfirm('复制模板', `确认复制「${row.flowName}」？副本以停用状态生成，可独立调整节点。`, false, async () => {
    await approvalFlowApi.copy(row.id, MODULE_CODE)
    message.success('模板已复制')
    await load()
  })
}

function handleRemove(row: FlowVO) {
  askConfirm('删除模板', `确认删除「${row.flowName}」？删除后节点配置一并清除，且不可恢复。`, true, async () => {
    await approvalFlowApi.remove(row.id, MODULE_CODE)
    message.success('模板已删除')
    await load()
  })
}

onMounted(() => {
  load()
  ensureOptions()
})
</script>

<template>
  <StandardListPage
    title="审批流模板配置"
    :total="rows.length"
    :loading="loading"
    :show-pagination="false"
    @search="handleSearch"
    @reset="handleReset"
  >
    <template #query>
      <label class="yd-field">
        <span class="yd-field__label">审批流名称</span>
        <input v-model="query.flowName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">业务类型</span>
        <YdSelect v-model="query.bizType" :options="BIZ_TYPE_OPTIONS" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdAddButton
        v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_ADD'"
        text="新增审批流模板"
        @click="openCreate"
      />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>审批流编号</th>
            <th>审批流名称</th>
            <th>业务类型</th>
            <th>标题后缀</th>
            <th>抄送人</th>
            <th>状态</th>
            <th>版本</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.flowCode }}</td>
            <td>{{ row.flowName }}</td>
            <td>{{ optionLabel(BIZ_TYPE_OPTIONS, row.bizType) }}</td>
            <td>{{ row.titleSuffix ?? '—' }}</td>
            <td>{{ ccText(row) }}</td>
            <td>
              <YdTag
                :text="row.status === 'ENABLED' ? '启用' : '停用'"
                :type="row.status === 'ENABLED' ? 'success' : 'default'"
              />
            </td>
            <td>V{{ row.version }}</td>
            <td class="yd-list-page__row-actions">
              <YdIconButton
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_QUERY'"
                icon="view"
                text="查看详情"
                @click="openDetail(row, 'detail')"
              />
              <YdIconButton
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_UPDATE'"
                icon="edit"
                text="修改流程"
                @click="openDetail(row, 'edit')"
              />
              <YdIconButton
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_STATUS'"
                icon="toggle"
                :text="row.status === 'ENABLED' ? '停用流程' : '启用流程'"
                @click="toggleStatus(row)"
              />
              <YdIconButton
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_COPY'"
                icon="copy"
                text="复制流程"
                @click="handleCopy(row)"
              />
              <YdIconButton
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_DELETE'"
                icon="delete"
                type="danger"
                text="删除流程"
                :disabled="row.status === 'ENABLED'"
                @click="handleRemove(row)"
              />
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="8" class="yd-list-page__empty-cell">暂无审批流模板</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog v-model:visible="formVisible" :title="dialogTitle" :width="1080">
    <div v-if="formLoading" class="yd-approval-flow__hint">加载中…</div>
    <div v-else class="yd-approval-flow__form">
      <section class="yd-card yd-approval-flow__block">
        <h4 class="yd-approval-flow__block-title">基本信息</h4>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">审批流名称<span class="yd-field__required">*</span></span>
            <input v-model="form.flowName" class="yd-control" placeholder="请输入名称" :disabled="readonly" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">所属模块</span>
            <span class="yd-control yd-control--readonly">{{ MODULE_LABEL }}</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">业务类型<span class="yd-field__required">*</span></span>
            <YdSelect
              v-model="form.bizType"
              :options="BIZ_TYPE_OPTIONS"
              placeholder="请选择业务类型"
              :disabled="readonly"
            />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">抄送人</span>
            <YdMultiSelect
              v-model="form.ccUserIds"
              :options="ccOptions"
              placeholder="可选，支持多选"
              :disabled="readonly"
            />
          </label>
          <label class="yd-field yd-form-grid__wide">
            <span class="yd-field__label">标题模板</span>
            <span class="yd-title-template">
              <code class="yd-title-template__prefix">{{ TITLE_PREFIX }}</code>
              <input
                v-model="form.titleSuffix"
                class="yd-control"
                placeholder="自定义标题后缀"
                :disabled="readonly"
              />
            </span>
          </label>
          <label class="yd-field yd-form-grid__wide">
            <span class="yd-field__label">流程说明</span>
            <YdTextarea
              v-model="form.flowDesc"
              :rows="2"
              :maxlength="500"
              placeholder="流程说明"
              :disabled="readonly"
            />
          </label>
        </div>
      </section>

      <section class="yd-approval-flow__block">
        <h4 class="yd-approval-flow__block-title">流程节点</h4>
        <p class="yd-approval-flow__note">
          固定三节点「初审 → 复审 → 终审」名称与顺序锁定不可修改，可删除，至少保留一个节点；自定义节点仅可追加在终审之后。
        </p>

        <div class="yd-node-list">
          <article v-for="(node, index) in nodeDraft" :key="node.nodeCode" class="yd-card yd-node-card">
            <header class="yd-node-card__header">
              <span class="yd-node-card__index">{{ index + 1 }}</span>
              <span class="yd-node-card__name">{{ node.nodeName }}</span>
              <YdTag v-if="node.fixed" text="固定节点" type="info" size="small" />
              <YdTag v-else text="自定义节点" type="warning" size="small" />
              <YdIconButton
                v-if="!readonly"
                class="yd-node-card__remove"
                icon="delete"
                type="danger"
                text="删除节点"
                :disabled="nodeDraft.length <= 1"
                @click="removeNode(index)"
              />
            </header>

            <div class="yd-node-card__section">
              <span class="yd-node-card__label">审批人<span class="yd-field__required">*</span></span>
              <UserCascadeSelect
                v-model="node.approver"
                :org-options="orgOptions"
                :disabled="readonly"
              />
            </div>

            <div class="yd-node-card__section">
              <span class="yd-node-card__label">代理人<span class="yd-field__required">*</span></span>
              <UserCascadeSelect
                v-model="node.delegate"
                :org-options="orgOptions"
                :exclude-user-id="node.approver.userId"
                :disabled="readonly"
              />
              <p v-if="delegateError(node)" class="yd-node-card__error">{{ delegateError(node) }}</p>
            </div>

            <div class="yd-node-card__ops">
              <label class="yd-field">
                <span class="yd-field__label">退回策略</span>
                <YdSelect
                  v-model="node.backStrategy"
                  :options="backStrategyOptions(index)"
                  :disabled="readonly"
                />
              </label>
              <label v-if="index > 0 && node.backStrategy === 'SPECIFIED_NODE'" class="yd-field">
                <span class="yd-field__label">退回目标节点</span>
                <YdSelect
                  v-model="node.backTargetNodeCode"
                  :options="backTargetOptions(index)"
                  placeholder="请选择目标节点"
                  :disabled="readonly"
                />
              </label>
              <div class="yd-field">
                <span class="yd-field__label">审批意见属性</span>
                <YdRadioGroup
                  v-model="node.opinionRequired"
                  :options="OPINION_REQUIRED_OPTIONS"
                  :disabled="readonly"
                />
              </div>
              <label class="yd-field">
                <span class="yd-field__label">超时策略</span>
                <YdSelect v-model="node.timeoutStrategy" :options="TIMEOUT_STRATEGY_OPTIONS" :disabled="readonly" />
              </label>
            </div>
            <p v-if="index === 0" class="yd-node-card__tip">
              首节点没有上一节点，「退回上一节点」「退回指定节点」不成立，退回策略只能为终止流程。
            </p>
          </article>
        </div>

        <div v-if="!readonly" class="yd-node-list__footer">
          <button
            type="button"
            class="yd-btn yd-btn--dashed"
            :disabled="!canAddCustom"
            @click="openCustomNode"
          >
            ＋ 终审后新增自定义节点
          </button>
          <span v-if="!canAddCustom" class="yd-node-list__tip">终审节点已删除，无法新增自定义节点</span>
        </div>
      </section>
    </div>

    <template #footer>
      <template v-if="readonly">
        <button type="button" class="yd-btn" @click="formVisible = false">关闭</button>
      </template>
      <template v-else>
        <button type="button" class="yd-btn" :disabled="formSubmitting" @click="formVisible = false">
          取消
        </button>
        <button
          type="button"
          class="yd-btn yd-btn--primary"
          :disabled="formSubmitting"
          @click="handleSave"
        >
          {{ formSubmitting ? '保存中…' : '保存' }}
        </button>
      </template>
    </template>
  </YdDialog>

  <YdDialog v-model:visible="customVisible" title="新增自定义节点" :width="420">
    <label class="yd-field">
      <span class="yd-field__label">节点名称<span class="yd-field__required">*</span></span>
      <input v-model="customName" class="yd-control" placeholder="请输入节点名称" />
    </label>
    <template #footer>
      <button type="button" class="yd-btn" @click="customVisible = false">取消</button>
      <button type="button" class="yd-btn yd-btn--primary" @click="confirmCustomNode">确定</button>
    </template>
  </YdDialog>

  <YdDialog v-model:visible="validationVisible" title="无法保存" :width="420">
    <p class="yd-approval-flow__validation">{{ validationMessage }}</p>
    <template #footer>
      <button type="button" class="yd-btn yd-btn--primary" @click="validationVisible = false">知道了</button>
    </template>
  </YdDialog>

  <YdConfirmDialog
    v-model:visible="confirmVisible"
    :title="confirmTitle"
    :content="confirmContent"
    :type="confirmDanger ? 'danger' : 'warning'"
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
.yd-approval-flow__hint {
  padding: 12px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-approval-flow__form {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.yd-approval-flow__block {
  padding: 14px 16px;
}

.yd-approval-flow__block-title {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 600;
}

.yd-approval-flow__note {
  margin-bottom: 10px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  line-height: 1.6;
}

.yd-approval-flow__validation {
  color: var(--yd-danger);
  font-size: 13px;
  line-height: 1.6;
}

.yd-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.yd-form-grid__wide {
  grid-column: 1 / -1;
}

.yd-control--readonly {
  display: inline-flex;
  align-items: center;
  min-height: 32px;
  padding: 0 10px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-subtle);
  color: var(--yd-text-secondary);
}

.yd-title-template {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 8px;
  align-items: center;
}

.yd-title-template__prefix {
  padding: 4px 8px;
  border-radius: var(--yd-radius);
  background: var(--yd-primary-ring);
  color: var(--yd-primary);
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.yd-node-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-node-card {
  padding: 12px 14px;
}

.yd-node-card__header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.yd-node-card__index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: var(--yd-primary);
  color: var(--yd-text-inverse);
  font-size: 11px;
}

.yd-node-card__name {
  font-size: 13px;
  font-weight: 600;
}

.yd-node-card__remove {
  margin-left: auto;
}

.yd-node-card__section {
  margin-bottom: 10px;
}

.yd-node-card__label {
  display: block;
  margin-bottom: 6px;
  color: var(--yd-text-secondary);
  font-size: 12px;
}

.yd-node-card__error {
  margin-top: 6px;
  color: var(--yd-danger);
  font-size: 12px;
}

.yd-node-card__tip {
  margin-top: 8px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  line-height: 1.6;
}

.yd-node-card__ops {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px 14px;
  padding-top: 10px;
  border-top: 1px dashed var(--yd-border-light);
}

.yd-node-list__footer {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 12px;
}

.yd-node-list__tip {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-btn--dashed {
  border-style: dashed;
}

.yd-btn--danger {
  color: var(--yd-danger);
}
</style>
