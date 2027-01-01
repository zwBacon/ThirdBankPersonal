<script setup lang="ts">
/**
 * 产品发行信息补充（《产品中心》11.5、R-025、R-026、R-027、R-028）。
 *
 * 页面结构：顶部只读展示申报阶段已锁定的产品基本信息；主体按产品类型字段定义驱动渲染发行分组子表单，
 * 支持分组分次保存与随时续写；右侧持续可见的完整性视图实时给出完成度与未完成/校验不通过项；
 * 发行信息完整并保存后，附件生成与上传自动开放（后端同样校验门禁），一键生成走异步批次并可查看进度与续生成；
 * 发行信息完整且必需附件齐备后方可提交发行审批。
 *
 * 字段归属阶段、必填标志与校验规则全部来自后端字段定义，页面不写死任何业务字段。
 */
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  issueApi,
  type IssueAttachmentVO,
  type IssueInfoVO,
} from '@/productservice/api/issue'
import { ledgerApi, type ProductFieldVO, type ProductVO } from '@/productservice/api/ledger'
import type { GenBatchVO } from '@/productservice/api/productfile'
import {
  GEN_BATCH_STATUS_LABELS,
  isBatchFinished,
  productStatusText,
  productStatusType,
} from '@/productservice/constant/product'
import { platformFileApi } from '@/common/api/file'
import { dictApi } from '@/configservice/api/dict'
import {
  YdAmountInput,
  YdDatePicker,
  YdDialog,
  YdNumberInput,
  YdProgress,
  YdSelect,
  YdTag,
  YdTooltip,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDateTime } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/** 附件直传业务类型：产品附件 */
const UPLOAD_BIZ_TYPE = 'PRODUCT_ATTACHMENT'

/** 未完成原因（与后端 IssueCompletenessEngine 一致） */
type IssueReason = 'REQUIRED' | 'INVALID' | 'RULE'

/** 前端即时校验结果：仅用于输入过程中的实时提示，权威判定仍以后端为准 */
interface LiveIssue {
  fieldCode: string
  fieldName: string
  groupName: string
  reason: IssueReason
  message: string
}

/** 分组视图 */
interface FieldGroupView {
  key: string
  title: string
  fields: ProductFieldVO[]
}

const route = useRoute()

const productId = ref<string | null>(route.query.productId ? String(route.query.productId) : null)
const info = ref<IssueInfoVO | null>(null)
const loading = ref(false)
const saving = ref(false)
const submitting = ref(false)
const products = ref<ProductVO[]>([])
const selectorValue = ref<SelectValue | null>(productId.value)

/** 字段编码 → 当前录入值（字符串承载，避免浮点参与金额利率运算） */
const fieldValues = reactive<Record<string, string>>({})
/** 字段编码 → 最近一次保存后的值，用于标记未保存修改 */
const savedValues = ref<Record<string, string>>({})

const productOptions = computed<SelectOption[]>(() =>
  products.value.map((item) => ({ label: `${item.prodName}（${item.prodCode}）`, value: item.id })),
)

/** 分组视图：后端已按字段排序号返回，此处仅按分组顺序归集 */
const groups = computed<FieldGroupView[]>(() =>
  (info.value?.groups ?? []).map((group, index) => ({
    key: `group-${index}`,
    title: group.groupName ?? '其他',
    fields: group.fields.slice().sort((left, right) => left.sortNo - right.sortNo),
  })),
)

const allFields = computed<ProductFieldVO[]>(() => groups.value.flatMap((group) => group.fields))

/* ==================== 字典下拉选项 ==================== */
const dictOptions = reactive<Record<string, SelectOption[]>>({})

/** 字典选项按字典类型加载，仅启用字典项可选（R-020 停用后不再出现在下拉中） */
async function loadDictOptions(fields: ProductFieldVO[]) {
  const codes = new Set(
    fields
      .filter((field) => field.dataType === 'DICT' && field.dictTypeCode)
      .map((field) => String(field.dictTypeCode)),
  )
  await Promise.all(
    Array.from(codes).map(async (code) => {
      if (dictOptions[code]) return
      const items = await dictApi.listItems(code)
      dictOptions[code] = items
        .filter((item) => item.enabledFlag === 1)
        .map((item) => ({ label: item.itemLabel, value: item.itemValue }))
    }),
  )
}

/* ==================== 实时完整性判定 ==================== */
/** 校验规则串解析：与后端 ValidateRuleParser 约定一致（分号分隔键值对，键小写） */
function parseRule(rule: string | null): Record<string, string> {
  const rules: Record<string, string> = {}
  if (!rule) return rules
  rule.split(';').forEach((segment) => {
    const index = segment.indexOf('=')
    if (index <= 0 || index === segment.length - 1) return
    const key = segment.slice(0, index).trim().toLowerCase()
    const value = segment.slice(index + 1).trim()
    if (key && value) rules[key] = value
  })
  return rules
}

function isNumericType(dataType: string): boolean {
  return dataType === 'NUMBER' || dataType === 'AMOUNT' || dataType === 'RATE'
}

