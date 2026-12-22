<script setup lang="ts">
// 信息披露管理（存续期披露台账）
// 契约：GET /disclosures/page、POST /disclosures、POST /disclosures/{id}/complete、DELETE /disclosures/{id}
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTable } from '@/composables/useTable'
import { useDict } from '@/composables/useDict'
import { useMessage } from '@/composables/useMessage'
import { productApi } from '@/modules/product-center/api/product-center'
import { disclosureApi } from '@/modules/product-center/api/disclosure'
import { fileApi } from '@/modules/product-center/api/sale-file'
import type {
  Disclosure,
  DisclosureCompletionStatus,
  DisclosurePageQuery,
  DisclosureSaveReq,
} from '@/modules/product-center/types/disclosure'
import type { Product } from '@/modules/product-center/types/product'
import type { UploadedFile } from '@/modules/product-center/types/sale-file'
import DataTable, { type Column } from '@/components/aurum/DataTable.vue'
import Pagination from '@/components/Pagination.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import DictSelect from '@/components/DictSelect.vue'
import { formatDate } from '@/utils/format'
import { DICT_KEYS } from '@/utils/constants'

const router = useRouter()
const { success: toastSuccess, error: toastError } = useMessage()

const disclosureTypeDict = useDict(DICT_KEYS.DISCLOSURE_TYPE)

/* ==================== 列表 ==================== */
const { rows, total, pageNum, pageSize, loading, error, query, load, search, reset } =
  useTable<Disclosure, DisclosurePageQuery>({
    initialQuery: {
      productId: '',
      disclosureType: '',
      completionStatus: '',
    },
    fetcher: (q) => disclosureApi.page(q),
  })

/** useTable 的 rows 为内部断言的 Ref 形状，这里转成表格可展开的数据 */
const tableRows = computed(() => rows.value)

const columns: Column[] = [
  { key: 'productName', title: '产品名称' },
  { key: 'disclosureType', title: '披露类型', width: 140, slot: true },
  { key: 'disclosureTitle', title: '披露标题' },
  { key: 'disclosurePeriod', title: '披露期间', width: 110, slot: true },
  { key: 'planDiscloseDate', title: '计划披露日', width: 120, slot: true },
  { key: 'actualDiscloseDate', title: '实际披露日', width: 120, slot: true },
  { key: 'discloseChannel', title: '披露渠道', width: 120, slot: true },
  { key: 'completionStatus', title: '完成状态', width: 100, slot: true },
  { key: 'actions', title: '操作', width: 150, slot: true },
]

function completionTheme(status: DisclosureCompletionStatus): StatusTheme {
  if (status === 'DONE') return 'success'
  if (status === 'LATE') return 'warning'
  if (status === 'MISSED') return 'danger'
  return 'info'
}

/* ==================== 产品下拉 ==================== */
const productList = ref<Product[]>([])

async function loadProducts() {
  try {
    const res = await productApi.page({ pageNum: 1, pageSize: 200 })
    productList.value = res.records ?? []
  } catch {
    productList.value = []
  }
}

/* ==================== 新增披露计划 ==================== */
const showCreate = ref(false)
const creating = ref(false)
const createForm = reactive<{
  productId: string
  disclosureType: string
  disclosureTitle: string
  disclosurePeriod: string
  planDiscloseDate: string
  discloseChannel: string
}>({
  productId: '',
  disclosureType: '',
  disclosureTitle: '',
  disclosurePeriod: '',
  planDiscloseDate: '',
  discloseChannel: '',
})

function openCreate() {
  Object.assign(createForm, {
    productId: '',
    disclosureType: '',
    disclosureTitle: '',
    disclosurePeriod: '',
    planDiscloseDate: '',
    discloseChannel: '',
  })
  showCreate.value = true
}

async function handleCreate() {
  if (!createForm.productId) {
    toastError('请选择产品')
    return
  }
  if (!createForm.disclosureType) {
    toastError('请选择披露类型')
    return
  }
  if (!createForm.disclosureTitle) {
    toastError('请填写披露标题')
    return
  }
  if (!createForm.planDiscloseDate) {
    toastError('请选择计划披露日')
    return
  }
  if (!createForm.discloseChannel) {
    toastError('请填写披露渠道')
    return
  }
  creating.value = true
  try {
    const req: DisclosureSaveReq = {
      productId: createForm.productId,
      disclosureType: createForm.disclosureType,
      disclosureTitle: createForm.disclosureTitle,
      disclosurePeriod: createForm.disclosurePeriod || undefined,
      planDiscloseDate: createForm.planDiscloseDate,
      discloseChannel: createForm.discloseChannel,
    }
    await disclosureApi.create(req)
    toastSuccess('披露计划已创建')
    showCreate.value = false
    load()
  } catch (e) {
    toastError((e as Error).message || '创建失败')
  } finally {
    creating.value = false
  }
}

