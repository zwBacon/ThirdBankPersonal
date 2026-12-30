<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { approvalFlowApi, type FlowDetailVO, type FlowVO, type NodeVO } from '@/common/api/approval'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdAddButton,
  YdConfirmDialog,
  YdDialog,
  YdNumberInput,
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
 * 固定三节点（初审 → 复审 → 终审）名称与顺序由后端维护，页面只允许调整审批人解析方式与节点策略。
 */
const MODULE_CODE = 'PRODUCT'

const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const BIZ_TYPE_OPTIONS: SelectOption[] = [
  { label: '产品申报', value: 'PRODUCT_DECLARE' },
  { label: '产品发行', value: 'PRODUCT_ISSUE' },
  { label: '产品变更', value: 'PRODUCT_CHANGE' },
]

const RESOLVER_TYPE_OPTIONS: SelectOption[] = [
  { label: '按岗位解析', value: 'POSITION' },
  { label: '指定人', value: 'SPECIFIED' },
]

const BACK_STRATEGY_OPTIONS: SelectOption[] = [
  { label: '退回上一节点', value: 'PREV_NODE' },
  { label: '退回指定节点', value: 'SPECIFIED_NODE' },
  { label: '终止流程', value: 'TERMINATE' },
]

const TIMEOUT_STRATEGY_OPTIONS: SelectOption[] = [
  { label: '提醒', value: 'REMIND' },
  { label: '提醒（默认）', value: 'REMIND_BACK' },
  { label: '上升上级', value: 'ESCALATE' },
  { label: '退回提交人', value: 'BACK_SUBMITTER' },
  { label: '终止流程', value: 'TERMINATE' },
]

const OPINION_REQUIRED_OPTIONS: SelectOption[] = [
  { label: '必填', value: 1 },
  { label: '非必填', value: 0 },
]

function optionLabel(options: SelectOption[], value: SelectValue | null | undefined): string {
  if (value === null || value === undefined) return '—'
  return options.find((option) => option.value === value)?.label ?? String(value)
}

/** 新增 / 修改模板请求（FlowAddDTO / FlowUpdateDTO） */
interface FlowPayload {
  flowName: string
  bizType: string
  titleSuffix?: string
  flowDesc?: string
  ccUserIds?: string
  remark?: string
}

/** 节点编排请求（NodeDTO） */
interface NodePayload {
  nodeCode: string
  nodeName: string
  resolverType: string
  orgId: number | null
  deptId: number | null
  positionId: number | null
  approverId: number | null
  delegateUserId: number | null
  backStrategy: string | null
  opinionRequired: number | null
  timeoutStrategy: string | null
  timeoutWorkdays: number | null
  remark: string | null
}

/** 节点编排草稿：下拉绑定统一用 SelectValue，提交时显式 String()/Number() 转换 */
interface NodeDraft {
  nodeCode: string
  nodeName: string
  nodeSeq: number
  resolverType: SelectValue | null
  orgId: number | null
  deptId: number | null
  positionId: number | null
  approverId: number | null
  delegateUserId: number | null
  backStrategy: SelectValue | null
  timeoutStrategy: SelectValue | null
  opinionRequired: SelectValue | null
  timeoutWorkdays: number | null
  remark: string | null
}

/** 模板写操作统一走平台审批能力接口（前缀 /config/platform/approval） */
const flowWriteApi = {
  add: (payload: FlowPayload) => approvalFlowApi.add(payload),
  update: (flowId: number, payload: FlowPayload) => approvalFlowApi.update(flowId, payload),
  saveNodes: (flowId: number, nodes: NodePayload[]) => approvalFlowApi.saveNodes(flowId, nodes),
}

/* ==================== 模板列表 ==================== */
const query = reactive({
  flowName: '',
  bizType: null as SelectValue | null,
  status: null as SelectValue | null,
})

const loading = ref(false)
const rows = ref<FlowVO[]>([])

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

/* ==================== 新增 / 修改 ==================== */
const formVisible = ref(false)
const editingFlowId = ref<number | null>(null)
const formSubmitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const form = reactive({
  flowName: '',
  bizType: null as SelectValue | null,
  titleSuffix: '',
  flowDesc: '',
  ccUserIds: '',
  remark: '',
})

const formGroups = [{ key: 'base', title: '模板基础信息' }]

const formRules: FormRules = {
  flowName: [{ required: true, message: '请输入审批流名称' }],
  bizType: [{ required: true, message: '请选择业务类型' }],
}

function openCreate() {
  editingFlowId.value = null
  form.flowName = ''
  form.bizType = null
  form.titleSuffix = ''
  form.flowDesc = ''
  form.ccUserIds = ''
  form.remark = ''
  formVisible.value = true
}

