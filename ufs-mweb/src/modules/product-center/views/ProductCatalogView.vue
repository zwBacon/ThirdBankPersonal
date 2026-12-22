<script setup lang="ts">
// 产品目录（全行统一分类树）
// 数据全部来自 catalogApi.tree()，关键词/业务条线/产品类型在前端对树做过滤；
// 中文文案来自 BUSINESS_LINE / PRODUCT_TYPE / PRODUCT_CATEGORY 字典。
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import { useConfirm } from '@/composables/useConfirm'   // ✅ 替换 window.confirm
import { catalogApi } from '@/modules/product-center/api/catalog'
import type { CatalogNode } from '@/modules/product-center/types/catalog'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import StatusTag from '@/components/aurum/StatusTag.vue'
import type { AppError } from '@/types/api'
import { DICT_KEYS, ROUTE_NAMES } from '@/utils/constants'

interface FlatCatalogRow extends CatalogNode {
  depth: number
  hasChildren: boolean
}

const router = useRouter()
const { success: toastSuccess, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()
const { confirm } = useConfirm()   // ✅
const businessLineDict = useDict(DICT_KEYS.BUSINESS_LINE)
const productTypeDict = useDict(DICT_KEYS.PRODUCT_TYPE)         // ✅ 映射产品类型 / 子类
const categoryDict = useDict(DICT_KEYS.PRODUCT_CATEGORY)        // ✅ 映射大类

/* ==================== 树数据 ==================== */
const treeNodes = ref<CatalogNode[]>([])
const treeLoading = ref(false)
const treeError = ref<AppError | null>(null)
const expandedIds = ref<string[]>([])

async function loadTree() {
  treeLoading.value = true
  treeError.value = null
  try {
    const res = await catalogApi.tree()
    treeNodes.value = res.data ?? []
    if (expandedIds.value.length === 0) {
      expandedIds.value = collectExpandableIds(treeNodes.value)
    }
  } catch (e) {
    treeError.value = e as AppError
    treeNodes.value = []
  } finally {
    treeLoading.value = false
  }
}

function collectExpandableIds(nodes: CatalogNode[]): string[] {
  const ids: string[] = []
  for (const node of nodes) {
    if (node.children?.length) {
      ids.push(node.id)
      ids.push(...collectExpandableIds(node.children))
    }
  }
  return ids
}

function countNodes(nodes: CatalogNode[]): number {
  return nodes.reduce((sum, node) => sum + 1 + countNodes(node.children ?? []), 0)
}

/* ==================== 筛选（前端过滤 tree 结果） ==================== */
const keywordInput = ref('')
const businessLineInput = ref('')
const productTypeInput = ref('')          // ✅
const appliedKeyword = ref('')
const appliedBusinessLine = ref('')
const appliedProductType = ref('')        // ✅

const isFiltering = computed(
  () => !!appliedKeyword.value || !!appliedBusinessLine.value || !!appliedProductType.value,  // ✅
)

function filterTree(
  nodes: CatalogNode[],
  keyword: string,
  businessLine: string,
  productType: string,                    // ✅
): CatalogNode[] {
  const kw = keyword.toLowerCase()
  const out: CatalogNode[] = []
  for (const node of nodes) {
    const children = filterTree(node.children ?? [], keyword, businessLine, productType)
    const matchKeyword =
      !kw ||
      node.catalogCode.toLowerCase().includes(kw) ||
      node.catalogName.toLowerCase().includes(kw)
    const matchLine = !businessLine || node.businessLine === businessLine
    const matchType = !productType || node.productTypeMapping === productType   // ✅
    if ((matchKeyword && matchLine && matchType) || children.length > 0) {
      out.push({ ...node, children: children.length > 0 ? children : undefined })
    }
  }
  return out
}

const filteredTree = computed(() =>
  filterTree(treeNodes.value, appliedKeyword.value, appliedBusinessLine.value, appliedProductType.value),
)

const visibleTotal = computed(() => countNodes(filteredTree.value))

function flattenTree(nodes: CatalogNode[], depth = 0, forceExpand = false): FlatCatalogRow[] {
  const out: FlatCatalogRow[] = []
  for (const node of nodes) {
    const hasChildren = !!node.children?.length
    out.push({ ...node, depth, hasChildren })
    if (hasChildren && (forceExpand || expandedIds.value.includes(node.id))) {
      out.push(...flattenTree(node.children ?? [], depth + 1, forceExpand))
    }
  }
  return out
}

const flatRows = computed(() => flattenTree(filteredTree.value, 0, isFiltering.value))

function toggleExpand(id: string) {
  const idx = expandedIds.value.indexOf(id)
  if (idx >= 0) expandedIds.value.splice(idx, 1)
  else expandedIds.value.push(id)
}

function onSearch() {
  appliedKeyword.value = keywordInput.value.trim()
  appliedBusinessLine.value = businessLineInput.value
  appliedProductType.value = productTypeInput.value   // ✅
}

function onReset() {
  keywordInput.value = ''
  businessLineInput.value = ''
  productTypeInput.value = ''                         // ✅
  appliedKeyword.value = ''
  appliedBusinessLine.value = ''
  appliedProductType.value = ''                       // ✅
}

/* ==================== 表格列（+4 列） ==================== */
const columns: Column[] = [
  { key: 'catalogCode', title: '目录编码', width: 140 },
  { key: 'catalogName', title: '目录名称', slot: true },
  { key: 'businessLine', title: '业务条线', width: 110, slot: true },
  { key: 'productTypeMapping', title: '产品类型', width: 130, slot: true },   // ✅
  { key: 'majorCategory', title: '大类', width: 100, slot: true },             // ✅
  { key: 'subCategory', title: '子类', width: 130, slot: true },               // ✅
  { key: 'mappingComplete', title: '映射状态', width: 90, slot: true },        // ✅
  { key: 'productCount', title: '产品数', width: 80, slot: true },             // ✅
  { key: 'level', title: '层级', width: 60 },
  { key: 'leafFlag', title: '叶子节点', width: 85, slot: true },
  { key: 'enabledFlag', title: '启用状态', width: 90, slot: true },
  { key: 'actions', title: '操作', width: 320, slot: true },
]

/* ==================== 弹窗表单（+3 映射字段） ==================== */
const showModal = ref(false)
const editingId = ref('')

const form = reactive<{
  parentId: string
  catalogCode: string
  catalogName: string
  businessLine: string
  sortOrder: string
  enabledFlag: 'TRUE' | 'FALSE'
  productTypeMapping: string   // ✅
  majorCategory: string        // ✅
  subCategory: string          // ✅
}>({
  parentId: '',
  catalogCode: '',
  catalogName: '',
  businessLine: '',
  sortOrder: '',
  enabledFlag: 'TRUE',
  productTypeMapping: '',
  majorCategory: '',
  subCategory: '',
})

interface ParentOption {
  id: string
  label: string
}

function flattenOptions(nodes: CatalogNode[], depth = 0): ParentOption[] {
  const out: ParentOption[] = []
  for (const node of nodes) {
    out.push({ id: node.id, label: `${'　'.repeat(depth)}${node.catalogName}` })
    if (node.children?.length) out.push(...flattenOptions(node.children, depth + 1))
  }
  return out
}

/** 编辑时排除自身及子孙，避免形成环 */
function collectSubtreeIds(nodes: CatalogNode[], rootId: string): Set<string> {
  const result = new Set<string>()
  function collect(node: CatalogNode) {
    result.add(node.id)
    node.children?.forEach(collect)
  }
  function walk(list: CatalogNode[]): boolean {
    for (const node of list) {
      if (node.id === rootId) {
        collect(node)
        return true
      }
      if (node.children?.length && walk(node.children)) return true
    }
    return false
  }
  walk(nodes)
  return result
}

const parentOptions = computed(() => {
  const excluded = editingId.value
    ? collectSubtreeIds(treeNodes.value, editingId.value)
    : new Set<string>()
  return flattenOptions(treeNodes.value).filter((opt) => !excluded.has(opt.id))
})

function findNode(nodes: CatalogNode[], id: string): CatalogNode | null {
  for (const node of nodes) {
    if (node.id === id) return node
    if (node.children?.length) {
      const hit = findNode(node.children, id)
      if (hit) return hit
    }
  }
  return null
}

/** 子节点强制继承父节点的 4 个映射字段（条线 + 产品类型 / 大类 / 子类） */
watch(
  () => form.parentId,
  (parentId) => {
    if (!parentId) return
    const parent = findNode(treeNodes.value, parentId)
    if (!parent) return
    if (parent.businessLine) form.businessLine = parent.businessLine
    form.productTypeMapping = parent.productTypeMapping ?? ''   // ✅
    form.majorCategory = parent.majorCategory ?? ''             // ✅
    form.subCategory = parent.subCategory ?? ''                 // ✅
  },
)

/* ==================== 子节点查看弹窗 ==================== */
const showChildrenModal = ref(false)
const childrenParent = ref<FlatCatalogRow | null>(null)
const childrenRows = computed(() => childrenParent.value?.children ?? [])

function openChildren(row: FlatCatalogRow) {
  childrenParent.value = row
  showChildrenModal.value = true
}

function openChildEdit(child: CatalogNode) {
  showChildrenModal.value = false
  openEdit({ ...child, depth: 0, hasChildren: !!child.children?.length })
}

function openCreate(parentId = '') {
  // ✅ 前端预提示：父节点已挂产品不允许新增子节点（后端 guard: P5016）
  if (parentId) {
    const parent = findNode(treeNodes.value, parentId)
    if (parent && (parent.productCount ?? 0) > 0) {
      toastError(`该目录已挂载 ${parent.productCount} 个产品，不允许新增子节点`)
      return
    }
  }
  editingId.value = ''
  const parent = parentId ? findNode(treeNodes.value, parentId) : null
  Object.assign(form, {
    parentId,
    catalogCode: '',
    catalogName: '',
    businessLine: parent?.businessLine ?? '',
    sortOrder: '',
    enabledFlag: 'TRUE',
    productTypeMapping: parent?.productTypeMapping ?? '',   // ✅
    majorCategory: parent?.majorCategory ?? '',             // ✅
    subCategory: parent?.subCategory ?? '',                 // ✅
  })
  showModal.value = true
}

function openEdit(row: FlatCatalogRow) {
  editingId.value = row.id
  Object.assign(form, {
    parentId: row.parentId === '0' ? '' : row.parentId,
    catalogCode: row.catalogCode,
    catalogName: row.catalogName,
    businessLine: row.businessLine,
    sortOrder: row.sortOrder ?? '',
    enabledFlag: row.enabledFlag,
    productTypeMapping: row.productTypeMapping ?? '',       // ✅
    majorCategory: row.majorCategory ?? '',                 // ✅
    subCategory: row.subCategory ?? '',                     // ✅
  })
  showModal.value = true
}

async function handleSave() {
  const catalogCode = form.catalogCode.trim()
  const catalogName = form.catalogName.trim()
  if (!catalogCode || !catalogName) {
    toastError('请填写目录编码和目录名称')
    return
  }
  if (!form.businessLine) {
    toastError('请选择业务条线')
    return
  }

  await withSubmit(async () => {
    const payload = {
      catalogCode,
      catalogName,
      parentId: form.parentId,
      sortOrder: form.sortOrder,
      businessLine: form.businessLine,
      enabledFlag: form.enabledFlag,
      // ✅ 3 个映射字段（根节点可编辑；子节点后端会强制覆盖为父节点值）
      productTypeMapping: form.productTypeMapping || undefined,
      majorCategory: form.majorCategory || undefined,
      subCategory: form.subCategory || undefined,
    }
    if (editingId.value) {
      await catalogApi.update(editingId.value, payload)
      toastSuccess('目录更新成功')
    } else {
      await catalogApi.create(payload)
      toastSuccess('目录创建成功')
    }
    showModal.value = false
    await loadTree()
  })
}

async function handleDelete(row: FlatCatalogRow) {
  // ✅ 前端预提示（后端 guard 兜底：P5011 / P5012）
  if (row.hasChildren) {
    toastError('该目录存在子节点，请先删除子节点')
    return
  }
  if ((row.productCount ?? 0) > 0) {
    toastError(`该目录已挂载 ${row.productCount} 个产品，请先迁移或删除产品`)
    return
  }
  // ✅ 替换 window.confirm
  const ok = await confirm({
    title: '删除目录',
    content: `确认删除目录「${row.catalogName}」？删除后不可恢复。`,
    type: 'danger',
    confirmText: '删除',
  })
  if (!ok) return
  await withSubmit(async () => {
    await catalogApi.remove(row.id)
    toastSuccess('删除成功')
    await loadTree()
  })
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  void loadTree()
})
</script>

