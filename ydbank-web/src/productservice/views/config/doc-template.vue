<script setup lang="ts">
/**
 * 文档模板管理（《产品中心》11.6、R-029、R-030）。
 *
 * 页面按真实业务流组织：
 * 1. 上传文档模板（模板文件正文由页面解析后提交，系统自动识别 ${} 占位符）；
 * 2. 配置取数逻辑：只能选择已注册脚本，并配置其全部必需入参（生成文件时缺参即失败）；
 * 3. 系统解析取数逻辑可提供的结果字段；
 * 4. 建立「结果字段 → 占位符」映射，占位符全部覆盖后模板才可启用。
 *
 * 页面配置的取数逻辑只是默认取值逻辑，开发人员可在后端以代码覆盖，覆盖后以代码逻辑为准。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import {
  docTemplateApi,
  type DocPlaceholderMap,
  type DocScriptVO,
  type DocTemplateContentVO,
  type DocTemplateVO,
} from '@/productservice/api/doctemplate'
import { typeApi, type ProdTypeVO } from '@/productservice/api/type'
import { ledgerApi, type ProductVO } from '@/productservice/api/ledger'
import {
  DOC_PARAM_SOURCE_OPTIONS,
  DOC_TEMPLATE_TYPE_OPTIONS,
} from '@/productservice/constant/product'
import { platformFileApi } from '@/common/api/file'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdAddButton,
  YdConfirmDialog,
  YdDialog,
  YdSelect,
  YdTag,
  YdTextarea,
  YdTooltip,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDateTime, statusText } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/** 模板文件直传业务类型：文档模板 */
const UPLOAD_BIZ_TYPE = 'PRODUCT_DOC_TEMPLATE'

const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