function openEdit(row: FlowVO) {
  editingFlowId.value = row.id
  form.flowName = row.flowName
  form.bizType = row.bizType
  form.titleSuffix = row.titleSuffix ?? ''
  form.flowDesc = row.flowDesc ?? ''
  form.ccUserIds = row.ccUserIds ?? ''
  form.remark = row.remark ?? ''
  formVisible.value = true
}

async function handleFormSubmit() {
  const result = formRef.value?.validate({ flowName: form.flowName, bizType: form.bizType })
  if (!result?.valid || form.bizType === null) return

  const payload: FlowPayload = {
    flowName: form.flowName,
    bizType: String(form.bizType),
    titleSuffix: form.titleSuffix || undefined,
    flowDesc: form.flowDesc || undefined,
    ccUserIds: form.ccUserIds || undefined,
    remark: form.remark || undefined,
  }

  formSubmitting.value = true
  try {
    if (editingFlowId.value === null) {
      await flowWriteApi.add(payload)
      message.success('审批流模板新增成功，固定三节点由后端自动创建')
    } else {
      await flowWriteApi.update(editingFlowId.value, payload)
      message.success('审批流模板修改成功')
    }
    formVisible.value = false
    await load()
  } finally {
    formSubmitting.value = false
  }
}

/* ==================== 详情与节点 ==================== */
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<FlowDetailVO | null>(null)
const nodeEditing = ref(false)
const savingNodes = ref(false)
const nodeDraft = ref<NodeDraft[]>([])

function toNodeDraft(node: NodeVO): NodeDraft {
  return {
    nodeCode: node.nodeCode,
    nodeName: node.nodeName,
    nodeSeq: node.nodeSeq,
    resolverType: node.resolverType,
    orgId: node.orgId,
    deptId: node.deptId,
    positionId: node.positionId,
    approverId: node.approverId,
    delegateUserId: node.delegateUserId,
    backStrategy: node.backStrategy,
    timeoutStrategy: node.timeoutStrategy,
    opinionRequired: node.opinionRequired,
    timeoutWorkdays: node.timeoutWorkdays,
    remark: node.remark,
  }
}

function toNodePayload(node: NodeDraft): NodePayload {
  return {
    nodeCode: node.nodeCode,
    nodeName: node.nodeName,
    resolverType: String(node.resolverType),
    orgId: node.orgId,
    deptId: node.deptId,
    positionId: node.positionId,
    approverId: node.approverId,
    delegateUserId: node.delegateUserId,
    backStrategy: node.backStrategy === null ? null : String(node.backStrategy),
    opinionRequired: node.opinionRequired === null ? null : Number(node.opinionRequired),
    timeoutStrategy: node.timeoutStrategy === null ? null : String(node.timeoutStrategy),
    timeoutWorkdays: node.timeoutWorkdays,
    remark: node.remark,
  }
}

async function reloadDetail(flowId: number) {
  const data = await approvalFlowApi.detail(flowId)
  detail.value = data
  nodeDraft.value = data.nodes.map(toNodeDraft)
}

async function openDetail(row: FlowVO) {
  detail.value = null
  nodeDraft.value = []
  nodeEditing.value = false
  detailVisible.value = true
  detailLoading.value = true
  try {
    await reloadDetail(row.id)
  } finally {
    detailLoading.value = false
  }
}

function handleCancelNodes() {
  nodeEditing.value = false
  nodeDraft.value = (detail.value?.nodes ?? []).map(toNodeDraft)
}

async function handleSaveNodes() {
  if (!detail.value) return
  savingNodes.value = true
  try {
    await flowWriteApi.saveNodes(detail.value.id, nodeDraft.value.map(toNodePayload))
    message.success('节点配置已保存')
    nodeEditing.value = false
    await reloadDetail(detail.value.id)
  } finally {
    savingNodes.value = false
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
        await approvalFlowApi.enable(row.id)
      } else {
        await approvalFlowApi.disable(row.id)
      }
      message.success(enable ? '模板已启用' : '模板已停用')
      await load()
    },
  )
}

function handleCopy(row: FlowVO) {
  askConfirm('复制模板', `确认复制「${row.flowName}」？副本以停用状态生成，可独立调整节点。`, false, async () => {
    await approvalFlowApi.copy(row.id)
    message.success('模板已复制')
    await load()
  })
}

function handleRemove(row: FlowVO) {
  askConfirm('删除模板', `确认删除「${row.flowName}」？删除后节点配置一并清除，且不可恢复。`, true, async () => {
    await approvalFlowApi.remove(row.id)
    message.success('模板已删除')
    await load()
  })
}