<template>
  <div class="au-page catalog-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: ROUTE_NAMES.PRODUCT_BOARD })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">产品目录</span>
        <span class="au-breadcrumb-meta">共 {{ visibleTotal }} 个目录</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-primary" type="button" @click="openCreate()">新增根目录</button>
      </div>
    </header>

    <form class="filter-bar" @submit.prevent="onSearch">
      <div class="filter-bar__field filter-bar__field--grow">
        <input v-model="keywordInput" class="filter-input" type="text" placeholder="搜索目录编码 / 名称" autocomplete="off" />
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="businessLineInput" :dict-code="DICT_KEYS.BUSINESS_LINE" placeholder="业务条线" clearable />
      </div>
      <!-- ✅ 新增：产品类型过滤 -->
      <div class="filter-bar__field">
        <DictSelect v-model="productTypeInput" :dict-code="DICT_KEYS.PRODUCT_TYPE" placeholder="产品类型" clearable />
      </div>
      <div class="filter-bar__actions">
        <button class="au-btn-primary" type="submit">查询</button>
        <button class="au-btn-ghost" type="button" @click="onReset">重置</button>
      </div>
    </form>

    <div class="table-wrap">
      <DataTable :loading="treeLoading" :error="treeError" :columns="columns" :data="flatRows" empty-text="暂无目录数据"
        @retry="loadTree">
        <template #cell-catalogName="{ row }">
          <span class="tree-name" :class="{ 'tree-name--child': row.depth > 0 }"
            :style="{ paddingLeft: `${row.depth * 26}px` }">
            <button v-if="row.hasChildren" class="tree-toggle" type="button"
              :aria-label="expandedIds.includes(row.id) || isFiltering ? '收起' : '展开'" @click="toggleExpand(row.id)">
              {{ expandedIds.includes(row.id) || isFiltering ? '▾' : '▸' }}
            </button>
            <span v-else class="tree-toggle tree-toggle--placeholder" />
            <span class="tree-name__text">{{ row.catalogName }}</span>
          </span>
        </template>
        <template #cell-businessLine="{ row }">
          <span class="cell-soft">{{ businessLineDict.labelOf(row.businessLine) || '—' }}</span>
        </template>
        <!-- ✅ 新增 4 列渲染 -->
        <template #cell-productTypeMapping="{ row }">
          <span class="cell-soft">{{ productTypeDict.labelOf(row.productTypeMapping) || '—' }}</span>
        </template>
        <template #cell-majorCategory="{ row }">
          <span class="cell-soft">{{ categoryDict.labelOf(row.majorCategory) || '—' }}</span>
        </template>
        <template #cell-subCategory="{ row }">
          <span class="cell-soft">{{ productTypeDict.labelOf(row.subCategory) || '—' }}</span>
        </template>
        <template #cell-mappingComplete="{ row }">
          <StatusTag :theme="row.mappingComplete ? 'success' : 'warning'">
            {{ row.mappingComplete ? '映射完整' : '缺映射' }}
          </StatusTag>
        </template>
        <template #cell-productCount="{ row }">
          <span class="cell-soft">{{ row.productCount ?? 0 }}</span>
        </template>
        <template #cell-leafFlag="{ row }">
          <StatusTag :theme="row.leafFlag === 'TRUE' ? 'info' : 'default'">
            {{ row.leafFlag === 'TRUE' ? '是' : '否' }}
          </StatusTag>
        </template>
        <template #cell-enabledFlag="{ row }">
          <StatusTag :theme="row.enabledFlag === 'TRUE' ? 'success' : 'default'">
            {{ row.enabledFlag === 'TRUE' ? '启用' : '停用' }}
          </StatusTag>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <button v-if="row.hasChildren" class="link-btn" type="button" @click="openChildren(row)">
              查看子节点
            </button>
            <span v-if="row.hasChildren" class="link-sep" />
            <button class="link-btn" type="button" @click="openCreate(row.id)">新增子节点</button>
            <span class="link-sep" />
            <button class="link-btn" type="button" @click="openEdit(row)">编辑</button>
            <span class="link-sep" />
            <button class="link-btn danger" type="button" @click="handleDelete(row)">删除</button>
          </div>
        </template>
      </DataTable>
    </div>

    <Modal v-model:open="showModal" :title="editingId ? '编辑目录' : '新增目录'" width="620px">
      <div class="form-grid">
        <FormItem label="上级目录" class="full">
          <select v-model="form.parentId" class="form-input">
            <option value="">无（根节点）</option>
            <option v-for="opt in parentOptions" :key="opt.id" :value="opt.id">{{ opt.label }}</option>
          </select>
        </FormItem>
        <FormItem label="目录编码" required>
          <input v-model="form.catalogCode" class="form-input" placeholder="如 CAT_DEPOSIT" autocomplete="off" />
        </FormItem>
        <FormItem label="目录名称" required>
          <input v-model="form.catalogName" class="form-input" placeholder="如 存款类产品" autocomplete="off" />
        </FormItem>
        <FormItem label="业务条线" required>
          <DictSelect v-model="form.businessLine" :dict-code="DICT_KEYS.BUSINESS_LINE" placeholder="请选择业务条线"
            :disabled="!!form.parentId" />
          <p v-if="form.parentId" class="field-hint">子节点业务条线自动继承父节点，不可单独修改</p>
        </FormItem>
        <!-- ✅ 新增 3 个映射字段 -->
        <FormItem label="映射产品类型">
          <DictSelect v-model="form.productTypeMapping" :dict-code="DICT_KEYS.PRODUCT_TYPE" placeholder="请选择产品类型"
            :disabled="!!form.parentId" />
          <p v-if="form.parentId" class="field-hint">自动继承父节点</p>
          <p v-else class="field-hint">叶子节点需配置完整映射，否则无法挂载产品</p>
        </FormItem>
        <FormItem label="映射大类">
          <DictSelect v-model="form.majorCategory" :dict-code="DICT_KEYS.PRODUCT_CATEGORY" placeholder="请选择产品大类"
            :disabled="!!form.parentId" />
          <p v-if="form.parentId" class="field-hint">自动继承父节点</p>
        </FormItem>
        <FormItem label="映射子类">
          <DictSelect v-model="form.subCategory" :dict-code="DICT_KEYS.PRODUCT_TYPE" placeholder="请选择产品子类"
            :disabled="!!form.parentId" />
          <p v-if="form.parentId" class="field-hint">自动继承父节点</p>
        </FormItem>
        <FormItem label="排序号">
          <input v-model="form.sortOrder" class="form-input" placeholder="数字越小越靠前" />
        </FormItem>
        <FormItem label="是否启用" class="full">
          <select v-model="form.enabledFlag" class="form-input">
            <option value="TRUE">启用</option>
            <option value="FALSE">停用</option>
          </select>
        </FormItem>
      </div>

      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSave">
          {{ submitting ? '保存中…' : '保存' }}
        </button>
      </template>
    </Modal>

    <Modal v-model:open="showChildrenModal" :title="`子节点 · ${childrenParent?.catalogName ?? ''}`" width="760px">
      <p class="children-hint">仅展示直接子节点；可继续进入编辑或为当前节点新增子节点。</p>
      <div v-if="childrenRows.length === 0" class="children-empty">暂无子节点</div>
      <ul v-else class="children-list">
        <li v-for="child in childrenRows" :key="child.id" class="children-item">
          <div class="children-main">
            <span class="children-name">{{ child.catalogName }}</span>
            <span class="children-code">{{ child.catalogCode }}</span>
            <span class="children-line">{{ businessLineDict.labelOf(child.businessLine) || '—' }}</span>
            <StatusTag :theme="child.enabledFlag === 'TRUE' ? 'success' : 'default'">
              {{ child.enabledFlag === 'TRUE' ? '启用' : '停用' }}
            </StatusTag>
            <StatusTag :theme="child.leafFlag === 'TRUE' ? 'info' : 'default'">
              {{ child.leafFlag === 'TRUE' ? '叶子' : '含子级' }}
            </StatusTag>
          </div>
          <div class="children-actions">
            <button class="link-btn" type="button" @click="openCreate(child.id)">新增子节点</button>
            <span class="link-sep" />
            <button class="link-btn" type="button" @click="openChildEdit(child)">编辑</button>
          </div>
        </li>
      </ul>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showChildrenModal = false">关闭</button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
