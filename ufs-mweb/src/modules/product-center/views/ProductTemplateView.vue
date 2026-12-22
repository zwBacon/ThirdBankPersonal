<script setup lang="ts">
// [重写 v2.4.0] 产品模板 · 属性清单式配置
// 属性清单由 TemplateFieldList 统一渲染（自建下拉选字段、详情只读回显、按类型选控件、添加为列表）
// 前端不再维护字段映射表，也不再做本地必填校验
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import { templateApi } from '@/modules/product-center/api/product-center'
import type {
  ProductTemplate,
  ProductTemplateSaveReq,
} from '@/modules/product-center/types/template'
import type { ProductType } from '@/modules/product-center/types/product'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import TemplateFieldList, {
  type TemplateFieldItem,
} from '@/modules/product-center/components/TemplateFieldList.vue'
import { formatDateTime } from '@/utils/format'
import { DICT_KEYS } from '@/utils/constants'
import { useConfirm } from '@/composables/useConfirm'
import TagList from '@/components/TagList.vue'

const { confirm } = useConfirm()

/** 单个标签最大长度（字符） */
const TAG_MAX_LEN = 10
const DICT_CODES = {
  PRODUCT_TYPE: DICT_KEYS.PRODUCT_TYPE,
} as const

const router = useRouter()
const { success: toastSuccess, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()

/* ==================== 列表 ==================== */
const { rows, total, pageNum, pageSize, loading, error, query, load, search, reset } =
  useTable<ProductTemplate, { keyword: string; productType: string }>({
    initialQuery: { keyword: '', productType: '' },
    fetcher: async (q) => {
      const res = await templateApi.page({
        pageNum: q.pageNum,
        pageSize: q.pageSize,
        keyword: q.keyword || undefined,
        productType: q.productType || undefined,
      })
      return res
    },
  })

const typeDict = useDict(DICT_CODES.PRODUCT_TYPE)

/* ==================== 弹窗 ==================== */
const showModal = ref(false)
const editingId = ref('')

/* 弹窗内部状态 */
const formState = reactive<{
  templateCode: string
  templateName: string
  productType: ProductType | ''
  description: string
  tags: string
  version: number
}>({
  templateCode: '',
  templateName: '',
  productType: '',
  description: '',
  tags: '',
  version: 0,
})

/** 模板 ID：新建时为空，由属性清单接口按 productType + stage 取默认清单 */
const currentTemplateId = computed(() => editingId.value || undefined)

/* ==================== 属性清单列表 ==================== */
const fieldItems = ref<TemplateFieldItem[]>([])

/**
 * 解析 templateConfig，兼容多种历史格式：
 *  新格式：{ fields: TemplateFieldItem[], version }
 *  老格式 A：{ defaults: {...}, prefill: {...}, version }  → 合并成列表
 *  老格式 B：{ fields: [{ key, value }] }  → 视为预填值 → 合并成列表
 * 老格式缺元信息（fieldName 等），由 TemplateFieldList 加载清单后 enrich 补全
 */
function parseTemplateConfig(raw?: string): TemplateFieldItem[] {
  if (!raw) return []
  try {
    const parsed = JSON.parse(raw) as Record<string, unknown>

    // 新格式
    const fields = parsed.fields
    if (Array.isArray(fields) && fields.length > 0) {
      const first = fields[0] as Record<string, unknown>
      if (first && 'fieldCode' in first) {
        return (fields as unknown) as TemplateFieldItem[]
      }
    }

    // 老格式 B：fields[{key,value}] → 视为预填值
    if (Array.isArray(fields) && fields.length > 0) {
      const out: TemplateFieldItem[] = []
      for (const f of fields as Array<{ key?: string; value?: unknown }>) {
        if (f?.key) {
          out.push({
            fieldCode: f.key,
            fieldName: '',
            dataType: '',
            common: false,
            required: false,
            defaultValueSource: '',
            defaultValue: undefined,
            prefillValue: f.value,
          })
        }
      }
      return out
    }

    // 老格式 A：defaults / prefill map
    const defaults = (parsed.defaults ?? {}) as Record<string, unknown>
    const prefill = (parsed.prefill ?? {}) as Record<string, unknown>
    const codes = new Set([...Object.keys(defaults), ...Object.keys(prefill)])
    const out: TemplateFieldItem[] = []
    for (const code of codes) {
      out.push({
        fieldCode: code,
        fieldName: '',
        dataType: '',
        common: false,
        required: false,
        defaultValueSource: '',
        defaultValue: defaults[code],
        prefillValue: prefill[code],
      })
    }
    return out
  } catch {
    return []
  }
}

function resetConfig(raw?: string) {
  fieldItems.value = parseTemplateConfig(raw)
}

/* ==================== 打开弹窗 ==================== */
function openCreate() {
  editingId.value = ''
  Object.assign(formState, {
    templateCode: '',
    templateName: '',
    productType: '',
    description: '',
    tags: '',
    version: 0,
  })
  resetConfig()
  showModal.value = true
}

function openEdit(row: ProductTemplate) {
  editingId.value = row.id
  Object.assign(formState, {
    templateCode: row.templateCode,
    templateName: row.templateName,
    productType: row.productType,
    description: row.description || '',
    tags: row.tags || '',
    version: 0,
  })
  resetConfig(row.templateConfig)
  showModal.value = true
}

/* ==================== 保存 ==================== */
async function handleSave() {
  if (!formState.templateCode || !formState.templateName || !formState.productType) {
    toastError('请填写模板编码、名称并选择产品类型')
    return
  }

  // ✅ 标签校验：单个 tag 不超过 TAG_MAX_LEN
  const tagParts = formState.tags
    .split(/[,，]/)
    .map((t) => t.trim())
    .filter(Boolean)
  if (tagParts.some((t) => t.length > TAG_MAX_LEN)) {
    toastError(`每个标签最多 ${TAG_MAX_LEN} 个字符`)
    return
  }

  await withSubmit(async () => {
    const req: ProductTemplateSaveReq = {
      templateCode: formState.templateCode,
      templateName: formState.templateName,
      productType: formState.productType as ProductType,
      description: formState.description || undefined,
      tags: normalizeTags(formState.tags),   // ✅ 规范化后提交
      version: formState.version > 0 ? formState.version : undefined,
    }

    if (fieldItems.value.length) {
      req.templateConfig = JSON.stringify({ fields: fieldItems.value, version: 1 })
    }

    if (editingId.value) {
      await templateApi.update(editingId.value, req)
      toastSuccess('模板更新成功')
    } else {
      await templateApi.create(req)
      toastSuccess('模板创建成功')
    }
    showModal.value = false
    load()
  })
}

/* ==================== 删除 ==================== */
async function handleDelete(row: ProductTemplate) {
  const ok = await confirm({
    title: '删除模板',
    content: `确认删除模板「${row.templateName}」？删除后不可恢复。`,
    type: 'danger',
    confirmText: '删除',
    cancelText: '取消',
  })
  if (!ok) return

  await withSubmit(async () => {
    try {
      await templateApi.remove(row.id)
      toastSuccess('删除成功')
      load()
    } catch (e) {
      toastError((e as Error).message || '删除失败')
    }
  })
}

/* ==================== 查询 ==================== */
function onSearch() {
  search()
}

function onReset() {
  reset()
}

/**
 * 实时规范化标签输入：
 * - 中文逗号 → 英文逗号
 * - 每个 tag 超过 TAG_MAX_LEN 字符截断
 * - 不改动未超长的部分（避免打断正常输入）
 */
function onTagsInput(e: Event) {
  const el = e.target as HTMLInputElement
  const raw = el.value.replace(/，/g, ',')
  const next = raw
    .split(',')
    .map((p) => (p.length > TAG_MAX_LEN ? p.slice(0, TAG_MAX_LEN) : p))
    .join(',')
  if (next !== el.value) el.value = next
  formState.tags = next
}

/** 规范化 tags 字符串（trim + 去空 + 英文逗号），用于提交后端 */
function normalizeTags(raw: string): string | undefined {
  const cleaned = raw
    .split(/[,，]/)
    .map((t) => t.trim())
    .filter(Boolean)
  return cleaned.length ? cleaned.join(',') : undefined
}

/* ==================== 表格列 ==================== */
const columns: Column[] = [
  { key: 'templateCode', title: '模板编码', width: 140 },
  { key: 'templateName', title: '模板名称' },
  { key: 'productType', title: '适用类型', width: 120, slot: true },
  { key: 'tags', title: '标签', width: 220, slot: true },        // ✅ 新增
  { key: 'description', title: '模板说明', width: 180, slot: true }, // ✅ 新增
  { key: 'usageCount', title: '使用次数', width: 90, slot: true },
  { key: 'systemFlag', title: '系统模板', width: 90, slot: true },
  { key: 'createdAt', title: '创建时间', width: 160, slot: true },
  { key: 'actions', title: '操作', width: 180, slot: true },
]

/* ==================== 初始化 ==================== */
onMounted(() => {
  // useTable 自动 load
})
</script>

<template>
  <div class="au-page template-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">产品模板</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 个模板</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-primary" type="button" @click="openCreate">+ 新建模板</button>
      </div>
    </header>

    <form class="filter-bar" @submit.prevent="onSearch">
      <div class="filter-bar__field filter-bar__field--grow">
        <input v-model="query.keyword" class="filter-input" type="text" placeholder="搜索模板编码 / 名称" autocomplete="off" />
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.productType" :dict-code="DICT_CODES.PRODUCT_TYPE" placeholder="产品类型" clearable />
      </div>
      <div class="filter-bar__actions">
        <button class="au-btn-primary" type="submit">查询</button>
        <button class="au-btn-ghost" type="button" @click="onReset">重置</button>
      </div>
    </form>

    <div class="table-wrap">
      <DataTable :loading="loading" :error="error" :columns="columns" :data="rows" empty-text="暂无模板数据" @retry="load">
        <template #cell-productType="{ row }">
          <span class="cell-soft">{{ typeDict.labelOf(row.productType) || row.productType }}</span>
        </template>
        <template #cell-tags="{ row }">
          <TagList :value="row.tags" :max="3" />
        </template>
        <template #cell-description="{ row }">
          <span class="cell-desc" :title="row.description || ''">{{ row.description || '—' }}</span>
        </template>
        <template #cell-usageCount="{ row }">
          <span class="cell-soft">{{ row.usageCount || '0' }}</span>
        </template>
        <template #cell-systemFlag="{ row }">
          <span :class="row.systemFlag === 'TRUE' ? 'tag tag-system' : 'tag'">
            {{ row.systemFlag === 'TRUE' ? '系统模板' : '自定义' }}
          </span>
        </template>
        <template #cell-createdAt="{ row }">
          <span class="cell-date">{{ formatDateTime(row.createdAt) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <button class="link-btn" type="button" @click="openEdit(row)">编辑</button>
            <!-- TODO(第三轮：模板实例化并入五步向导) -->
            <span class="link-sep" />
            <button class="link-btn danger" type="button" :disabled="row.systemFlag === 'TRUE'"
              @click="handleDelete(row)">
              删除
            </button>
          </div>
        </template>
      </DataTable>
    </div>

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>

    <!-- 编辑弹窗 -->
    <Modal v-model:open="showModal" :title="editingId ? '编辑产品模板' : '新建产品模板'" width="900px">
      <!-- 基础信息 -->
      <div class="form-grid">
        <FormItem label="模板编码" required>
          <input v-model="formState.templateCode" class="form-input" :disabled="!!editingId" />
        </FormItem>
        <FormItem label="模板名称" required>
          <input v-model="formState.templateName" class="form-input" />
        </FormItem>
        <FormItem label="产品类型" required>
          <DictSelect v-model="formState.productType" :dict-code="DICT_CODES.PRODUCT_TYPE" placeholder="请先选择类型"
            :disabled="!!editingId" />
        </FormItem>
        <FormItem label="标签" hint="多个标签用英文逗号分隔,最多 10 个字符">
          <input :value="formState.tags" class="form-input" @input="onTagsInput" />
        </FormItem>
        <FormItem label="模板说明" class="full">
          <textarea v-model="formState.description" class="form-input" rows="2" placeholder="描述该模板适用场景…"></textarea>
        </FormItem>
      </div>

      <!-- 属性清单：字段结构只读；默认值/预填值按 defaultValueSource 控制可编辑；列表由父组件持有 -->
      <div v-if="formState.productType" class="config-block">
        <TemplateFieldList v-model:items="fieldItems" :product-type="formState.productType"
          :template-id="currentTemplateId" stage="TEMPLATE" :editable="false" />
      </div>

      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSave">
          {{ submitting ? '保存中…' : '保存模板' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.template-view {
  padding: 32px 36px 40px;
  max-width: 1300px;
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border, #eae7f0);
  margin-bottom: 12px;
}

.filter-bar__field--grow {
  flex: 1 1 260px;
  min-width: 220px;
}

.filter-input {
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--border, #eae7f0);
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  font-size: 13px;
  color: var(--text-primary, #23202e);
  outline: none;
  width: 100%;
  font-family: inherit;
}

.filter-bar__actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.table-wrap {
  margin-top: 4px;
}

.cell-desc {
  display: inline-block;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-secondary, #5f5b70);
  font-size: 12px;
  vertical-align: middle;
}

.cell-soft {
  color: var(--text-secondary, #5f5b70);
}

.cell-date {
  font-variant-numeric: tabular-nums;
  color: var(--text-tertiary, #8a8699);
  font-size: 11.5px;
}

.tag {
  display: inline-block;
  padding: 1px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 500;
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #8a8699);
}

.tag-system {
  background: rgba(108, 92, 231, 0.1);
  color: var(--primary, #6c5ce7);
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
  background: var(--border, #eae7f0);
}

.pager-wrap {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

/* 弹窗内表单 */
.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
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

textarea.form-input {
  height: auto;
  padding: 8px 12px;
  resize: vertical;
  line-height: 1.5;
}

.form-input:disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
}

/* 属性清单区 */
.config-block {
  margin-top: 24px;
  padding: 16px 20px;
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border: 1px solid var(--border, #eae7f0);
  border-radius: 8px;
}
</style>
