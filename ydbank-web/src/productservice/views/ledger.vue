<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { catalogApi, type CatalogVO } from '@/productservice/api/catalog'
import {
  ledgerApi,
  type ProductDetailVO,
  type ProductVO,
  type ProductSubmitResult,
} from '@/productservice/api/ledger'
import { shelfApi } from '@/productservice/api/shelf'
import { typeApi, type ProdTypeVO } from '@/productservice/api/type'
import {
  PRODUCT_ACTION_LABELS,
  PRODUCT_STATUS_OPTIONS,
  productStatusText,
  productStatusType,
} from '@/productservice/constant/product'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import {
  YdConfirmDialog,
  YdDateRangePicker,
  YdDialog,
  YdIconButton,
  YdSelect,
  YdTag,
  YdTreeSelect,
  type ActionIconName,
  type DateRange,
  type SelectOption,
  type SelectValue,
  type TreeNode,
} from '@/common/components'
import { downloadWithAuth } from '@/common/utils/download'
import { formatDateTime } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 产品台账（《产品中心》11.3）。
 * 操作按钮由后端返回的动作清单驱动：提交审批仅在待审批且存在可用模板时出现。
 */
const router = useRouter()

const query = reactive({
  prodName: '',
  prodCode: '',
  prodTypeId: null as SelectValue | null,
  prodStatus: null as SelectValue | null,
  catalogId: null as SelectValue | null,
  createBy: '' as string,
  createRange: null as DateRange | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<ProductVO[]>([])
const total = ref<string>('0')
const prodTypes = ref<ProdTypeVO[]>([])
const catalogs = ref<CatalogVO[]>([])
const exporting = ref(false)

const prodTypeOptions = computed<SelectOption[]>(() =>
  prodTypes.value.map((item) => ({ label: `${item.prodTypeName}（${item.prodTypeCode}）`, value: item.id })),
)

function toTreeNodes(list: CatalogVO[]): TreeNode[] {
  return list.map((item) => ({
    label: item.catalogName,
    value: item.id,
    disabled: item.status !== 'ENABLED',
    children: item.children && item.children.length > 0 ? toTreeNodes(item.children) : undefined,
  }))
}

const catalogTree = computed<TreeNode[]>(() => toTreeNodes(catalogs.value))

/** 查询条件统一构造：导出与分页共用 */
function buildQuery() {
  return {
    prodName: query.prodName || undefined,
    prodCode: query.prodCode || undefined,
    prodTypeId: query.prodTypeId === null ? undefined : String(query.prodTypeId),
    prodStatus: query.prodStatus === null ? undefined : String(query.prodStatus),
    catalogId: query.catalogId === null ? undefined : String(query.catalogId),
    createBy: query.createBy || undefined,
    createDateFrom: query.createRange?.[0] || undefined,
    createDateTo: query.createRange?.[1] || undefined,
  }
}

async function load() {
  loading.value = true
  try {
    const page = await ledgerApi.page({ ...buildQuery(), pageNum: query.pageNum, pageSize: query.pageSize })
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
  query.prodName = ''
  query.prodCode = ''
  query.prodTypeId = null
  query.prodStatus = null
  query.catalogId = null
  query.createBy = ''
  query.createRange = null
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

async function handleExport() {
  exporting.value = true
  try {
    await downloadWithAuth('/product/ledger/export', buildQuery(), 'product-ledger.csv')
    message.success('台账导出已开始下载')
  } catch (error) {
    message.error(error instanceof Error ? error.message : '台账导出失败')
  } finally {
    exporting.value = false
  }
}

/* ==================== 行内动作 ==================== */
interface RowAction {
  code: string
  label: string
  perm: string
  icon: ActionIconName
}

const ACTION_META: Record<string, { perm: string }> = {
  EDIT: { perm: 'PRODUCT_DECLARE_UPDATE' },
  ISSUE_FILL: { perm: 'PRODUCT_ISSUE_SAVE' },
  FILE_MANAGE: { perm: 'PRODUCT_FILE_LIST' },
  SUBMIT_APPROVAL: { perm: 'PRODUCT_LEDGER_SUBMIT' },
  SHELF: { perm: 'PRODUCT_SHELF_ON' },
  UNSHELF: { perm: 'PRODUCT_SHELF_OFF' },
  CHANGE: { perm: 'PRODUCT_CHANGE_CREATE' },
}

/** 行内动作图标：动作清单由后端下发，图标按动作码固定映射 */
const ACTION_ICONS: Record<string, ActionIconName> = {
  EDIT: 'edit',
  ISSUE_FILL: 'settings',
  FILE_MANAGE: 'list',
  SUBMIT_APPROVAL: 'submit',
  SHELF: 'publish',
  UNSHELF: 'offline',
  CHANGE: 'change',
}

function rowActions(row: ProductVO): RowAction[] {
  return (row.actions ?? [])
    .filter((code) => ACTION_META[code] !== undefined)
    .map((code) => ({
      code,
      label: PRODUCT_ACTION_LABELS[code] ?? code,
      perm: ACTION_META[code].perm,
      icon: ACTION_ICONS[code] ?? 'settings',
    }))
}

function handleAction(row: ProductVO, code: string) {
  if (code === 'EDIT') {
    router.push({ path: '/product/create/new', query: { productId: row.id } })
    return
  }
  if (code === 'ISSUE_FILL') {
    router.push({ path: '/product/config/issue-info', query: { productId: row.id } })
    return
  }
  if (code === 'FILE_MANAGE') {
    router.push({ path: '/product/config/file', query: { productId: row.id } })
    return
  }
  if (code === 'CHANGE') {
    router.push({ path: '/product/maintain/change', query: { productId: row.id } })
    return
  }
  if (code === 'SUBMIT_APPROVAL') {
    askConfirm('提交审批', `确认对产品「${row.prodName}」重新发起审批？`, false, async () => {
      submitResult.value = await ledgerApi.manualSubmit(row.id)
      resultVisible.value = true
      await load()
    })
    return
  }
  if (code === 'SHELF') {
    askConfirm('产品上架', `确认上架产品「${row.prodName}」？上架前将校验渠道、机构与发行日期。`, false, async () => {
      await shelfApi.shelf(row.id)
      message.success('产品已上架')
      await load()
    })
    return
  }
  if (code === 'UNSHELF') {
    askConfirm('产品下架', `确认下架产品「${row.prodName}」？下架后不可再售，存量持有不受影响。`, true, async () => {
      await shelfApi.unshelf(row.id)
      message.success('产品已下架')
      await load()
    })
  }
}

/* ==================== 详情 ==================== */
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<ProductDetailVO | null>(null)

async function openDetail(row: ProductVO) {
  detail.value = null
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await ledgerApi.detail(row.id)
  } finally {
    detailLoading.value = false
  }
}

/* ==================== 提交结果 ==================== */
const resultVisible = ref(false)
const submitResult = ref<ProductSubmitResult | null>(null)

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
  const [typePage, catalogTreeData] = await Promise.all([
    typeApi.page({ pageNum: 1, pageSize: 200 }),
    catalogApi.tree(),
  ])
  prodTypes.value = typePage.records
  catalogs.value = catalogTreeData
  await load()
})
</script>

<template>
  <StandardListPage
    title="产品台账"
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
        <span class="yd-field__label">产品名称</span>
        <input v-model="query.prodName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">产品代码</span>
        <input v-model="query.prodCode" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">产品类型</span>
        <YdSelect v-model="query.prodTypeId" :options="prodTypeOptions" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">产品状态</span>
        <YdSelect v-model="query.prodStatus" :options="PRODUCT_STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">所属目录</span>
        <YdTreeSelect v-model="query.catalogId" :data="catalogTree" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">创建人 ID</span>
        <input v-model="query.createBy" class="yd-control" placeholder="创建人 userId" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">创建日期</span>
        <YdDateRangePicker v-model="query.createRange" />
      </label>
    </template>

    <template #actions>
      <button
        v-permission="'PRODUCT_LEDGER_EXPORT'"
        type="button"
        class="yd-btn"
        :disabled="exporting"
        @click="handleExport"
      >
        {{ exporting ? '导出中…' : '导出' }}
      </button>
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>产品代码</th>
            <th>产品名称</th>
            <th>产品类型</th>
            <th>所属目录</th>
            <th>币种</th>
            <th>状态</th>
            <th>起存金额</th>
            <th>执行利率</th>
            <th>存期</th>
            <th>发行起止</th>
            <th>发行补充</th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.prodCode }}</td>
            <td>{{ row.prodName }}</td>
            <td>{{ row.prodTypeName }}</td>
            <td>{{ row.catalogName ?? '—' }}</td>
            <td>{{ row.currency }}</td>
            <td>
              <YdTag :text="productStatusText(row.prodStatus)" :type="productStatusType(row.prodStatus)" />
            </td>
            <td>{{ row.minAmount ?? '—' }}</td>
            <td>{{ row.execRate ?? '—' }}</td>
            <td>{{ row.termValue === null ? '—' : `${row.termValue} ${row.termUnit ?? ''}` }}</td>
            <td>{{ row.saleStartDate ?? '—' }} 至 {{ row.saleEndDate ?? '—' }}</td>
            <td>{{ row.issueCompleteFlag === 1 ? '完整' : '未完整' }}</td>
            <td>{{ formatDateTime(row.createTime) }}</td>
            <td class="yd-list-page__row-actions">
              <YdIconButton
                v-permission="'PRODUCT_LEDGER_DETAIL'"
                icon="view"
                text="产品详情"
                @click="openDetail(row)"
              />
              <YdIconButton
                v-for="action in rowActions(row)"
                :key="action.code"
                v-permission="action.perm"
                :icon="action.icon"
                :text="action.label"
                @click="handleAction(row, action.code)"
              />
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="13" class="yd-list-page__empty-cell">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog v-model:visible="detailVisible" title="产品详情" :width="980" :show-footer="false">
    <div v-if="detailLoading" class="yd-ledger__hint">加载中…</div>
    <div v-else-if="detail" class="yd-ledger__detail">
      <section class="yd-card yd-ledger__block">
        <h4 class="yd-ledger__block-title">基本信息</h4>
        <div class="yd-ledger__grid">
          <p><span>产品代码</span>{{ detail.product.prodCode }}</p>
          <p><span>产品名称</span>{{ detail.product.prodName }}</p>
          <p><span>产品类型</span>{{ detail.product.prodTypeName }}</p>
          <p><span>所属目录</span>{{ detail.product.catalogName ?? '—' }}</p>
          <p><span>币种</span>{{ detail.product.currency }}</p>
          <p><span>状态</span>{{ productStatusText(detail.product.prodStatus) }}</p>
          <p><span>字段定义版本</span>{{ detail.product.fieldVersion }}</p>
          <p><span>申报提交时间</span>{{ formatDateTime(detail.product.declareSubmitTime) }}</p>
          <p><span>审批实例编号</span>{{ detail.product.approvalInstanceNo ?? '—' }}</p>
          <p><span>审批状态</span>{{ detail.product.approvalStatus ?? '—' }}</p>
        </div>
      </section>

      <section v-for="group in detail.groups" :key="group.groupName" class="yd-card yd-ledger__block">
        <h4 class="yd-ledger__block-title">{{ group.groupName }}</h4>
        <div class="yd-ledger__grid">
          <p v-for="field in group.fields" :key="field.fieldCode">
            <span>{{ field.fieldName }}</span>{{ field.fieldValue ?? '—' }}
          </p>
        </div>
      </section>

      <section class="yd-card yd-ledger__block">
        <h4 class="yd-ledger__block-title">可售渠道</h4>
        <table class="yd-table">
          <thead>
            <tr>
              <th>渠道编码</th>
              <th>渠道名称</th>
              <th>发布状态</th>
              <th>发布时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="channel in detail.channels" :key="channel.channelCode">
              <td>{{ channel.channelCode }}</td>
              <td>{{ channel.channelName ?? '—' }}</td>
              <td>{{ channel.publishStatus }}</td>
              <td>{{ formatDateTime(channel.publishTime) }}</td>
            </tr>
            <tr v-if="detail.channels.length === 0">
              <td colspan="4" class="yd-list-page__empty-cell">暂无渠道配置</td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>
  </YdDialog>

  <YdDialog v-model:visible="resultVisible" title="提交结果" :width="520" :show-footer="false">
    <div v-if="submitResult" class="yd-ledger__grid">
      <p><span>产品状态</span>{{ productStatusText(submitResult.prodStatus) }}</p>
      <p><span>审批实例编号</span>{{ submitResult.instanceNo ?? '—' }}</p>
      <p><span>审批状态</span>{{ submitResult.approvalStatus ?? '—' }}</p>
      <p><span>审批单文件 ID</span>{{ submitResult.approvalFileId ?? '—' }}</p>
    </div>
    <p class="yd-ledger__hint">审批单文件可在产品文件管理中查询与下载。</p>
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
.yd-ledger__hint {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-ledger__detail {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-ledger__block {
  padding: 14px 16px;
}

.yd-ledger__block-title {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 600;
}

.yd-ledger__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 8px 16px;
  font-size: 12px;
}

.yd-ledger__grid > p {
  display: flex;
  gap: 8px;
}

.yd-ledger__grid > p > span:first-child {
  min-width: 84px;
  color: var(--yd-text-tertiary);
}
</style>