/** 单字段即时校验：返回 null 表示满足字段定义的必填与校验规则 */
function evaluateField(field: ProductFieldVO, groupName: string): LiveIssue | null {
  const raw = fieldValues[field.fieldCode] ?? ''
  const value = raw.trim()
  const issue = (reason: IssueReason, text: string): LiveIssue => ({
    fieldCode: field.fieldCode,
    fieldName: field.fieldName,
    groupName,
    reason,
    message: text,
  })
  if (value === '') {
    return field.requiredFlag === 1 ? issue('REQUIRED', '必填字段未填写') : null
  }
  const numeric = isNumericType(field.dataType)
  if (numeric && Number.isNaN(Number(value))) {
    return issue('INVALID', '取值必须为数值')
  }
  if (field.dataType === 'DATE' && !/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    return issue('INVALID', '取值必须为 yyyy-MM-dd 日期')
  }
  const rules = parseRule(field.validateRule)
  if (numeric) {
    const number = Number(value)
    if (rules.min !== undefined && number < Number(rules.min)) {
      return issue('RULE', `取值不能小于 ${rules.min}`)
    }
    if (rules.max !== undefined && number > Number(rules.max)) {
      return issue('RULE', `取值不能大于 ${rules.max}`)
    }
  }
  if (rules.length !== undefined && value.length !== Number(rules.length)) {
    return issue('RULE', `长度必须为 ${rules.length}`)
  }
  if (rules.minlength !== undefined && value.length < Number(rules.minlength)) {
    return issue('RULE', `长度不能小于 ${rules.minlength}`)
  }
  if (rules.maxlength !== undefined && value.length > Number(rules.maxlength)) {
    return issue('RULE', `长度不能大于 ${rules.maxlength}`)
  }
  if (rules.regex !== undefined) {
    try {
      if (!new RegExp(rules.regex).test(value)) return issue('RULE', '取值不符合格式要求')
    } catch {
      // 规则配置非法时忽略该规则，不阻断填写
    }
  }
  if (rules.enum !== undefined) {
    const matched = rules.enum
      .split(',')
      .some((item) => item.trim().toLowerCase() === value.toLowerCase())
    if (!matched) return issue('RULE', `取值必须为 ${rules.enum}`)
  }
  return null
}

/** 全部字段的即时校验结果 */
const liveIssues = computed<LiveIssue[]>(() => {
  const items: LiveIssue[] = []
  groups.value.forEach((group) => {
    group.fields.forEach((field) => {
      const issue = evaluateField(field, group.title)
      if (issue) items.push(issue)
    })
  })
  return items
})

const liveIssueIndex = computed<Record<string, LiveIssue>>(() => {
  const index: Record<string, LiveIssue> = {}
  liveIssues.value.forEach((issue) => {
    index[issue.fieldCode] = issue
  })
  return index
})

const liveTotal = computed(() => allFields.value.length)
const liveCompleted = computed(() => liveTotal.value - liveIssues.value.length)
const livePercent = computed(() =>
  liveTotal.value === 0 ? 0 : Math.round((liveCompleted.value / liveTotal.value) * 100),
)
const liveComplete = computed(() => liveTotal.value > 0 && liveIssues.value.length === 0)

/** 未完成项按分组归集，供完整性视图分组展示 */
const issuesByGroup = computed(() =>
  groups.value
    .map((group) => ({
      title: group.title,
      items: group.fields
        .map((field) => liveIssueIndex.value[field.fieldCode])
        .filter((item): item is LiveIssue => item !== undefined),
    }))
    .filter((group) => group.items.length > 0),
)

function groupFilledCount(group: FieldGroupView): number {
  return group.fields.filter((field) => (fieldValues[field.fieldCode] ?? '').trim() !== '').length
}

