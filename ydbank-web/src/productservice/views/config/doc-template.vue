<script setup lang="ts">
/**
 * 文档模板管理（《产品中心》11.6、R-029、R-030）。
 *
 * 页面职责：
 * 1. 模板分页查询与维护：模板编码、名称、类型、产品类型、取数脚本、脚本参数、正文、备注；
 * 2. 模板文件直传对象存储（预签名 → PUT → 登记元信息），占位符由后端扫描后回显；
 * 3. 占位符必须全部完成映射后方可启用，未映射项在前端禁用启用按钮并提示；
 * 4. 预览可指定产品，下载展示模板原始正文并提供复制 / 另存为文本文件。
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
import {
  DOC_TEMPLATE_TYPE_OPTIONS,
  PLACEHOLDER_SOURCE_OPTIONS,
} from '@/productservice/constant/product'
import { platformFileApi } from '@/common/api/file'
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
const total = ref(0)
const prodTypes = ref<ProdTypeVO[]>([])
const scripts = ref<DocScriptVO[]>([])

const prodTypeOptions = computed<SelectOption[]>(() =>
  prodTypes.value.map((item) => ({ label: `${item.prodTypeName}（${item.prodTypeCode}）`, value: item.id })),
)

const scriptOptions = computed<SelectOption[]>(() =>
  scripts.value.map((item) => ({ label: `${item.scriptName}（${item.scriptCode}）`, value: item.scriptCode })),
)

/** 产品类型 ID → 名称；模板视图仅返回 ID，名称取已加载的产品类型清单 */
function prodTypeText(prodTypeId: number | null): string {
  if (prodTypeId === null) return '—'
  return prodTypeOptions.value.find((option) => Number(option.value) === prodTypeId)?.label ?? String(prodTypeId)
}

