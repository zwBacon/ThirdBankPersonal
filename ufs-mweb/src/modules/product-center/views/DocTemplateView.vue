<script setup lang="ts">
// 文档模板管理（产品说明书 + 九大附件模板）
// 列表分页走 useTable；文档类型选项来自 docTemplateApi.types()，业务条线/产品类型走后端字典。
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import { docTemplateApi } from '@/modules/product-center/api/doc-template'
import type {
  DocTemplate,
  DocTemplatePageQuery,
  DocTemplateSaveReq,
  DocTemplateStatus,
} from '@/modules/product-center/types/doc-template'
import type { DictItem } from '@/modules/product-center/types/dict'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import { formatDateTime } from '@/utils/format'
import { DICT_KEYS, ROUTE_NAMES } from '@/utils/constants'

/** 文档模板状态为技术枚举（后端暂无对应字典），此处仅做枚举值的短说明，不伪造业务状态 */
const STATUS_OPTIONS: Array<{ value: DocTemplateStatus; label: string }> = [
  { value: 'DRAFT', label: '草稿' },
  { value: 'PUBLISHED', label: '已发布' },
  { value: 'DEPRECATED', label: '已停用' },
]

const router = useRouter()
const { success: toastSuccess, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()

const businessLineDict = useDict(DICT_KEYS.BUSINESS_LINE)
const docTypeDict = useDict(DICT_KEYS.DOC_TYPE)

/* ==================== 分页列表 ==================== */
const { rows, total, pageNum, pageSize, loading, error, query, load, search, reset } =
  useTable<DocTemplate, DocTemplatePageQuery>({
    initialQuery: {
      keyword: '',
      docType: '',
      businessLine: '',
      status: '',
    },
    fetcher: (q) => docTemplateApi.page(q),
  })

/** useTable 的 rows 声明为 { value: T[] }，这里收敛为数组，保证 DataTable 泛型与插槽行类型推导正确 */
const tableRows = computed<DocTemplate[]>(() => rows.value)

function onSearch() {
  search()
}

function onReset() {
  reset()
}

/* ==================== 文档类型（后端返回） ==================== */
const docTypes = ref<DictItem[]>([])

async function loadDocTypes() {
  try {
    const res = await docTemplateApi.types()
    docTypes.value = res.data ?? []
  } catch {
    docTypes.value = []
  }
}

/* ==================== 状态展示 ==================== */
function statusLabel(status: DocTemplateStatus): string {
  return STATUS_OPTIONS.find((opt) => opt.value === status)?.label ?? status
}

function statusTheme(status: DocTemplateStatus): StatusTheme {
  if (status === 'PUBLISHED') return 'success'
  if (status === 'DRAFT') return 'warning'
  return 'default'
}

/* ==================== 表格列 ==================== */
const columns: Column[] = [
  { key: 'templateCode', title: '模板编码', width: 140 },
  { key: 'templateName', title: '模板名称' },
  { key: 'docType', title: '文档类型', width: 150, slot: true },
  { key: 'templateVersion', title: '版本', width: 80 },
  { key: 'businessLine', title: '业务条线', width: 130, slot: true },
  { key: 'status', title: '状态', width: 90, slot: true },
  { key: 'publishedAt', title: '发布时间', width: 160, slot: true },
  { key: 'actions', title: '操作', width: 220, slot: true },
]

/* ==================== 弹窗表单 ==================== */
const showModal = ref(false)
const editingId = ref('')

const form = reactive<{
  templateCode: string
  templateName: string
  docType: string
  businessLine: string
  productType: string
  content: string
  variableMapping: string
}>({
  templateCode: '',
  templateName: '',
  docType: '',
  businessLine: '',
  productType: '',
  content: '',
  variableMapping: '',
})

const docTypeMissing = computed(
  () => !!form.docType && !docTypes.value.some((item) => item.value === form.docType),
)

function openCreate() {
  editingId.value = ''
  Object.assign(form, {
    templateCode: '',
    templateName: '',
    docType: '',
    businessLine: '',
    productType: '',
    content: '',
    variableMapping: '',
  })
  showModal.value = true
}

async function openEdit(row: DocTemplate) {
  try {
    const res = await docTemplateApi.detail(row.id)
    const d = res.data
    editingId.value = d.id
    Object.assign(form, {
      templateCode: d.templateCode,
      templateName: d.templateName,
      docType: d.docType,
      businessLine: d.businessLine,
      productType: d.productType || '',
      content: d.content || '',
      variableMapping: d.variableMapping || '',
    })
    showModal.value = true
  } catch (e) {
    toastError((e as Error).message || '加载模板详情失败')
  }
}

async function handleSave() {
  const templateCode = form.templateCode.trim()
  const templateName = form.templateName.trim()
  if (!templateCode || !templateName || !form.docType || !form.businessLine) {
    toastError('请填写模板编码、名称并选择文档类型、业务条线')
    return
  }
  if (form.variableMapping.trim()) {
    try {
      JSON.parse(form.variableMapping)
    } catch {
      toastError('变量映射必须是合法的 JSON')
      return
    }
  }
  await withSubmit(async () => {
    const req: DocTemplateSaveReq = {
      templateCode,
      templateName,
      docType: form.docType,
      content: form.content,
      businessLine: form.businessLine,
      productType: form.productType || undefined,
      variableMapping: form.variableMapping.trim() || undefined,
    }
    if (editingId.value) {
      await docTemplateApi.update(editingId.value, req)
      toastSuccess('模板更新成功')
    } else {
      await docTemplateApi.create(req)
      toastSuccess('模板创建成功')
    }
    showModal.value = false
    load()
  })
}

async function handleDelete(row: DocTemplate) {
  if (!window.confirm(`确认删除模板「${row.templateName}」？`)) return
  await withSubmit(async () => {
    await docTemplateApi.remove(row.id)
    toastSuccess('删除成功')
    load()
  })
}

async function handlePublish(row: DocTemplate) {
  if (!window.confirm(`确认发布模板「${row.templateName}」？`)) return
  await withSubmit(async () => {
    await docTemplateApi.publish(row.id)
    toastSuccess('发布成功')
    load()
  })
}

async function handleDeprecate(row: DocTemplate) {
  if (!window.confirm(`确认停用模板「${row.templateName}」？`)) return
  await withSubmit(async () => {
    await docTemplateApi.deprecate(row.id)
    toastSuccess('停用成功')
    load()
  })
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  void loadDocTypes()
})
</script>