/** 定位到指定字段：完整性视图点击未完成项时滚动并高亮 */
function scrollToField(fieldCode: string) {
  const element = document.querySelector(`[data-field-code="${fieldCode}"]`)
  if (element instanceof HTMLElement) {
    element.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

function groupRequiredCount(group: FieldGroupView): number {
  return group.fields.filter((field) => field.requiredFlag === 1).length
}

/** 分组是否存在未保存修改 */
function groupDirty(group: FieldGroupView): boolean {
  return group.fields.some((field) => (fieldValues[field.fieldCode] ?? '') !== (savedValues.value[field.fieldCode] ?? ''))
}

const dirtyGroupCount = computed(() => groups.value.filter((group) => groupDirty(group)).length)

/* ==================== 数据加载 ==================== */
function applyFieldValues() {
  const nextSaved: Record<string, string> = {}
  Object.keys(fieldValues).forEach((key) => delete fieldValues[key])
  groups.value.forEach((group) => {
    group.fields.forEach((field) => {
      const value = field.fieldValue ?? ''
      fieldValues[field.fieldCode] = value
      nextSaved[field.fieldCode] = value
    })
  })
  savedValues.value = nextSaved
}

async function load() {
  if (productId.value === null) {
    info.value = null
    return
  }
  loading.value = true
  try {
    info.value = await issueApi.detail(productId.value)
    applyFieldValues()
    await loadDictOptions(allFields.value)
  } finally {
    loading.value = false
  }
}

async function handleProductChange() {
  productId.value = selectorValue.value === null ? null : String(selectorValue.value)
  stopPolling()
  batch.value = null
  info.value = null
  await load()
}

/* ==================== 保存 ==================== */
/** 分组保存：仅提交该组字段，实现分次保存与随时续写 */
async function saveFields(fields: ProductFieldVO[], successText: string): Promise<boolean> {
  if (productId.value === null) return false
  if (info.value?.fillable !== true) {
    message.warning('当前产品状态不可编辑发行信息')
    return false
  }
  if (fields.length === 0) return false
  saving.value = true
  try {
    await issueApi.save(productId.value, {
      fields: fields.map((field) => ({
        fieldCode: field.fieldCode,
        fieldValue: fieldValues[field.fieldCode] ?? '',
      })),
    })
    message.success(successText)
    await load()
    return true
  } finally {
    saving.value = false
  }
}

async function handleSaveGroup(group: FieldGroupView) {
  await saveFields(group.fields, `${group.title}已保存`)
}

async function handleSaveAll() {
  await saveFields(allFields.value, '发行信息已保存')
}

async function refreshCompleteness() {
  if (productId.value === null) return
  await load()
  message.success('完整性状态已刷新')
}

/* ==================== 附件门禁与清单 ==================== */
const attachments = computed<IssueAttachmentVO[]>(() => info.value?.attachments ?? [])
const requiredAttachments = computed(() => attachments.value.filter((item) => item.requiredFlag === 1))
const missingRequiredAttachments = computed(() =>
  requiredAttachments.value.filter((item) => item.fileId === null).map((item) => item.attachName),
)
const attachmentsReady = computed(() => missingRequiredAttachments.value.length === 0)
/** 附件门禁：发行信息完整并已保存后开放（R-026），后端同样校验 */
const attachmentEnabled = computed(() => info.value?.attachmentEnabled === true)

const attachmentGateText = computed(() => {
  if (!info.value) return '请先选择产品'
  if (attachmentEnabled.value) return ''
  const remain = info.value.completeness?.items?.length ?? 0
  return `发行信息尚未完整（还差 ${remain} 项），完整并保存后自动开放附件生成与上传`
})

const attachmentGateTitle = computed(() => attachmentGateText.value || '附件已开放')

function attachmentActionTip(action: string, attachment: IssueAttachmentVO): string {
  if (!attachmentEnabled.value) return attachmentGateText.value
  if (action === 'generate') {
    if (attachment.generableFlag !== 1) return '该附件类型仅支持上传'
    return attachment.fileId === null ? '生成附件文件' : '重新生成（生成新版本文件）'
  }
  return attachment.fileId === null ? '上传附件文件' : '上传替换当前附件'
}

/* ==================== 生成批次 ==================== */
const batch = ref<GenBatchVO | null>(null)
const batchVisible = ref(false)
let pollTimer: number | null = null

const batchPercent = computed(() => {
  const value = batch.value
  if (!value || value.totalCount === 0) return 0
  return Math.round(((value.successCount + value.failCount) / value.totalCount) * 100)
})

function stopPolling() {
  if (pollTimer !== null) {
    window.clearInterval(pollTimer)
    pollTimer = null
  }
}

function startPolling() {
  stopPolling()
  pollTimer = window.setInterval(async () => {
    const pid = productId.value
    if (pid === null || batch.value === null) {
      stopPolling()
      return
    }
    batch.value = await issueApi.batch(pid, batch.value.id)
    if (isBatchFinished(batch.value.status)) {
      stopPolling()
      await load()
    }
  }, 2000)
}

/** 批次结果统一落地：未结束时开启轮询，已结束立即刷新清单 */
async function applyBatch(result: GenBatchVO) {
  batch.value = result
  batchVisible.value = true
  if (isBatchFinished(result.status)) {
    await load()
    return
  }
  startPolling()
}

async function generateOne(attachment: IssueAttachmentVO) {
  if (productId.value === null) return
  if (!attachmentEnabled.value) {
    message.warning(attachmentGateText.value)
    return
  }
  if (attachment.generableFlag !== 1) {
    message.warning('该附件类型仅支持上传')
    return
  }
  await applyBatch(await issueApi.generate(productId.value, attachment.attachCode))
}

async function generateAll() {
  if (productId.value === null) return
  if (!attachmentEnabled.value) {
    message.warning(attachmentGateText.value)
    return
  }
  await applyBatch(await issueApi.generateAll(productId.value))
}

async function retryBatch() {
  if (productId.value === null || batch.value === null) return
  batch.value = await issueApi.retryBatch(productId.value, batch.value.id)
  startPolling()
}

/* ==================== 附件上传 ==================== */
const uploadVisible = ref(false)
const uploadAttachCode = ref<SelectValue | null>(null)
const uploadFile = ref<File | null>(null)
const uploading = ref(false)

const uploadableOptions = computed<SelectOption[]>(() =>
  attachments.value.map((item) => ({
    label: `${item.attachName}（${item.attachCode}）`,
    value: item.attachCode,
  })),
)

function openUpload(attachment?: IssueAttachmentVO) {
  if (!attachmentEnabled.value) {
    message.warning(attachmentGateText.value)
    return
  }
  uploadAttachCode.value = attachment ? attachment.attachCode : null
  uploadFile.value = null
  uploadVisible.value = true
}

function handleUploadFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  uploadFile.value = input.files?.[0] ?? null
}

/** 预签名直传对象存储后登记附件元信息（R-031） */
async function handleUpload() {
  const pid = productId.value
  if (pid === null) return
  if (uploadAttachCode.value === null) {
    message.warning('请选择附件类型')
    return
  }
  const file = uploadFile.value
  if (file === null) {
    message.warning('请选择上传文件')
    return
  }
  uploading.value = true
  try {
    const presign = await platformFileApi.presignUpload({
      fileName: file.name,
      bizType: UPLOAD_BIZ_TYPE,
      bizId: pid,
    })
    await fetch(presign.url, { method: 'PUT', body: file })
    await issueApi.upload(pid, {
      attachCode: String(uploadAttachCode.value),
      fileName: file.name,
      storageBucket: presign.bucket,
      storagePath: presign.objectName,
      sizeBytes: String(file.size),
      mimeType: file.type || undefined,
    })
    message.success('附件已上传')
    uploadVisible.value = false
    await load()
  } finally {
    uploading.value = false
  }
}

/* ==================== 提交发行审批 ==================== */
const resultVisible = ref(false)
const submitInstanceNo = ref<string | null>(null)
const submitStatus = ref<string | null>(null)

const canSubmit = computed(
  () => info.value?.fillable === true && liveComplete.value && attachmentsReady.value,
)

const submitTip = computed(() => {
  if (!info.value) return '请先选择产品'
  if (!info.value.fillable) return '当前产品状态不可提交发行审批'
  if (!liveComplete.value) return `发行信息未完整，还差 ${liveIssues.value.length} 项`
  if (!attachmentsReady.value) return `必需附件未齐备：${missingRequiredAttachments.value.join('、')}`
  return '提交发行审批'
})

async function handleSubmit() {
  if (productId.value === null) return
  if (!canSubmit.value) {
    message.warning(submitTip.value)
    return
  }
  submitting.value = true
  try {
    const saved = await saveFields(allFields.value, '发行信息已保存')
    if (!saved) return
    const result = await issueApi.submit(productId.value)
    submitInstanceNo.value = result.instanceNo
    submitStatus.value = result.prodStatus
    resultVisible.value = true
    message.success('发行审批已提交')
    await load()
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const page = await ledgerApi.page({ pageNum: 1, pageSize: 200 })
  products.value = page.records
  if (productId.value !== null) await load()
})

onUnmounted(stopPolling)
</script>

<template>
  <div class="yd-issue">
    <section class="yd-card yd-issue__head">
      <div>
        <h2 class="yd-issue__title">产品发行信息补充</h2>
        <p class="yd-issue__desc">
          发行信息按分组分次保存；完整并保存后附件生成与上传自动开放，发行信息与必需附件齐备后方可提交发行审批。
        </p>
      </div>
      <div class="yd-issue__selector">
        <YdSelect
          v-model="selectorValue"
          :options="productOptions"
          placeholder="选择产品"
          hide-empty-option
          @change="handleProductChange"
        />
      </div>
    </section>

    <template v-if="info">
      <section class="yd-card yd-issue__summary">
        <div class="yd-issue__summary-head">
          <h3 class="yd-issue__summary-title">
            申报阶段已锁定信息
            <span class="yd-issue__lock">{{ info.baseInfoLocked ? '基础信息已锁定' : '基础信息未锁定' }}</span>
          </h3>
          <YdTag :text="productStatusText(info.prodStatus)" :type="productStatusType(info.prodStatus)" />
        </div>
        <div class="yd-issue__summary-grid">
          <p><span>产品代码</span>{{ info.prodCode }}</p>
          <p><span>产品名称</span>{{ info.prodName }}</p>
          <p><span>产品类型</span>{{ info.prodTypeName ?? '—' }}</p>
          <p><span>当前状态</span>{{ productStatusText(info.prodStatus) }}</p>
          <p><span>字段定义版本</span>v{{ info.fieldVersion }}</p>
          <p><span>发行信息</span>{{ info.issueCompleteFlag === 1 ? '已完整（基础信息已锁定）' : '补充中' }}</p>
        </div>
        <p class="yd-issue__hint">
          以上信息来自申报阶段，页面内不可修改；发行信息完整后如需调整基础信息，须走产品变更流程（R-027）。
        </p>
      </section>

      <div class="yd-issue__layout">
        <div class="yd-issue__main">
          <p v-if="!info.fillable" class="yd-issue__readonly-bar">
            当前产品状态不可编辑发行信息，页面以只读方式展示已保存内容。
          </p>

          <section
            v-for="group in groups"
            :key="group.key"
            class="yd-card yd-issue__group"
            :class="{ 'is-dirty': groupDirty(group) }"
          >
            <header class="yd-issue__group-head">
              <div class="yd-issue__group-title-wrap">
                <h3 class="yd-issue__group-title">{{ group.title }}</h3>
                <span class="yd-issue__group-meta">
                  已填 {{ groupFilledCount(group) }} / {{ group.fields.length }} 项
                  <template v-if="groupRequiredCount(group) > 0">· 必填 {{ groupRequiredCount(group) }} 项</template>
                  <span v-if="groupDirty(group)" class="yd-issue__dirty">未保存</span>
                </span>
              </div>
              <button
                type="button"
                class="yd-btn yd-btn--sm"
                :disabled="saving || !info.fillable"
                @click="handleSaveGroup(group)"
              >
                保存本组
              </button>
            </header>

            <div class="yd-form-grid">
              <label
                v-for="field in group.fields"
                :key="field.fieldCode"
                class="yd-field"
                :class="{ 'is-invalid': liveIssueIndex[field.fieldCode] }"
                :data-field-code="field.fieldCode"
              >
                <span class="yd-field__label">
                  {{ field.fieldName }}<span v-if="field.requiredFlag === 1" class="yd-field__required">*</span>
                </span>
                <YdSelect
                  v-if="field.dataType === 'DICT'"
                  :model-value="fieldValues[field.fieldCode] === '' ? null : fieldValues[field.fieldCode]"
                  :options="field.dictTypeCode ? dictOptions[field.dictTypeCode] ?? [] : []"
                  :disabled="!info.fillable"
                  clearable
                  hide-empty-option
                  :placeholder="`请选择${field.fieldName}`"
                  @update:model-value="fieldValues[field.fieldCode] = $event === null ? '' : String($event)"
                />
                <YdDatePicker
                  v-else-if="field.dataType === 'DATE'"
                  :model-value="fieldValues[field.fieldCode]"
                  :disabled="!info.fillable"
                  placeholder="请选择日期"
                  @update:model-value="fieldValues[field.fieldCode] = $event"
                />
                <YdAmountInput
                  v-else-if="field.dataType === 'AMOUNT'"
                  :model-value="fieldValues[field.fieldCode]"
                  :disabled="!info.fillable"
                  placeholder="请输入金额"
                  @update:model-value="fieldValues[field.fieldCode] = $event"
                />
                <YdNumberInput
                  v-else-if="field.dataType === 'NUMBER'"
                  :model-value="fieldValues[field.fieldCode] === '' ? null : Number(fieldValues[field.fieldCode])"
                  :disabled="!info.fillable"
                  :placeholder="`请输入${field.fieldName}`"
                  @update:model-value="fieldValues[field.fieldCode] = $event === null ? '' : String($event)"
                />
                <input
                  v-else
                  v-model="fieldValues[field.fieldCode]"
                  class="yd-control"
                  :disabled="!info.fillable"
                  :inputmode="field.dataType === 'RATE' ? 'decimal' : 'text'"
                  :placeholder="`请输入${field.fieldName}`"
                />
                <span v-if="liveIssueIndex[field.fieldCode]" class="yd-field__error">
                  {{ liveIssueIndex[field.fieldCode].message }}
                </span>
              </label>
            </div>
          </section>

          <section class="yd-card yd-issue__attachments">
            <header class="yd-issue__group-head">
              <div class="yd-issue__group-title-wrap">
                <h3 class="yd-issue__group-title">产品附件</h3>
                <span class="yd-issue__group-meta">
                  必需附件 {{ requiredAttachments.length - missingRequiredAttachments.length }} /
                  {{ requiredAttachments.length }} 已齐备
                </span>
              </div>
              <div class="yd-issue__actions">
                <YdTooltip :content="attachmentEnabled ? '上传附件' : attachmentGateText">
                  <button
                    v-permission="'PRODUCT_ISSUE_ATTACHMENT_UPLOAD'"
                    type="button"
                    class="yd-btn yd-btn--sm is-icon-only"
                    :disabled="!attachmentEnabled"
                    aria-label="上传附件"
                    @click="openUpload()"
                  >
                    <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                      <path
                        d="M8 11V3M5 6l3-3 3 3M3 13h10"
                        stroke="currentColor"
                        stroke-width="1.3"
                        stroke-linecap="round"
                        stroke-linejoin="round"
                      />
                    </svg>
                  </button>
                </YdTooltip>
                <YdTooltip :content="attachmentEnabled ? '一键生成全部附件（异步批次）' : attachmentGateText">
                  <button
                    v-permission="'PRODUCT_ISSUE_ATTACHMENT_GENERATE_ALL'"
                    type="button"
                    class="yd-btn yd-btn--primary yd-btn--sm is-icon-only"
                    :disabled="!attachmentEnabled"
                    aria-label="一键生成全部附件"
                    @click="generateAll"
                  >
                    <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                      <path
                        d="M8 2l1.4 3.9L13.4 7 9.4 8.4 8 12.4 6.6 8.4 2.6 7l4-1.1L8 2z"
                        stroke="currentColor"
                        stroke-width="1.3"
                        stroke-linejoin="round"
                      />
                    </svg>
                  </button>
                </YdTooltip>
                <YdTooltip content="刷新附件清单">
                  <button
                    type="button"
                    class="yd-btn yd-btn--sm is-icon-only"
                    aria-label="刷新附件清单"
                    @click="load"
                  >
                    <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                      <path
                        d="M13 8a5 5 0 11-2-4M13 2.5V6h-3.5"
                        stroke="currentColor"
                        stroke-width="1.3"
                        stroke-linecap="round"
                        stroke-linejoin="round"
                      />
                    </svg>
                  </button>
                </YdTooltip>
              </div>
            </header>

            <p v-if="!attachmentEnabled" class="yd-issue__gate">
              {{ attachmentGateText }}
            </p>
            <p v-else-if="!attachmentsReady" class="yd-issue__gate">
              必需附件尚未齐备：{{ missingRequiredAttachments.join('、') }}；齐备后方可提交发行审批。
            </p>

            <table class="yd-table">
              <thead>
                <tr>
                  <th>附件编码</th>
                  <th>附件名称</th>
                  <th>类型</th>
                  <th>当前文件</th>
                  <th>来源</th>
                  <th>最近更新</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in attachments" :key="item.attachCode">
                  <td>{{ item.attachCode }}</td>
                  <td>{{ item.attachName }}</td>
                  <td>{{ item.requiredFlag === 1 ? '必需' : '可选' }}</td>
                  <td>
                    <span v-if="item.fileId !== null">#{{ item.fileId }}</span>
                    <span v-else class="yd-issue__muted">未生成</span>
                  </td>
                  <td>{{ item.sourceType === 'UPLOADED' ? '人工上传' : item.sourceType === 'GENERATED' ? '系统生成' : '—' }}</td>
                  <td>{{ formatDateTime(item.updateTime) }}</td>
                  <td class="yd-issue__row-actions">
                    <YdTooltip v-if="item.generableFlag === 1" :content="attachmentActionTip('generate', item)">
                      <button
                        v-permission="'PRODUCT_ISSUE_ATTACHMENT_GENERATE'"
                        type="button"
                        class="yd-btn yd-btn--sm is-icon-only"
                        :disabled="!attachmentEnabled"
                        aria-label="生成附件"
                        @click="generateOne(item)"
                      >
                        <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                          <path
                            d="M8 2l1.4 3.9L13.4 7 9.4 8.4 8 12.4 6.6 8.4 2.6 7l4-1.1L8 2z"
                            stroke="currentColor"
                            stroke-width="1.3"
                            stroke-linejoin="round"
                          />
                        </svg>
                      </button>
                    </YdTooltip>
                    <YdTooltip :content="attachmentActionTip('upload', item)">
                      <button
                        v-permission="'PRODUCT_ISSUE_ATTACHMENT_UPLOAD'"
                        type="button"
                        class="yd-btn yd-btn--sm is-icon-only"
                        :disabled="!attachmentEnabled"
                        aria-label="上传附件"
                        @click="openUpload(item)"
                      >
                        <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                          <path
                            d="M8 11V3M5 6l3-3 3 3M3 13h10"
                            stroke="currentColor"
                            stroke-width="1.3"
                            stroke-linecap="round"
                            stroke-linejoin="round"
                          />
                        </svg>
                      </button>
                    </YdTooltip>
                  </td>
                </tr>
                <tr v-if="attachments.length === 0">
                  <td colspan="7" class="yd-issue__empty">该产品类型未配置附件</td>
                </tr>
              </tbody>
            </table>
          </section>
        </div>

        <aside class="yd-card yd-issue__side">
          <h3 class="yd-issue__summary-title">发行信息完整性</h3>
          <div class="yd-issue__percent">
            <strong>{{ livePercent }}%</strong>
            <span>已完成 {{ liveCompleted }} / {{ liveTotal }} 项</span>
          </div>
          <YdProgress
            :percentage="livePercent"
            :status="liveComplete ? 'success' : 'warning'"
            :stroke-width="8"
          />
          <p class="yd-issue__hint">
            {{
              liveComplete
                ? '字段定义要求的必填项与校验规则均已满足。'
                : `还差 ${liveIssues.length} 项：补全并保存后附件与提交自动开放。`
            }}
          </p>

          <ul class="yd-issue__gate-list">
            <li>
              <span>附件门禁</span>
              <YdTag :text="attachmentEnabled ? '已开放' : '未开放'" :type="attachmentEnabled ? 'success' : 'warning'" size="small" />
            </li>
            <li>
              <span>必需附件</span>
              <YdTag
                :text="attachmentsReady ? '已齐备' : `${missingRequiredAttachments.length} 项待补`"
                :type="attachmentsReady ? 'success' : 'warning'"
                size="small"
              />
            </li>
            <li>
              <span>提交发行审批</span>
              <YdTag :text="canSubmit ? '可提交' : '不可提交'" :type="canSubmit ? 'success' : 'default'" size="small" />
            </li>
          </ul>

          <div v-if="issuesByGroup.length > 0" class="yd-issue__issues">
            <p class="yd-issue__issues-title">待补全项</p>
            <div v-for="group in issuesByGroup" :key="group.title" class="yd-issue__issues-group">
              <p class="yd-issue__issues-group-title">{{ group.title }}（{{ group.items.length }}）</p>
              <ul>
                <li v-for="item in group.items" :key="item.fieldCode">
                  <button type="button" class="yd-issue__issue-name" @click="scrollToField(item.fieldCode)">
                    {{ item.fieldName }}
                  </button>
                  <span class="yd-issue__issue-msg">{{ item.message }}</span>
                </li>
              </ul>
            </div>
          </div>
          <p v-else class="yd-issue__hint">校验通过，未发现未完成项。</p>

          <div class="yd-issue__side-actions">
            <button
              type="button"
              class="yd-btn yd-btn--sm"
              :disabled="saving || !info.fillable"
              @click="handleSaveAll"
            >
              保存全部字段
            </button>
            <button type="button" class="yd-btn yd-btn--sm" :disabled="loading" @click="refreshCompleteness">
              重新校验
            </button>
          </div>
          <p v-if="dirtyGroupCount > 0" class="yd-issue__hint">
            有 {{ dirtyGroupCount }} 个分组存在未保存修改。
          </p>

          <YdTooltip :content="submitTip" placement="left">
            <button
              v-permission="'PRODUCT_ISSUE_SUBMIT'"
              type="button"
              class="yd-btn yd-btn--primary yd-issue__submit"
              :disabled="!canSubmit || submitting || saving"
              @click="handleSubmit"
            >
              {{ submitting ? '提交中…' : '提交发行审批' }}
            </button>
          </YdTooltip>
        </aside>
      </div>
    </template>

    <section v-else-if="!loading" class="yd-issue__placeholder">
      请选择需要补充发行信息的产品；也可从产品台账的「发行补充」入口进入。
    </section>

    <YdDialog v-model:visible="batchVisible" title="附件生成批次" :width="820" :show-footer="false">
      <div v-if="batch" class="yd-issue__batch">
        <div class="yd-issue__summary-grid">
          <p><span>批次号</span>{{ batch.batchNo }}</p>
          <p><span>批次状态</span>{{ GEN_BATCH_STATUS_LABELS[batch.status] ?? batch.status }}</p>
          <p><span>总 / 成功 / 失败</span>{{ batch.totalCount }} / {{ batch.successCount }} / {{ batch.failCount }}</p>
          <p><span>开始时间</span>{{ formatDateTime(batch.startTime) }}</p>
          <p><span>结束时间</span>{{ formatDateTime(batch.endTime) }}</p>
        </div>
        <YdProgress
          :percentage="batchPercent"
          :status="batch.status === 'FAILED' ? 'danger' : batch.status === 'PARTIAL' ? 'warning' : 'success'"
          :stroke-width="10"
        />
        <table class="yd-table">
          <thead>
            <tr>
              <th>附件编码</th>
              <th>状态</th>
              <th>文件 ID</th>
              <th>失败原因</th>
              <th>重试次数</th>
              <th>开始时间</th>
              <th>结束时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="detail in batch.details ?? []" :key="detail.id">
              <td>{{ detail.attachCode ?? '—' }}</td>
              <td>{{ detail.status }}</td>
              <td>{{ detail.fileId ?? '—' }}</td>
              <td>{{ detail.failReason ?? '—' }}</td>
              <td>{{ detail.retryCount ?? 0 }}</td>
              <td>{{ formatDateTime(detail.startTime) }}</td>
              <td>{{ formatDateTime(detail.endTime) }}</td>
            </tr>
            <tr v-if="!batch.details || batch.details.length === 0">
              <td colspan="7" class="yd-issue__empty">批次执行中，暂无明细</td>
            </tr>
          </tbody>
        </table>
        <div class="yd-issue__actions">
          <button
            v-if="batch.status === 'PARTIAL' || batch.status === 'FAILED'"
            type="button"
            class="yd-btn yd-btn--primary"
            @click="retryBatch"
          >
            续生成失败附件
          </button>
        </div>
      </div>
    </YdDialog>

    <YdDialog v-model:visible="uploadVisible" title="上传附件" :width="620" :show-footer="false">
      <div class="yd-form-grid">
        <label class="yd-field">
          <span class="yd-field__label">附件类型<span class="yd-field__required">*</span></span>
          <YdSelect
            v-model="uploadAttachCode"
            :options="uploadableOptions"
            placeholder="请选择附件类型"
            hide-empty-option
          />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">附件文件</span>
          <input type="file" class="yd-control" :disabled="uploading" @change="handleUploadFileChange" />
          <span class="yd-field__desc">同名附件将生成新版本，历史版本保留（R-032）</span>
        </label>
        <div class="yd-issue__actions">
          <button type="button" class="yd-btn yd-btn--primary" :disabled="uploading" @click="handleUpload">
            {{ uploading ? '上传中…' : '上传' }}
          </button>
        </div>
      </div>
    </YdDialog>

    <YdDialog v-model:visible="resultVisible" title="发行审批提交结果" :width="520" :show-footer="false">
      <div class="yd-issue__summary-grid">
        <p><span>产品状态</span>{{ productStatusText(submitStatus) }}</p>
        <p><span>审批实例编号</span>{{ submitInstanceNo ?? '—' }}</p>
      </div>
    </YdDialog>
  </div>
</template>

<style scoped>
.yd-issue {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-issue__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
}

.yd-issue__title {
  font-size: 15px;
  font-weight: 600;
}

.yd-issue__desc {
  margin-top: 4px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-issue__selector {
  width: 280px;
}

.yd-issue__summary,
.yd-issue__group,
.yd-issue__attachments,
.yd-issue__side {
  padding: 14px 16px;
}

.yd-issue__summary-head,
.yd-issue__group-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.yd-issue__summary-title,
.yd-issue__group-title {
  font-size: 13px;
  font-weight: 600;
}

.yd-issue__lock {
  margin-left: 8px;
  padding: 1px 6px;
  border-radius: var(--yd-radius);
  background: var(--yd-bg-subtle);
  color: var(--yd-text-tertiary);
  font-size: 11px;
  font-weight: 400;
}

.yd-issue__summary-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 8px 16px;
  font-size: 12px;
}

.yd-issue__summary-grid > p {
  display: flex;
  gap: 8px;
}

.yd-issue__summary-grid > p > span:first-child {
  min-width: 84px;
  color: var(--yd-text-tertiary);
}

.yd-issue__layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 12px;
  align-items: start;
}