async function load() {
  loading.value = true
  try {
    const page = await docTemplateApi.page({
      keyword: query.keyword || undefined,
      templateType: query.templateType === null ? undefined : String(query.templateType),
      prodTypeId: query.prodTypeId === null ? undefined : Number(query.prodTypeId),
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
const editingId = ref<number | null>(null)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)
const templateFile = ref<File | null>(null)

const templateForm = reactive({
  templateCode: '',
  templateName: '',
  templateType: null as SelectValue | null,
  prodTypeId: null as SelectValue | null,
  scriptCode: null as SelectValue | null,
  scriptParams: '',
  content: '',
  remark: '',
})

const templateGroups = [{ key: 'base', title: '模板信息', description: '模板文件直传对象存储，占位符由后端扫描' }]

const templateRules: FormRules = {
  templateCode: [{ required: true, message: '请输入模板编码' }],
  templateName: [{ required: true, message: '请输入模板名称' }],
  templateType: [{ required: true, message: '请选择模板类型' }],
}

function openCreate() {
  editingId.value = null
  templateFile.value = null
  templateForm.templateCode = ''
  templateForm.templateName = ''
  templateForm.templateType = 'GENERATABLE'
  templateForm.prodTypeId = null
  templateForm.scriptCode = null
  templateForm.scriptParams = ''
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
  templateForm.scriptCode = row.scriptCode
  templateForm.scriptParams = row.scriptParams ?? ''
  templateForm.content = ''
  templateForm.remark = row.remark ?? ''
  templateVisible.value = true
}

function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  templateFile.value = input.files?.[0] ?? null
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
      await docTemplateApi.update(editingId.value, {
        templateName: templateForm.templateName,
        prodTypeId: templateForm.prodTypeId === null ? null : Number(templateForm.prodTypeId),
        scriptCode: templateForm.scriptCode === null ? undefined : String(templateForm.scriptCode),
        scriptParams: templateForm.scriptParams || undefined,
        content: templateForm.content || undefined,
        remark: templateForm.remark || undefined,
      })
      message.success('模板已修改')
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
      prodTypeId: templateForm.prodTypeId === null ? null : Number(templateForm.prodTypeId),
      fileName: file.name,
      storageBucket: presign.bucket,
      storagePath: presign.objectName,
      sizeBytes: file.size,
      mimeType: file.type || undefined,
      content: templateForm.content || undefined,
      scriptCode: templateForm.scriptCode === null ? undefined : String(templateForm.scriptCode),
      scriptParams: templateForm.scriptParams || undefined,
      remark: templateForm.remark || undefined,
    })
    message.success('模板已上传，请完成占位符映射后启用')
    templateVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

/* ==================== 占位符映射 ==================== */
interface PlaceholderDraft {
  placeholderCode: string
  placeholderName: string | null
  sourceType: SelectValue | null
  fieldCode: string
  defaultValue: string
  mappedFlag: number
  sortNo: number
}

const mappingVisible = ref(false)
const mappingLoading = ref(false)
const mappingSaving = ref(false)
const mappingTemplate = ref<DocTemplateVO | null>(null)
const drafts = ref<PlaceholderDraft[]>([])

async function openMapping(row: DocTemplateVO) {
  mappingTemplate.value = row
  drafts.value = []
  mappingVisible.value = true
  mappingLoading.value = true
  try {
    const detail = await docTemplateApi.detail(row.id)
    mappingTemplate.value = detail
    drafts.value = (detail.placeholders ?? []).map((item) => ({
      placeholderCode: item.placeholderCode,
      placeholderName: item.placeholderName,
      sourceType: item.sourceType,
      fieldCode: item.fieldCode ?? '',
      defaultValue: item.defaultValue ?? '',
      mappedFlag: item.mappedFlag,
      sortNo: item.sortNo,
    }))
  } finally {
    mappingLoading.value = false
  }
}

async function handleSaveMappings() {
  if (!mappingTemplate.value) return
  mappingSaving.value = true
  try {
    const mappings: DocPlaceholderMap[] = drafts.value.map((item) => ({
      placeholderCode: item.placeholderCode,
      sourceType: String(item.sourceType),
      fieldCode: item.fieldCode || undefined,
      defaultValue: item.defaultValue || undefined,
    }))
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
  if (row.unmappedCount !== null && row.unmappedCount > 0) {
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
const previewTemplateId = ref<number | null>(null)
const previewProductId = ref<number | null>(null)
const previewContent = ref<DocTemplateContentVO | null>(null)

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
      previewProductId.value === null ? undefined : previewProductId.value,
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
  const [typePage, scriptList] = await Promise.all([
    typeApi.page({ pageNum: 1, pageSize: 200 }),
    docTemplateApi.scripts(),
  ])
  prodTypes.value = typePage.records
  scripts.value = scriptList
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
            <th>模板编码</th>
            <th>模板名称</th>
            <th>模板类型</th>
            <th>产品类型</th>
            <th>取数脚本</th>
            <th>占位符</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.templateCode }}</td>
            <td>{{ row.templateName }}</td>
            <td>{{ DOC_TEMPLATE_TYPE_OPTIONS.find((item) => item.value === row.templateType)?.label ?? row.templateType }}</td>
            <td>{{ prodTypeText(row.prodTypeId) }}</td>
            <td>{{ row.scriptName ?? '—' }}</td>
            <td>
              <YdTag
                :text="`未映射 ${row.unmappedCount ?? 0}`"
                :type="row.unmappedCount && row.unmappedCount > 0 ? 'warning' : 'success'"
              />
            </td>
            <td>
              <YdTag :text="statusText(row.status)" :type="row.status === 'ENABLED' ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.updateTime) }}</td>
            <td class="yd-tpl__row-actions">
              <button
                v-permission="'PRODUCT_DOC_TEMPLATE_MAPPING'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openMapping(row)"
              >
                占位符映射
              </button>
              <button
                v-permission="'PRODUCT_DOC_TEMPLATE_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openEdit(row)"
              >
                修改
              </button>
              <button
                v-if="row.status === 'ENABLED'"
                v-permission="'PRODUCT_DOC_TEMPLATE_DISABLE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="disable(row)"
              >
                停用
              </button>
              <button
                v-else
                v-permission="'PRODUCT_DOC_TEMPLATE_ENABLE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                :disabled="Boolean(row.unmappedCount && row.unmappedCount > 0)"
                :title="row.unmappedCount && row.unmappedCount > 0 ? '存在未映射占位符，不可启用' : ''"
                @click="enable(row)"
              >
                启用
              </button>
              <button
                v-permission="'PRODUCT_DOC_TEMPLATE_PREVIEW'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openPreview(row)"
              >
                预览
              </button>
              <button
                v-permission="'PRODUCT_DOC_TEMPLATE_DOWNLOAD'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openDownload(row)"
              >
                下载
              </button>
              <button
                v-permission="'PRODUCT_DOC_TEMPLATE_DELETE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="remove(row)"
              >
                删除
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="9" class="yd-tpl__empty">暂无数据</td>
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
            />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">产品类型</span>
            <YdSelect v-model="templateForm.prodTypeId" :options="prodTypeOptions" clearable placeholder="不限产品类型" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">取数脚本</span>
            <YdSelect v-model="templateForm.scriptCode" :options="scriptOptions" clearable placeholder="可生成模板需选择取数脚本" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">脚本参数</span>
            <input v-model="templateForm.scriptParams" class="yd-control" placeholder="JSON 格式，如 {&quot;rateType&quot;:&quot;EXEC&quot;}" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">模板文件</span>
            <input
              type="file"
              class="yd-control"
              :disabled="editingId !== null || submitting"
              @change="handleFileChange"
            />
            <span class="yd-field__desc">
              {{ editingId === null ? '文件将直传对象存储，提交后由后端扫描占位符' : '模板文件不支持替换，如需更换请重新上传模板' }}
            </span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="templateForm.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
          <label class="yd-field yd-tpl__wide">
            <span class="yd-field__label">模板正文</span>
            <YdTextarea
              v-model="templateForm.content"
              :rows="6"
              placeholder="可选：粘贴模板正文，占位符使用 ${code} 形式"
            />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdDialog
    v-model:visible="mappingVisible"
    title="占位符扫描结果与映射"
    :width="980"
    :loading="mappingSaving"
    confirm-text="保存映射"
    @confirm="handleSaveMappings"
  >
    <p class="yd-tpl__hint">
      模板：{{ mappingTemplate?.templateName ?? '—' }}（{{ mappingTemplate?.templateCode ?? '—' }}）；
      未映射 {{ mappingTemplate?.unmappedCount ?? 0 }} 项。占位符全部映射后方可启用模板。
    </p>
    <div v-if="mappingLoading" class="yd-tpl__hint">加载中…</div>
    <table v-else class="yd-table">
      <thead>
        <tr>
          <th>占位符</th>
          <th>来源类型</th>
          <th>字段编码</th>
          <th>常量值</th>
          <th>映射状态</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in drafts" :key="item.placeholderCode">
          <td>
            {{ item.placeholderCode }}
            <span v-if="item.placeholderName" class="yd-tpl__hint">（{{ item.placeholderName }}）</span>
          </td>
          <td class="yd-tpl__col-select">
            <YdSelect v-model="item.sourceType" :options="PLACEHOLDER_SOURCE_OPTIONS" placeholder="请选择来源" />
          </td>
          <td>
            <input
              v-model="item.fieldCode"
              class="yd-control yd-control--sm"
              :disabled="item.sourceType === 'CONSTANT'"
              placeholder="脚本字段 / 产品字段编码"
            />
          </td>
          <td>
            <input
              v-model="item.defaultValue"
              class="yd-control yd-control--sm"
              :disabled="item.sourceType !== 'CONSTANT'"
              placeholder="常量值"
            />
          </td>
          <td>
            <YdTag :text="item.mappedFlag === 1 ? '已映射' : '未映射'" :type="item.mappedFlag === 1 ? 'success' : 'warning'" />
          </td>
        </tr>
        <tr v-if="drafts.length === 0">
          <td colspan="5" class="yd-tpl__empty">未扫描到占位符</td>
        </tr>
      </tbody>
    </table>
  </YdDialog>

  <YdDialog v-model:visible="previewVisible" title="模板预览" :width="780" :show-footer="false">
    <div class="yd-form-grid yd-tpl__preview-bar">
      <label class="yd-field">
        <span class="yd-field__label">产品 ID（可选）</span>
        <YdNumberInput v-model="previewProductId" :min="1" placeholder="指定产品以取真实数据" />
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
      <div v-if="previewContent.unmappedPlaceholders && previewContent.unmappedPlaceholders.length > 0" class="yd-tpl__content">
        <p class="yd-tpl__hint">未映射占位符：</p>
        <div class="yd-tpl__tags">
          <YdTag v-for="code in previewContent.unmappedPlaceholders" :key="code" :text="code" type="warning" />
        </div>
      </div>
    </div>
    <p v-else class="yd-tpl__hint">选择产品后生成预览，可查看模板渲染结果。</p>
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
  min-width: 160px;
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