<template>
  <div class="au-page doc-template-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: ROUTE_NAMES.PRODUCT_BOARD })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">文档模板管理</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 个模板</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-primary" type="button" @click="openCreate">新增模板</button>
      </div>
    </header>

    <form class="filter-bar" @submit.prevent="onSearch">
      <div class="filter-bar__field filter-bar__field--grow">
        <input v-model="query.keyword" class="filter-input" type="text" placeholder="搜索模板编码 / 名称"
          autocomplete="off" />
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.docType" :dict-code="DICT_KEYS.DOC_TYPE" placeholder="文档类型" clearable />
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.businessLine" :dict-code="DICT_KEYS.BUSINESS_LINE" placeholder="业务条线" clearable />
      </div>
      <div class="filter-bar__field">
        <select v-model="query.status" class="filter-input filter-select">
          <option value="">全部状态</option>
          <option v-for="opt in STATUS_OPTIONS" :key="opt.value" :value="opt.value">
            {{ opt.value }} · {{ opt.label }}
          </option>
        </select>
      </div>
      <div class="filter-bar__actions">
        <button class="au-btn-primary" type="submit">查询</button>
        <button class="au-btn-ghost" type="button" @click="onReset">重置</button>
      </div>
    </form>

    <div class="table-wrap">
      <DataTable :loading="loading" :error="error" :columns="columns" :data="tableRows" empty-text="暂无文档模板"
        @retry="load">
        <template #cell-docType="{ row }">
          <span class="cell-soft">{{ row.docTypeLabel || docTypeDict.labelOf(row.docType) || '—' }}</span>
        </template>
        <template #cell-businessLine="{ row }">
          <span class="cell-soft">{{ businessLineDict.labelOf(row.businessLine) || '—' }}</span>
        </template>
        <template #cell-status="{ row }">
          <StatusTag :theme="statusTheme(row.status)">{{ statusLabel(row.status) }}</StatusTag>
        </template>
        <template #cell-publishedAt="{ row }">
          <span class="cell-date">{{ formatDateTime(row.publishedAt) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <button class="link-btn" type="button" @click="openEdit(row)">编辑</button>
            <span class="link-sep" />
            <button class="link-btn" type="button" :disabled="row.status !== 'DRAFT'"
              @click="handlePublish(row)">发布</button>
            <span class="link-sep" />
            <button class="link-btn" type="button" :disabled="row.status !== 'PUBLISHED'"
              @click="handleDeprecate(row)">停用</button>
            <span class="link-sep" />
            <button class="link-btn danger" type="button" @click="handleDelete(row)">删除</button>
          </div>
        </template>
      </DataTable>
    </div>

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>

    <Modal v-model:open="showModal" :title="editingId ? '编辑文档模板' : '新增文档模板'" width="760px">
      <div class="form-grid">
        <FormItem label="模板编码" required>
          <input v-model="form.templateCode" class="form-input" placeholder="如 DOC_SPEC_001"
            :disabled="!!editingId" autocomplete="off" />
        </FormItem>
        <FormItem label="模板名称" required>
          <input v-model="form.templateName" class="form-input" placeholder="如 定期存款产品说明书模板"
            autocomplete="off" />
        </FormItem>
        <FormItem label="文档类型" required>
          <select v-model="form.docType" class="form-input">
            <option value="">请选择文档类型</option>
            <option v-if="docTypeMissing" :value="form.docType">{{ form.docType }}</option>
            <option v-for="opt in docTypes" :key="opt.value || opt.code" :value="opt.value">
              {{ opt.label }}
            </option>
          </select>
        </FormItem>
        <FormItem label="业务条线" required>
          <DictSelect v-model="form.businessLine" :dict-code="DICT_KEYS.BUSINESS_LINE" placeholder="请选择业务条线" />
        </FormItem>
        <FormItem label="适用产品类型">
          <DictSelect v-model="form.productType" :dict-code="DICT_KEYS.PRODUCT_TYPE" placeholder="不限" clearable />
        </FormItem>
        <FormItem label="模板内容" class="full" hint="支持 ${variable} 变量占位，渲染时按变量映射替换">
          <textarea v-model="form.content" class="form-input" rows="8"
            placeholder="支持 ${variable} 变量占位，例如：本产品名称为 ${productName}，期限 ${term}。"></textarea>
        </FormItem>
        <FormItem label="变量映射" class="full" hint="JSON 字符串，键为模板变量名，值为数据字段名">
          <textarea v-model="form.variableMapping" class="form-input form-input--mono" rows="5"
            placeholder='例如：{"productName": "productName", "term": "termValue"}'></textarea>
        </FormItem>
      </div>

      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSave">
          {{ submitting ? '保存中…' : '保存' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.doc-template-view {
  padding: 32px 36px 40px;
  max-width: 1400px;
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

.filter-bar__field--grow {
  flex: 1 1 260px;
  min-width: 220px;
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
  box-sizing: border-box;
}

.filter-input::placeholder {
  color: var(--text-tertiary, #a5a1b3);
}

.filter-input:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.filter-select {
  min-width: 180px;
  padding-right: 8px;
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

.link-btn.danger {
  color: #dc2626;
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

/* 弹窗表单 */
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
  border: 1px solid var(--border, #eae7f0);
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  color: var(--text-primary, #23202e);
  font-size: 13px;
  outline: none;
  box-sizing: border-box;
  font-family: inherit;
}

.form-input:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.form-input:disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
}

textarea.form-input {
  height: auto;
  padding: 8px 12px;
  resize: vertical;
  line-height: 1.5;
}

.form-input--mono {
  font-family: 'SFMono-Regular', Consolas, monospace;
  font-size: 12px;
}
</style>