.yd-issue__main {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
}

.yd-issue__side {
  position: sticky;
  top: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: calc(100vh - 120px);
  overflow-y: auto;
}

.yd-issue__readonly-bar,
.yd-issue__gate {
  margin-bottom: 10px;
  padding: 8px 12px;
  border-radius: var(--yd-radius);
  background: var(--yd-bg-subtle);
  color: var(--yd-warning);
  font-size: 12px;
  line-height: 1.6;
}

.yd-issue__percent {
  display: flex;
  align-items: baseline;
  gap: 8px;
  font-size: 12px;
  color: var(--yd-text-tertiary);
}

.yd-issue__percent > strong {
  font-size: 20px;
  color: var(--yd-text-primary);
}

.yd-issue__group-meta {
  display: block;
  margin-top: 2px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  font-weight: 400;
}

.yd-issue__dirty {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: var(--yd-radius);
  background: var(--yd-bg-subtle);
  color: var(--yd-warning);
}

.yd-form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(230px, 1fr));
  gap: 14px;
}

.yd-field.is-invalid :deep(.yd-control) {
  border-color: var(--yd-danger);
}

.yd-field__error {
  margin-top: 2px;
  color: var(--yd-danger);
  font-size: 11px;
  line-height: 1.5;
}

.yd-issue__gate-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 0;
  margin: 0;
  list-style: none;
  font-size: 12px;
}