/* ==================== 登记完成 ==================== */
const showComplete = ref(false)
const completingTarget = ref<Disclosure | null>(null)
const completing = ref(false)
const uploadingFile = ref(false)
const uploadedFile = ref<UploadedFile | null>(null)
const completeForm = reactive<{ actualDiscloseDate: string }>({ actualDiscloseDate: '' })

function openComplete(row: Disclosure) {
  completingTarget.value = row
  completeForm.actualDiscloseDate = ''
  uploadedFile.value = null
  showComplete.value = true
}

async function handleCompleteFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  uploadedFile.value = null
  uploadingFile.value = true
  try {
    const res = await fileApi.upload(file)
    uploadedFile.value = res.data
    toastSuccess('文件上传成功')
  } catch (err) {
    toastError((err as Error).message || '文件上传失败')
  } finally {
    uploadingFile.value = false
  }
}

async function handleComplete() {
  if (!completingTarget.value) return
  if (!completeForm.actualDiscloseDate) {
    toastError('请选择实际披露日')
    return
  }
  if (!uploadedFile.value) {
    toastError('请先上传披露文件')
    return
  }
  completing.value = true
  try {
    await disclosureApi.complete(completingTarget.value.id, {
      actualDiscloseDate: completeForm.actualDiscloseDate,
      fileUrl: uploadedFile.value.fileUrl,
      fileName: uploadedFile.value.fileName,
    })
    toastSuccess('披露已登记完成')
    showComplete.value = false
    load()
  } catch (e) {
    toastError((e as Error).message || '登记失败')
  } finally {
    completing.value = false
  }
}

/* ==================== 删除 ==================== */
async function handleRemove(row: Disclosure) {
  if (!window.confirm(`确认删除披露「${row.disclosureTitle}」？`)) return
  try {
    await disclosureApi.remove(row.id)
    toastSuccess('删除成功')
    load()
  } catch (e) {
    toastError((e as Error).message || '删除失败')
  }
}

/* ==================== 查询 / 重置 ==================== */
function onSearch() {
  search()
}

function onReset() {
  reset()
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  void loadProducts()
})
</script>