/* 样式与原版完全一致，无需改动 */
.catalog-view {
  padding: 32px 36px 40px;
  max-width: 1300px;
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

.tree-name {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.tree-toggle {
  width: 16px;
  height: 16px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--text-tertiary, #8a8699);
  font-size: 11px;
  line-height: 1;
  cursor: pointer;
}

.tree-toggle--placeholder {
  display: inline-block;
  cursor: default;
}

.tree-name__text {
  color: var(--text-primary, #23202e);
}

.tree-name--child {
  position: relative;
}

.tree-name--child::before {
  content: '';
  position: absolute;
  left: 8px;
  top: 50%;
  width: 12px;
  height: 1px;
  background: var(--border, rgba(124, 92, 220, 0.18));
}

.field-hint {
  margin: 6px 0 0;
  font-size: 11.5px;
  color: var(--text-tertiary, #8a8699);
}

.children-hint {
  margin: 0 0 12px;
  font-size: 12px;
  color: var(--text-secondary, #5f5b70);
}

.children-empty {
  padding: 28px 0;
  text-align: center;
  font-size: 12.5px;
  color: var(--text-tertiary, #8a8699);
}

.children-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
}

.children-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 11px 4px;
  border-bottom: 1px solid var(--border-soft, #f0ecf8);
}

.children-item:last-child {
  border-bottom: none;
}

.children-main {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  flex-wrap: wrap;
}

.children-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.children-code {
  font-size: 11.5px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.children-line {
  font-size: 11.5px;
  color: var(--text-secondary, #5f5b70);
}

.children-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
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

.link-sep {
  width: 1px;
  height: 12px;
  background: var(--border, rgba(124, 92, 220, 0.12));
}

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
</style>