.yd-issue__gate-list > li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  color: var(--yd-text-secondary);
}

.yd-issue__issues {
  border-top: 1px dashed var(--yd-border-light);
  padding-top: 8px;
}

.yd-issue__issues-title {
  margin-bottom: 6px;
  color: var(--yd-text-secondary);
  font-size: 12px;
  font-weight: 600;
}

.yd-issue__issues-group + .yd-issue__issues-group {
  margin-top: 8px;
}

.yd-issue__issues-group-title {
  margin-bottom: 4px;
  color: var(--yd-text-tertiary);
  font-size: 11px;
}

.yd-issue__issues-group ul {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin: 0;
  padding: 0;
  list-style: none;
  font-size: 12px;
}

.yd-issue__issues-group li {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.yd-issue__issue-name {
  padding: 0;
  border: none;
  background: none;
  color: var(--yd-primary);
  font-size: 12px;
  cursor: pointer;
}

.yd-issue__issue-msg {
  color: var(--yd-text-tertiary);
  font-size: 11px;
}

.yd-issue__side-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.yd-issue__side :deep(.yd-tooltip) {
  display: flex;
  width: 100%;
}

.yd-issue__submit {
  width: 100%;
}

.yd-issue__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 4px;
}

.yd-issue__hint {
  color: var(--yd-text-tertiary);
  font-size: 12px;
  line-height: 1.6;
}

.yd-issue__muted {
  color: var(--yd-text-tertiary);
}

.yd-issue__empty {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-issue__row-actions {
  white-space: nowrap;
}

.yd-issue__placeholder {
  padding: 40px;
  border: 1px dashed var(--yd-border);
  border-radius: var(--yd-radius-lg);
  color: var(--yd-text-tertiary);
  font-size: 13px;
  text-align: center;
}

.yd-issue__batch {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

@media (max-width: 1200px) {
  .yd-issue__layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .yd-issue__side {
    position: static;
    max-height: none;
  }
}
</style>