onMounted(load)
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
            <th>备注</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.flowCode }}</td>
            <td>{{ row.flowName }}</td>
            <td>{{ optionLabel(BIZ_TYPE_OPTIONS, row.bizType) }}</td>
            <td>{{ row.titleSuffix ?? '—' }}</td>
            <td>{{ row.ccUserIds ?? '—' }}</td>
            <td>
              <YdTag
                :text="row.status === 'ENABLED' ? '启用' : '停用'"
                :type="row.status === 'ENABLED' ? 'success' : 'default'"
              />
            </td>
            <td>V{{ row.version }}</td>
            <td>{{ row.remark ?? '—' }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_QUERY'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openDetail(row)"
              >
                详情
              </button>
              <button
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openEdit(row)"
              >
                修改
              </button>
              <button
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_STATUS'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="toggleStatus(row)"
              >
                {{ row.status === 'ENABLED' ? '停用' : '启用' }}
              </button>
              <button
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_COPY'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="handleCopy(row)"
              >
                复制
              </button>
              <button
                v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_DELETE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                :disabled="row.status === 'ENABLED'"
                @click="handleRemove(row)"
              >
                删除
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="9" class="yd-list-page__empty-cell">暂无审批流模板</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog
    v-model:visible="formVisible"
    :title="editingFlowId === null ? '新增审批流模板' : '修改审批流模板'"
    :width="680"
    :show-footer="false"
  >
    <StandardFormPage
      ref="formRef"
      :groups="formGroups"
      :rules="formRules"
      :submitting="formSubmitting"
      :show-draft="false"
      :show-cancel="true"
      submit-text="保存"
      @submit="handleFormSubmit"
      @cancel="formVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">审批流名称<span class="yd-field__required">*</span></span>
            <input v-model="form.flowName" class="yd-control" placeholder="请输入名称" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">业务类型<span class="yd-field__required">*</span></span>
            <YdSelect v-model="form.bizType" :options="BIZ_TYPE_OPTIONS" placeholder="请选择业务类型" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">标题后缀</span>
            <input v-model="form.titleSuffix" class="yd-control" placeholder="审批标题自定义后缀" />
            <span class="yd-field__desc">标题前缀由后端固定为「业务标题-」</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">抄送人</span>
            <input v-model="form.ccUserIds" class="yd-control" placeholder="多个 userId 用英文逗号分隔" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">流程说明</span>
            <YdTextarea v-model="form.flowDesc" :rows="2" :maxlength="500" placeholder="流程说明" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="form.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdDialog v-model:visible="detailVisible" title="审批流模板详情" :width="1180">
    <div v-if="detailLoading" class="yd-approval-flow__hint">加载中…</div>
    <div v-else-if="detail" class="yd-approval-flow__detail">
      <section class="yd-card yd-approval-flow__block">
        <h4 class="yd-approval-flow__block-title">模板基本信息</h4>
        <div class="yd-approval-flow__grid">
          <p><span>审批流编号</span>{{ detail.flowCode }}</p>
          <p><span>审批流名称</span>{{ detail.flowName }}</p>
          <p><span>业务类型</span>{{ optionLabel(BIZ_TYPE_OPTIONS, detail.bizType) }}</p>
          <p><span>状态</span>{{ detail.status === 'ENABLED' ? '启用' : '停用' }}</p>
          <p><span>标题模板</span>{{ detail.titlePrefix ?? '—' }}{{ detail.titleSuffix ?? '' }}</p>
          <p><span>抄送人</span>{{ detail.ccUserIds ?? '—' }}</p>
          <p><span>版本</span>V{{ detail.version }}</p>
          <p><span>备注</span>{{ detail.remark ?? '—' }}</p>
          <p class="yd-approval-flow__grid-wide"><span>流程说明</span>{{ detail.flowDesc ?? '—' }}</p>
        </div>
      </section>

      <section class="yd-card yd-approval-flow__block">
        <h4 class="yd-approval-flow__block-title">审批节点</h4>
        <p class="yd-approval-flow__note">
          固定三节点名称为「初审 → 复审 → 终审」，名称与顺序由后端维护、不可修改；仅可调整审批人解析方式、退回策略、超时策略与时限、意见是否必填。
        </p>
        <div class="yd-approval-flow__table-wrap">
          <table class="yd-table">
            <thead>
              <tr>
                <th>节点名称</th>
                <th>顺序</th>
                <th>审批人解析方式</th>
                <th>机构 ID</th>
                <th>部门 ID</th>
                <th>岗位 ID</th>
                <th>审批人 ID</th>
                <th>代理人 ID</th>
                <th>退回策略</th>
                <th>超时策略</th>
                <th>时限（工作日）</th>
                <th>意见必填</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="node in nodeDraft" :key="node.nodeCode">
                <td>{{ node.nodeName }}</td>
                <td>{{ node.nodeSeq }}</td>
                <td>
                  <YdSelect
                    v-if="nodeEditing"
                    v-model="node.resolverType"
                    :options="RESOLVER_TYPE_OPTIONS"
                  />
                  <span v-else>{{ optionLabel(RESOLVER_TYPE_OPTIONS, node.resolverType) }}</span>
                </td>
                <td>
                  <YdNumberInput v-if="nodeEditing" v-model="node.orgId" :min="1" placeholder="机构 ID" />
                  <span v-else>{{ node.orgId ?? '—' }}</span>
                </td>
                <td>
                  <YdNumberInput v-if="nodeEditing" v-model="node.deptId" :min="1" placeholder="部门 ID" />
                  <span v-else>{{ node.deptId ?? '—' }}</span>
                </td>
                <td>
                  <YdNumberInput v-if="nodeEditing" v-model="node.positionId" :min="1" placeholder="岗位 ID" />
                  <span v-else>{{ node.positionId ?? '—' }}</span>
                </td>
                <td>
                  <YdNumberInput v-if="nodeEditing" v-model="node.approverId" :min="1" placeholder="审批人 ID" />
                  <span v-else>{{ node.approverId ?? '—' }}</span>
                </td>
                <td>
                  <YdNumberInput
                    v-if="nodeEditing"
                    v-model="node.delegateUserId"
                    :min="1"
                    placeholder="代理人 ID"
                  />
                  <span v-else>{{ node.delegateUserId ?? '—' }}</span>
                </td>
                <td>
                  <YdSelect
                    v-if="nodeEditing"
                    v-model="node.backStrategy"
                    :options="BACK_STRATEGY_OPTIONS"
                  />
                  <span v-else>{{ optionLabel(BACK_STRATEGY_OPTIONS, node.backStrategy) }}</span>
                </td>
                <td>
                  <YdSelect
                    v-if="nodeEditing"
                    v-model="node.timeoutStrategy"
                    :options="TIMEOUT_STRATEGY_OPTIONS"
                  />
                  <span v-else>{{ optionLabel(TIMEOUT_STRATEGY_OPTIONS, node.timeoutStrategy) }}</span>
                </td>
                <td>
                  <YdNumberInput
                    v-if="nodeEditing"
                    v-model="node.timeoutWorkdays"
                    :min="1"
                    placeholder="空按紧急程度默认"
                  />
                  <span v-else>{{ node.timeoutWorkdays ?? '—' }}</span>
                </td>
                <td>
                  <YdSelect
                    v-if="nodeEditing"
                    v-model="node.opinionRequired"
                    :options="OPINION_REQUIRED_OPTIONS"
                  />
                  <span v-else>{{ optionLabel(OPINION_REQUIRED_OPTIONS, node.opinionRequired) }}</span>
                </td>
              </tr>
              <tr v-if="nodeDraft.length === 0">
                <td colspan="12" class="yd-list-page__empty-cell">暂无审批节点</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>

    <template #footer>
      <button
        v-if="!nodeEditing"
        v-permission="'CONFIG_PLATFORM_APPROVAL_FLOW_NODE'"
        type="button"
        class="yd-btn"
        :disabled="detailLoading || !detail"
        @click="nodeEditing = true"
      >
        节点编排
      </button>
      <template v-else>
        <button type="button" class="yd-btn" @click="handleCancelNodes">取消编排</button>
        <button
          type="button"
          class="yd-btn yd-btn--primary"
          :disabled="savingNodes"
          @click="handleSaveNodes"
        >
          {{ savingNodes ? '保存中…' : '保存节点' }}
        </button>
      </template>
      <button type="button" class="yd-btn" @click="detailVisible = false">关闭</button>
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

.yd-approval-flow__detail {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-approval-flow__block {
  padding: 14px 16px;
}

.yd-approval-flow__block-title {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 600;
}

.yd-approval-flow__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 8px 16px;
  font-size: 12px;
}

.yd-approval-flow__grid > p {
  display: flex;
  gap: 8px;
}

.yd-approval-flow__grid > p > span:first-child {
  min-width: 84px;
  color: var(--yd-text-tertiary);
}

.yd-approval-flow__grid-wide {
  grid-column: 1 / -1;
}

.yd-approval-flow__table-wrap {
  overflow-x: auto;
}

.yd-approval-flow__note {
  margin-bottom: 10px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  line-height: 1.6;
}

.yd-form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 14px;
}
</style>