/* ==================== 查询与列表 ==================== */
const query = reactive({
  keyword: '',
  templateType: null as SelectValue | null,
  prodTypeId: null as SelectValue | null,
  status: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<DocTemplateVO[]>([])
const total = ref<string>('0')
const prodTypes = ref<ProdTypeVO[]>([])
const products = ref<ProductVO[]>([])

const prodTypeOptions = computed<SelectOption[]>(() =>
  prodTypes.value.map((item) => ({ label: `${item.prodTypeName}（${item.prodTypeCode}）`, value: item.id })),
)

/** 产品类型 ID → 名称；模板视图仅返回 ID */
function prodTypeText(prodTypeId: string | null): string {
  if (prodTypeId === null) return '—'
  return prodTypeOptions.value.find((option) => option.value === prodTypeId)?.label ?? prodTypeId
}

/** 已映射占位符数量 */
function mappedText(row: DocTemplateVO): string {
  const count = row.placeholderCount ?? 0
  const unmapped = row.unmappedCount ?? 0
  return `${count - unmapped} / ${count}`
}

async function load() {
  loading.value = true
  try {
    const page = await docTemplateApi.page({
      keyword: query.keyword || undefined,
      templateType: query.templateType === null ? undefined : String(query.templateType),
      prodTypeId: query.prodTypeId === null ? undefined : String(query.prodTypeId),
      status: query.status === null ? undefined : String(query.status),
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
  query.keyword = ''
  query.templateType = null
  query.prodTypeId = null
  query.status = null
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/* ==================== 上传 / 修改模板 ==================== */
const templateVisible = ref(false)
const editingId = ref<string | null>(null)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)
const templateFile = ref<File | null>(null)

const templateForm = reactive({
  templateCode: '',
  templateName: '',
  templateType: 'GENERATABLE' as SelectValue,
  prodTypeId: null as SelectValue | null,
  content: '',
  remark: '',
})

const templateGroups = [{ key: 'base', title: '模板信息', description: '上传模板文件后由系统自动识别正文占位符' }]

const templateRules: FormRules = {
  templateCode: [{ required: true, message: '请输入模板编码' }],
  templateName: [{ required: true, message: '请输入模板名称' }],
  templateType: [{ required: true, message: '请选择模板类型' }],
}

/** 上传前本地识别出的占位符，便于确认模板正文是否正确 */
const detectedPlaceholders = computed<string[]>(() => {
  const matched = templateForm.content.match(/\$\{[A-Za-z0-9_-]{1,128}}/g) ?? []
  return Array.from(new Set(matched))
})

/** 可生成模板需要解析正文识别占位符，固定文件模板只登记文件 */
const isGeneratable = computed(() => String(templateForm.templateType) === 'GENERATABLE')

const fileAccept = computed(() => (isGeneratable.value ? '.txt,.md' : undefined))

/** 占位符展示文案 */
function placeholderText(code: string): string {
  return '${' + code + '}'
}

function openCreate() {
  editingId.value = null
  templateFile.value = null
  templateForm.templateCode = ''
  templateForm.templateName = ''
  templateForm.templateType = 'GENERATABLE'
  templateForm.prodTypeId = null
  templateForm.content = ''
  templateForm.remark = ''
  templateVisible.value = true
}

function openEdit(row: DocTemplateVO) {
  editingId.value = row.id
  templateFile.value = null
  templateForm.templateCode = row.templateCode
  templateForm.templateName = row.templateName
  templateForm.templateType = row.templateType
  templateForm.prodTypeId = row.prodTypeId
  templateForm.content = ''
  templateForm.remark = row.remark ?? ''
  templateVisible.value = true
}

/**
 * 选择模板文件：正文由页面解析，避免手工粘贴正文造成与文件不一致。
 */
async function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0] ?? null
  templateFile.value = file
  templateForm.content = ''
  if (file === null || !isGeneratable.value) return
  if (!/\.(txt|md)$/i.test(file.name)) {
    message.warning('可生成模板需为文本格式（.txt / .md），系统需要解析正文识别占位符')
    input.value = ''
    templateFile.value = null
    return
  }
  const text = await file.text()
  if (text.trim() === '') {
    message.warning('模板文件正文为空，无法识别占位符')
    return
  }
  templateForm.content = text
}

/** 切换为固定文件模板时不再需要正文 */
function handleTemplateTypeChange() {
  if (!isGeneratable.value) {
    templateForm.content = ''
  }
}

async function handleTemplateSubmit() {
  const result = formRef.value?.validate({
    templateCode: templateForm.templateCode,
    templateName: templateForm.templateName,
    templateType: templateForm.templateType,
  })
  if (!result?.valid) return

  if (editingId.value !== null) {
    submitting.value = true
    try {
      const payload = {
        templateName: templateForm.templateName,
        prodTypeId: templateForm.prodTypeId === null ? null : String(templateForm.prodTypeId),
        remark: templateForm.remark || undefined,
      }
      if (templateFile.value !== null) {
        if (isGeneratable.value && templateForm.content.trim() === '') {
          message.warning('模板文件正文为空，无法识别占位符')
          return
        }
        const presign = await platformFileApi.presignUpload({
          fileName: templateFile.value.name,
          bizType: UPLOAD_BIZ_TYPE,
          bizId: templateForm.templateCode,
        })
        await fetch(presign.url, { method: 'PUT', body: templateFile.value })
        await docTemplateApi.update(editingId.value, {
          ...payload,
          fileName: templateFile.value.name,
          storageBucket: presign.bucket,
          storagePath: presign.objectName,
          sizeBytes: String(templateFile.value.size),
          mimeType: templateFile.value.type || undefined,
          content: templateForm.content,
        })
      } else {
        await docTemplateApi.update(editingId.value, payload)
      }
      message.success(templateFile.value === null ? '模板已修改' : '模板已替换，请重新完成取数逻辑与占位符映射')
      templateVisible.value = false
      await load()
    } finally {
      submitting.value = false
    }
    return
  }

  if (templateFile.value === null) {
    message.warning('请选择模板文件')
    return
  }
  if (isGeneratable.value && templateForm.content.trim() === '') {
    message.warning('模板文件正文为空，无法识别占位符')
    return
  }

  const file = templateFile.value
  submitting.value = true
  try {
    const presign = await platformFileApi.presignUpload({
      fileName: file.name,
      bizType: UPLOAD_BIZ_TYPE,
      bizId: templateForm.templateCode,
    })
    await fetch(presign.url, { method: 'PUT', body: file })
    await docTemplateApi.upload({
      templateCode: templateForm.templateCode,
      templateName: templateForm.templateName,
      templateType: String(templateForm.templateType),
      prodTypeId: templateForm.prodTypeId === null ? null : String(templateForm.prodTypeId),
      fileName: file.name,
      storageBucket: presign.bucket,
      storagePath: presign.objectName,
      sizeBytes: String(file.size),
      mimeType: file.type || undefined,
      content: templateForm.content,
      remark: templateForm.remark || undefined,
    })
    message.success('模板已上传，系统已识别占位符，请继续配置取数逻辑')
    templateVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

/* ==================== 取数逻辑配置 ==================== */
interface ParamDraft {
  paramCode: string
  valueSource: SelectValue
  fieldCode: string
  constValue: string
}

const logicVisible = ref(false)
const logicLoading = ref(false)
const logicSaving = ref(false)
const logicTemplate = ref<DocTemplateVO | null>(null)
const logicScriptCode = ref<SelectValue | null>(null)
const logicParams = ref<ParamDraft[]>([])
const scripts = ref<DocScriptVO[]>([])

const scriptOptions = computed<SelectOption[]>(() =>
  scripts.value.map((item) => ({ label: `${item.scriptName}（${item.scriptCode}）`, value: item.scriptCode })),
)

const resultFields = computed<string[]>(() => {
  if (logicScriptCode.value === null) return []
  return scripts.value.find((item) => item.scriptCode === String(logicScriptCode.value))?.outputFields ?? []
})

/** 入参行：保留已有绑定，新入参默认取产品 ID 字段 */
function buildParamDrafts(scriptCode: SelectValue | null, existing: ParamDraft[]): ParamDraft[] {
  if (scriptCode === null) return []
  const script = scripts.value.find((item) => item.scriptCode === String(scriptCode))
  if (!script) return []
  return script.paramCodes.map((code) => {
    const found = existing.find((item) => item.paramCode === code)
    return found ?? { paramCode: code, valueSource: 'PRODUCT_FIELD', fieldCode: code, constValue: '' }
  })
}

async function loadScripts(prodTypeId: string | null) {
  scripts.value = await docTemplateApi.scripts(prodTypeId)
}

async function openLogic(row: DocTemplateVO) {
  logicTemplate.value = row
  logicScriptCode.value = null
  logicParams.value = []
  logicVisible.value = true
  logicLoading.value = true
  try {
    const [detail] = await Promise.all([docTemplateApi.detail(row.id), loadScripts(row.prodTypeId)])
    logicTemplate.value = detail
    logicScriptCode.value = detail.scriptCode
    logicParams.value = (detail.requiredParams ?? []).map((item) => ({
      paramCode: item.paramCode,
      valueSource: item.valueSource,
      fieldCode: item.fieldCode ?? '',
      constValue: item.constValue ?? '',
    }))
    logicParams.value = buildParamDrafts(detail.scriptCode, logicParams.value)
  } finally {
    logicLoading.value = false
  }
}

function handleScriptChange(value: SelectValue | null) {
  logicParams.value = buildParamDrafts(value, logicParams.value)
}

function handleParamSourceChange(draft: ParamDraft, value: SelectValue | null) {
  if (value === 'CONSTANT') {
    draft.fieldCode = ''
  } else {
    draft.constValue = ''
  }
}

async function handleSaveLogic() {
  if (!logicTemplate.value) return
  if (logicScriptCode.value === null) {
    message.warning('请选择取数逻辑')
    return
  }
  const params = logicParams.value.map((item) => ({
    paramCode: item.paramCode,
    valueSource: String(item.valueSource),
    fieldCode: item.valueSource === 'CONSTANT' ? undefined : item.fieldCode || undefined,
    constValue: item.valueSource === 'CONSTANT' ? item.constValue || undefined : undefined,
  }))
  const missing = params.filter((item) =>
    item.valueSource === 'CONSTANT' ? !item.constValue : !item.fieldCode,
  )
  if (missing.length > 0) {
    message.warning(`请补全必需入参取值：${missing.map((item) => item.paramCode).join('、')}`)
    return
  }
  logicSaving.value = true
  try {
    await docTemplateApi.saveLogic(logicTemplate.value.id, {
      scriptCode: String(logicScriptCode.value),
      params,
    })
    message.success('取数逻辑已保存')
    logicVisible.value = false
    await load()
  } finally {
    logicSaving.value = false
  }
}

/* ==================== 占位符映射 ==================== */
interface PlaceholderDraft {
  placeholderCode: string
  placeholderName: string | null
  fieldCode: SelectValue | null
  mappedFlag: number
}

const mappingVisible = ref(false)
const mappingLoading = ref(false)
const mappingSaving = ref(false)
const mappingTemplate = ref<DocTemplateVO | null>(null)
const mappingDrafts = ref<PlaceholderDraft[]>([])

const resultFieldOptions = computed<SelectOption[]>(() =>
  (mappingTemplate.value?.resultFields ?? []).map((field) => ({ label: field, value: field })),
)

const mappingIncomplete = computed(
  () => mappingDrafts.value.filter((item) => item.fieldCode === null || String(item.fieldCode) === '').length,
)

async function openMapping(row: DocTemplateVO) {
  mappingTemplate.value = row
  mappingDrafts.value = []
  mappingVisible.value = true
  mappingLoading.value = true
  try {
    const detail = await docTemplateApi.detail(row.id)
    mappingTemplate.value = detail
    mappingDrafts.value = (detail.placeholders ?? []).map((item) => ({
      placeholderCode: item.placeholderCode,
      placeholderName: item.placeholderName,
      fieldCode: item.fieldCode,
      mappedFlag: item.mappedFlag,
    }))
  } finally {
    mappingLoading.value = false
  }
}

async function handleSaveMappings() {
  if (!mappingTemplate.value) return
  const mappings: DocPlaceholderMap[] = mappingDrafts.value
    .filter((item) => item.fieldCode !== null && String(item.fieldCode) !== '')
    .map((item) => ({ placeholderCode: item.placeholderCode, fieldCode: String(item.fieldCode) }))
  if (mappings.length === 0) {
    message.warning('请至少为一个占位符选择结果字段')
    return
  }
  mappingSaving.value = true
  try {
    await docTemplateApi.mapPlaceholders(mappingTemplate.value.id, mappings)
    message.success('占位符映射已保存')
    mappingVisible.value = false
    await load()
  } finally {
    mappingSaving.value = false
  }
}

/* ==================== 启停 / 删除 ==================== */
function enable(row: DocTemplateVO) {
  if ((row.unmappedCount ?? 0) > 0) {
    message.warning(`仍有 ${row.unmappedCount} 个占位符未完成映射，不可启用`)
    return
  }
  askConfirm('启用模板', `确认启用模板「${row.templateName}」？启用后可用于产品文件生成。`, false, async () => {
    await docTemplateApi.enable(row.id)
    message.success('模板已启用')
    await load()
  })
}

function disable(row: DocTemplateVO) {
  askConfirm('停用模板', `确认停用模板「${row.templateName}」？停用后不再参与文件生成。`, true, async () => {
    await docTemplateApi.disable(row.id)
    message.success('模板已停用')
    await load()
  })
}

function remove(row: DocTemplateVO) {
  askConfirm('删除模板', `确认删除模板「${row.templateName}」？`, true, async () => {
    await docTemplateApi.remove(row.id)
    message.success('模板已删除')
    await load()
  })
}

/* ==================== 预览 ==================== */
const previewVisible = ref(false)
const previewLoading = ref(false)
const previewTemplateId = ref<string | null>(null)
const previewProductId = ref<SelectValue | null>(null)
const previewContent = ref<DocTemplateContentVO | null>(null)

const productOptions = computed<SelectOption[]>(() =>
  products.value.map((item) => ({ label: `${item.prodName}（${item.prodCode}）`, value: item.id })),
)

function openPreview(row: DocTemplateVO) {
  previewTemplateId.value = row.id
  previewProductId.value = null
  previewContent.value = null
  previewVisible.value = true
}

async function loadPreview() {
  if (previewTemplateId.value === null) return
  previewLoading.value = true
  try {
    previewContent.value = await docTemplateApi.preview(
      previewTemplateId.value,
      previewProductId.value === null ? undefined : String(previewProductId.value),
    )
  } finally {
    previewLoading.value = false
  }
}

/* ==================== 下载正文 ==================== */
const downloadVisible = ref(false)
const downloadLoading = ref(false)
const downloadContent = ref<DocTemplateContentVO | null>(null)

async function openDownload(row: DocTemplateVO) {
  downloadContent.value = null
  downloadVisible.value = true
  downloadLoading.value = true
  try {
    downloadContent.value = await docTemplateApi.download(row.id)
  } finally {
    downloadLoading.value = false
  }
}

async function copyContent() {
  if (!downloadContent.value) return
  try {
    await navigator.clipboard.writeText(downloadContent.value.content)
    message.success('模板正文已复制')
  } catch {
    message.error('复制失败，请手动选择正文复制')
  }
}

function saveAsText() {
  if (!downloadContent.value) return
  const blob = new Blob([downloadContent.value.content], { type: 'text/plain;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = downloadContent.value.fileName
  link.click()
  URL.revokeObjectURL(url)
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
  const [typePage, productPage] = await Promise.all([
    typeApi.page({ pageNum: 1, pageSize: 200 }),
    ledgerApi.page({ pageNum: 1, pageSize: 200 }),
  ])
  prodTypes.value = typePage.records
  products.value = productPage.records
  await load()
})
</script>

<template>
  <StandardListPage
    title="文档模板管理"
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
        <span class="yd-field__label">关键字</span>
        <input v-model="query.keyword" class="yd-control" placeholder="模板编码 / 名称模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">模板类型</span>
        <YdSelect v-model="query.templateType" :options="DOC_TEMPLATE_TYPE_OPTIONS" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">产品类型</span>
        <YdSelect v-model="query.prodTypeId" :options="prodTypeOptions" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdAddButton v-permission="'PRODUCT_DOC_TEMPLATE_CREATE'" text="上传模板" @click="openCreate" />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>模板</th>
            <th>模板类型</th>
            <th>产品类型</th>
            <th>取数逻辑</th>
            <th>占位符映射</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>
              <div class="yd-tpl__name">{{ row.templateName }}</div>
              <div class="yd-tpl__sub">{{ row.templateCode }}</div>
            </td>
            <td>{{ DOC_TEMPLATE_TYPE_OPTIONS.find((item) => item.value === row.templateType)?.label ?? row.templateType }}</td>
            <td>{{ prodTypeText(row.prodTypeId) }}</td>
            <td>
              <span v-if="row.scriptName">{{ row.scriptName }}</span>
              <span v-else class="yd-tpl__muted">未配置</span>
              <YdTag v-if="row.logicOverridden" text="代码覆盖" type="warning" size="small" />
            </td>
            <td>
              <YdTag
                :text="mappedText(row)"
                :type="(row.unmappedCount ?? 0) > 0 ? 'warning' : 'success'"
              />
            </td>
            <td>
              <YdTag :text="statusText(row.status)" :type="row.status === 'ENABLED' ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.updateTime) }}</td>
            <td class="yd-tpl__row-actions">
              <YdTooltip content="配置取数逻辑与必需入参">
                <button
                  v-permission="'PRODUCT_DOC_TEMPLATE_MAPPING'"
                  type="button"
                  class="yd-btn yd-btn--sm is-icon-only"
                  aria-label="配置取数逻辑"
                  @click="openLogic(row)"
                >
                  <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                    <path
                      d="M2.5 4.5h11M2.5 8h11M2.5 11.5h11"
                      stroke="currentColor"
                      stroke-width="1.3"
                      stroke-linecap="round"
                    />
                    <circle cx="6" cy="4.5" r="1.6" fill="currentColor" />
                    <circle cx="10.5" cy="8" r="1.6" fill="currentColor" />
                    <circle cx="5" cy="11.5" r="1.6" fill="currentColor" />
                  </svg>
                </button>
              </YdTooltip>
              <YdTooltip content="建立结果字段与占位符映射">
                <button
                  v-permission="'PRODUCT_DOC_TEMPLATE_MAPPING'"
                  type="button"
                  class="yd-btn yd-btn--sm is-icon-only"
                  aria-label="占位符映射"
                  @click="openMapping(row)"
                >
                  <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                    <path
                      d="M6.2 9.8L9.8 6.2M6.8 4.2l1-1a2.7 2.7 0 013.8 3.8l-1 1M9.2 11.8l-1 1a2.7 2.7 0 01-3.8-3.8l1-1"
                      stroke="currentColor"
                      stroke-width="1.3"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    />
                  </svg>
                </button>
              </YdTooltip>
              <YdTooltip content="修改模板信息或替换模板文件">
                <button
                  v-permission="'PRODUCT_DOC_TEMPLATE_UPDATE'"
                  type="button"
                  class="yd-btn yd-btn--sm is-icon-only"
                  aria-label="修改模板"
                  @click="openEdit(row)"
                >
                  <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                    <path
                      d="M3 13l.7-3.3 7-7a1.6 1.6 0 012.3 0l.3.3a1.6 1.6 0 010 2.3l-7 7L3 13z"
                      stroke="currentColor"
                      stroke-width="1.3"
                      stroke-linejoin="round"
                    />
                  </svg>
                </button>
              </YdTooltip>
              <YdTooltip v-if="row.status === 'ENABLED'" content="停用模板">
                <button
                  v-permission="'PRODUCT_DOC_TEMPLATE_DISABLE'"
                  type="button"
                  class="yd-btn yd-btn--sm is-icon-only"
                  aria-label="停用模板"
                  @click="disable(row)"
                >
                  <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                    <circle cx="8" cy="8" r="5.5" stroke="currentColor" stroke-width="1.3" />
                    <path d="M6.4 6.4v3.2M9.6 6.4v3.2" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
                  </svg>
                </button>
              </YdTooltip>
              <YdTooltip
                v-else
                :content="(row.unmappedCount ?? 0) > 0 ? '占位符未全部映射，不可启用' : '启用模板'"
              >
                <button
                  v-permission="'PRODUCT_DOC_TEMPLATE_ENABLE'"
                  type="button"
                  class="yd-btn yd-btn--sm is-icon-only"
                  :disabled="(row.unmappedCount ?? 0) > 0"
                  aria-label="启用模板"
                  @click="enable(row)"
                >
                  <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                    <path
                      d="M3.2 8.4l3 3 6.6-6.8"
                      stroke="currentColor"
                      stroke-width="1.5"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    />
                  </svg>
                </button>
              </YdTooltip>
              <YdTooltip content="按产品取数预览渲染结果">
                <button
                  v-permission="'PRODUCT_DOC_TEMPLATE_PREVIEW'"
                  type="button"
                  class="yd-btn yd-btn--sm is-icon-only"
                  aria-label="预览模板"
                  @click="openPreview(row)"
                >
                  <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                    <path
                      d="M1.5 8S4 3.8 8 3.8 14.5 8 14.5 8 12 12.2 8 12.2 1.5 8 1.5 8z"
                      stroke="currentColor"
                      stroke-width="1.3"
                      stroke-linejoin="round"
                    />
                    <circle cx="8" cy="8" r="1.8" stroke="currentColor" stroke-width="1.3" />
                  </svg>
                </button>
              </YdTooltip>
              <YdTooltip content="下载模板正文">
                <button
                  v-permission="'PRODUCT_DOC_TEMPLATE_DOWNLOAD'"
                  type="button"
                  class="yd-btn yd-btn--sm is-icon-only"
                  aria-label="下载模板"
                  @click="openDownload(row)"
                >
                  <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                    <path
                      d="M8 3v8M5 8l3 3 3-3M3 13h10"
                      stroke="currentColor"
                      stroke-width="1.3"
                      stroke-linecap="round"
                      stroke-linejoin="round"
                    />
                  </svg>
                </button>
              </YdTooltip>
              <YdTooltip content="删除模板（被附件类型引用时不可删除）">
                <button
                  v-permission="'PRODUCT_DOC_TEMPLATE_DELETE'"
                  type="button"
                  class="yd-btn yd-btn--sm yd-btn--danger is-icon-only"
                  aria-label="删除模板"
                  @click="remove(row)"
                >
                  <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                    <path
                      d="M3 4h10M6 4V2.8h4V4M4.6 4l.6 9h5.6l.6-9M6.6 6.6v4.2M9.4 6.6v4.2"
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
          <tr v-if="rows.length === 0">
            <td colspan="8" class="yd-tpl__empty">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog
    v-model:visible="templateVisible"
    :title="editingId === null ? '上传模板' : '修改模板'"
    :width="720"
    :show-footer="false"
  >
    <StandardFormPage
      ref="formRef"
      :groups="templateGroups"
      :rules="templateRules"
      :submitting="submitting"
      :show-draft="false"
      :show-cancel="true"
      :submit-text="editingId === null ? '上传' : '保存'"
      @submit="handleTemplateSubmit"
      @cancel="templateVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">模板编码<span class="yd-field__required">*</span></span>
            <input
              v-model="templateForm.templateCode"
              class="yd-control"
              :disabled="editingId !== null"
              placeholder="模块内唯一"
            />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">模板名称<span class="yd-field__required">*</span></span>
            <input v-model="templateForm.templateName" class="yd-control" placeholder="请输入模板名称" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">模板类型<span class="yd-field__required">*</span></span>
            <YdSelect
              v-model="templateForm.templateType"
              :options="DOC_TEMPLATE_TYPE_OPTIONS"
              :disabled="editingId !== null"
              placeholder="请选择模板类型"
              @change="handleTemplateTypeChange"
            />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">产品类型</span>
            <YdSelect
              v-model="templateForm.prodTypeId"
              :options="prodTypeOptions"
              clearable
              placeholder="不限产品类型（动态取数需指定才能解析结果字段）"
            />
          </label>
          <label class="yd-field yd-tpl__wide">
            <span class="yd-field__label">模板文件</span>
            <input
              type="file"
              class="yd-control"
              :accept="fileAccept"
              :disabled="submitting"
              @change="handleFileChange"
            />
            <span class="yd-field__desc">
              {{
                editingId === null
                  ? '可生成模板的文件正文由系统解析后自动识别占位符，无需手工填写正文'
                  : '选择新文件即替换模板文件并重新识别占位符；不选则仅修改模板信息'
              }}
            </span>
          </label>
          <label v-if="isGeneratable" class="yd-field yd-tpl__wide">
            <span class="yd-field__label">识别到的占位符</span>
            <div v-if="templateForm.content" class="yd-tpl__tags">
              <YdTag v-for="code in detectedPlaceholders" :key="code" :text="code" type="info" size="small" />
              <span v-if="detectedPlaceholders.length === 0" class="yd-tpl__muted">
                未识别到占位符，模板正文使用 ${code} 形式声明占位符
              </span>
            </div>
            <span v-else class="yd-tpl__muted">选择模板文件后自动识别</span>
          </label>
          <label class="yd-field yd-tpl__wide">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="templateForm.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdDialog
    v-model:visible="logicVisible"
    title="取数逻辑配置"
    :width="860"
    :loading="logicSaving"
    confirm-text="保存取数逻辑"
    @confirm="handleSaveLogic"
  >
    <p class="yd-tpl__hint">
      模板：{{ logicTemplate?.templateName ?? '—' }}（{{ logicTemplate?.templateCode ?? '—' }}）。
      取数逻辑只能选择已注册脚本，入参为该逻辑生成文件时的必需参数。
    </p>
    <div v-if="logicLoading" class="yd-tpl__hint">加载中…</div>
    <div v-else class="yd-form-grid">
      <label class="yd-field">
        <span class="yd-field__label">取数逻辑<span class="yd-field__required">*</span></span>
        <YdSelect
          v-model="logicScriptCode"
          :options="scriptOptions"
          placeholder="请选择已注册的取数逻辑"
          @change="handleScriptChange"
        />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">可提供的结果字段</span>
        <div class="yd-tpl__tags">
          <YdTag v-for="field in resultFields" :key="field" :text="field" size="small" />
          <span v-if="resultFields.length === 0" class="yd-tpl__muted">
            选择取数逻辑后由系统解析结果字段
          </span>
        </div>
      </label>
    </div>
    <table v-if="!logicLoading" class="yd-table yd-tpl__param-table">
      <thead>
        <tr>
          <th>必需入参</th>
          <th>取值方式</th>
          <th>取值</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in logicParams" :key="item.paramCode">
          <td>{{ item.paramCode }}</td>
          <td class="yd-tpl__col-select">
            <YdSelect
              v-model="item.valueSource"
              :options="DOC_PARAM_SOURCE_OPTIONS"
              placeholder="请选择取值方式"
              @change="handleParamSourceChange(item, $event)"
            />
          </td>
          <td>
            <input
              v-if="item.valueSource === 'CONSTANT'"
              v-model="item.constValue"
              class="yd-control yd-control--sm"
              placeholder="请输入固定值"
            />
            <input
              v-else
              v-model="item.fieldCode"
              class="yd-control yd-control--sm"
              placeholder="产品字段编码，如 productId、prodCode"
            />
          </td>
        </tr>
        <tr v-if="logicParams.length === 0">
          <td colspan="3" class="yd-tpl__empty">选择取数逻辑后展示其必需入参</td>
        </tr>
      </tbody>
    </table>
    <p v-if="logicTemplate?.logicOverridden" class="yd-tpl__hint">
      该模板取数逻辑已被代码覆盖，此处配置仅作为默认取值逻辑，实际生成以代码逻辑为准。
    </p>
  </YdDialog>

  <YdDialog
    v-model:visible="mappingVisible"
    title="结果字段与占位符映射"
    :width="820"
    :loading="mappingSaving"
    confirm-text="保存映射"
    @confirm="handleSaveMappings"
  >
    <p class="yd-tpl__hint">
      模板：{{ mappingTemplate?.templateName ?? '—' }}（{{ mappingTemplate?.templateCode ?? '—' }}）；
      占位符共 {{ mappingDrafts.length }} 项，未映射 {{ mappingIncomplete }} 项。占位符全部映射后方可启用。
    </p>
    <p v-if="resultFieldOptions.length === 0" class="yd-tpl__hint">
      当前取数逻辑未解析出结果字段，请先配置取数逻辑与所属产品类型。
    </p>
    <div v-if="mappingLoading" class="yd-tpl__hint">加载中…</div>
    <table v-else class="yd-table">
      <thead>
        <tr>
          <th>占位符</th>
          <th>结果字段</th>
          <th>映射状态</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in mappingDrafts" :key="item.placeholderCode">
          <td>{{ placeholderText(item.placeholderCode) }}</td>
          <td class="yd-tpl__col-select">
            <YdSelect
              v-model="item.fieldCode"
              :options="resultFieldOptions"
              placeholder="请选择取数逻辑结果字段"
            />
          </td>
          <td>
            <YdTag
              :text="item.fieldCode === null || String(item.fieldCode) === '' ? '未映射' : '已映射'"
              :type="item.fieldCode === null || String(item.fieldCode) === '' ? 'warning' : 'success'"
            />
          </td>
        </tr>
        <tr v-if="mappingDrafts.length === 0">
          <td colspan="3" class="yd-tpl__empty">未识别到占位符</td>
        </tr>
      </tbody>
    </table>
  </YdDialog>

  <YdDialog v-model:visible="previewVisible" title="模板预览" :width="780" :show-footer="false">
    <div class="yd-form-grid yd-tpl__preview-bar">
      <label class="yd-field">
        <span class="yd-field__label">产品</span>
        <YdSelect
          v-model="previewProductId"
          :options="productOptions"
          clearable
          placeholder="不选则仅展示原始正文"
        />
      </label>
      <div class="yd-tpl__preview-actions">
        <button type="button" class="yd-btn yd-btn--primary" :disabled="previewLoading" @click="loadPreview">
          {{ previewLoading ? '预览中…' : '生成预览' }}
        </button>
      </div>
    </div>
    <div v-if="previewContent" class="yd-tpl__content">
      <p class="yd-tpl__hint">文件名：{{ previewContent.fileName }}</p>
      <textarea class="yd-control yd-tpl__content-box" readonly :value="previewContent.content"></textarea>
      <div
        v-if="previewContent.unresolvedPlaceholders && previewContent.unresolvedPlaceholders.length > 0"
        class="yd-tpl__content"
      >
        <p class="yd-tpl__hint">未能取数的占位符：</p>
        <div class="yd-tpl__tags">
          <YdTag v-for="code in previewContent.unresolvedPlaceholders" :key="code" :text="code" type="warning" />
        </div>
      </div>
    </div>
    <p v-else class="yd-tpl__hint">选择产品后生成预览，可查看按取数逻辑渲染的结果。</p>
  </YdDialog>

  <YdDialog v-model:visible="downloadVisible" title="模板正文" :width="780" :show-footer="false">
    <div v-if="downloadLoading" class="yd-tpl__hint">加载中…</div>
    <div v-else-if="downloadContent" class="yd-tpl__content">
      <p class="yd-tpl__hint">文件名：{{ downloadContent.fileName }}</p>
      <textarea class="yd-control yd-tpl__content-box" readonly :value="downloadContent.content"></textarea>
      <div class="yd-tpl__preview-actions">
        <button type="button" class="yd-btn" @click="copyContent">复制正文</button>
        <button type="button" class="yd-btn yd-btn--primary" @click="saveAsText">保存为文本文件</button>
      </div>
    </div>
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
.yd-tpl__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
}

.yd-tpl__name {
  font-weight: 500;
}

.yd-tpl__sub,
.yd-tpl__muted,
.yd-tpl__empty,
.yd-tpl__hint {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-tpl__empty {
  padding: 24px 0;
  text-align: center;
}

.yd-tpl__wide {
  grid-column: 1 / -1;
}

.yd-tpl__col-select {
  min-width: 220px;
}

.yd-tpl__param-table {
  margin-top: 12px;
}

.yd-tpl__preview-bar {
  align-items: end;
  margin-bottom: 12px;
}

.yd-tpl__preview-actions {
  display: flex;
  gap: 8px;
}

.yd-tpl__content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.yd-tpl__content-box {
  height: 300px;
  padding: 8px;
  font-family: monospace;
  font-size: 12px;
  resize: vertical;
}

.yd-tpl__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
</style>