<template>
  <div class="au-page disclosure-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">信息披露管理</span>
        <span class="au-breadcrumb-meta">共 {{ total }} 条披露计划</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-primary" type="button" @click="openCreate">+ 新增披露计划</button>
      </div>
    </header>

    <form class="filter-bar" @submit.prevent="onSearch">
      <div class="filter-bar__field">
        <select v-model="query.productId" class="filter-input filter-select">
          <option value="">全部产品</option>
          <option v-for="p in productList" :key="p.id" :value="p.id">
            {{ p.productCode }} · {{ p.productName }}
          </option>
        </select>
      </div>
      <div class="filter-bar__field">
        <DictSelect v-model="query.disclosureType" :dict-code="DICT_KEYS.DISCLOSURE_TYPE" placeholder="披露类型"
          clearable />
      </div>
      <div class="filter-bar__field">
        <select v-model="query.completionStatus" class="filter-input filter-select">
          <option value="">全部完成状态</option>
          <option value="PENDING">PENDING</option>
          <option value="DONE">DONE</option>
          <option value="LATE">LATE</option>
          <option value="MISSED">MISSED</option>
        </select>
      </div>
      <div class="filter-bar__actions">
        <button class="au-btn-primary" type="submit">查询</button>
        <button class="au-btn-ghost" type="button" @click="onReset">重置</button>
      </div>
    </form>

    <div class="table-wrap">
      <DataTable :loading="loading" :error="error" :columns="columns" :data="tableRows" empty-text="暂无披露计划"
        @retry="load">
        <template #cell-productName="{ row }">
          <span class="cell-soft">{{ row.productName || '—' }}</span>
        </template>
        <template #cell-disclosureType="{ row }">
          <span class="cell-soft">{{ disclosureTypeDict.labelOf(row.disclosureType) || row.disclosureType }}</span>
        </template>
        <template #cell-disclosurePeriod="{ row }">
          <span class="cell-soft">{{ row.disclosurePeriod || '—' }}</span>
        </template>
        <template #cell-planDiscloseDate="{ row }">
          <span class="cell-date">{{ formatDate(row.planDiscloseDate) }}</span>
        </template>
        <template #cell-actualDiscloseDate="{ row }">
          <span class="cell-date">{{ row.actualDiscloseDate ? formatDate(row.actualDiscloseDate) : '—' }}</span>
        </template>
        <template #cell-discloseChannel="{ row }">
          <span class="cell-soft">{{ row.discloseChannel || '—' }}</span>
        </template>
        <template #cell-completionStatus="{ row }">
          <StatusTag :theme="completionTheme(row.completionStatus)">{{ row.completionStatus }}</StatusTag>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <button class="link-btn" type="button" @click="openComplete(row)">登记完成</button>
            <span class="link-sep" />
            <button class="link-btn danger" type="button" @click="handleRemove(row)">删除</button>
          </div>
        </template>
      </DataTable>
    </div>

    <div class="pager-wrap">
      <Pagination v-model:page="pageNum" v-model:page-size="pageSize" :total="total" @change="load" />
    </div>

    <!-- 新增披露计划 -->
    <Modal v-model:open="showCreate" title="新增披露计划" width="680px">
      <div class="form-grid">
        <FormItem label="产品" required>
          <select v-model="createForm.productId" class="form-input">
            <option value="">请选择产品</option>
            <option v-for="p in productList" :key="p.id" :value="p.id">
              {{ p.productCode }} · {{ p.productName }}
            </option>
          </select>
        </FormItem>
        <FormItem label="披露类型" required>
          <DictSelect v-model="createForm.disclosureType" :dict-code="DICT_KEYS.DISCLOSURE_TYPE"
            placeholder="请选择披露类型" />
        </FormItem>
        <FormItem label="披露标题" required class="full">
          <input v-model="createForm.disclosureTitle" class="form-input" placeholder="请输入披露标题" />
        </FormItem>
        <FormItem label="披露期间">
          <input v-model="createForm.disclosurePeriod" class="form-input" placeholder="如 2026Q3" />
        </FormItem>
        <FormItem label="计划披露日" required>
          <input v-model="createForm.planDiscloseDate" class="form-input" type="date" />
        </FormItem>
        <FormItem label="披露渠道" required>
          <input v-model="createForm.discloseChannel" class="form-input" placeholder="请输入披露渠道" />
        </FormItem>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showCreate = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="creating" @click="handleCreate">
          {{ creating ? '保存中…' : '保存' }}
        </button>
      </template>
    </Modal>

    <!-- 登记完成 -->
    <Modal v-model:open="showComplete" title="登记披露完成" width="560px">
      <div class="complete-target">
        披露标题：{{ completingTarget?.disclosureTitle || '—' }}
      </div>
      <FormItem label="实际披露日" required>
        <input v-model="completeForm.actualDiscloseDate" class="form-input" type="date" />
      </FormItem>
      <FormItem label="披露文件" required>
        <input class="form-input file-input" type="file" @change="handleCompleteFileChange" />
      </FormItem>
      <div v-if="uploadingFile" class="upload-hint">上传中…</div>
      <div v-else-if="uploadedFile" class="upload-hint is-success">
        已上传：{{ uploadedFile.fileName }}（{{ uploadedFile.fileSize }}）
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showComplete = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="uploadingFile || completing" @click="handleComplete">
          {{ completing ? '提交中…' : '确认完成' }}
        </button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.disclosure-view {
  padding: 32px 36px 40px;
  max-width: 1440px;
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
}

.filter-input:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.filter-select {
  min-width: 200px;
  padding-right: 28px;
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
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  color: var(--text-primary, #23202e);
  font-size: 13px;
  outline: none;
  box-sizing: border-box;
  font-family: inherit;
}

.file-input {
  padding: 6px 10px;
  height: auto;
}

.upload-hint {
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
  margin: -6px 0 14px;
}

.upload-hint.is-success {
  color: var(--success, #2e7d32);
}

.complete-target {
  padding: 10px 12px;
  margin-bottom: 16px;
  border-radius: 6px;
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  font-size: 12.5px;
  color: var(--text-secondary, #5f5b70);
}
</style>
