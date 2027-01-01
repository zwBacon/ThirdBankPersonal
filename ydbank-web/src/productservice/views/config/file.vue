<script setup lang="ts">
/**
 * 产品文件管理（《产品中心》11.7、R-026、R-028、R-031、R-032）。
 *
 * 页面主体是「该产品应有哪些文件」的清单：后端按审批单与产品类型附件清单逐行返回，
 * 尚未生成的文件同样成行并标注为未生成；生成、上传、预览、下载、重新生成、删除与版本记录
 * 全部收敛在行内图标操作中，用户不离开清单即可完成对任一文件的全部操作。
 *
 * 生成与上传沿用发行信息补充的批次机制（R-028），批次结果弹窗展示并轮询进度；
 * 附件仅在发行信息完整后可生成或上传（R-026），被审批引用的文件不可删除（R-032），
 * 可操作项由后端按规则判定后下发（canGenerate / canUpload / canDelete 等），前端只做显隐与提示。
 */
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ledgerApi, type ProductVO } from '@/productservice/api/ledger'
import {
  productFileApi,
  type GenBatchVO,
  type ProductFileCatalog,
  type ProductFileCatalogItem,
  type ProductFileVO,
} from '@/productservice/api/productfile'
import { GEN_BATCH_STATUS_LABELS, isBatchFinished } from '@/productservice/constant/product'
import { platformFileApi } from '@/common/api/file'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import {
  YdConfirmDialog,
  YdDialog,
  YdProgress,
  YdSelect,
  YdTag,
  YdTooltip,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { openPresigned } from '@/common/utils/download'
import { formatDateTime } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/** 附件直传业务类型：产品附件 */
const UPLOAD_BIZ_TYPE = 'PRODUCT_ATTACHMENT'

const FILE_TYPE_OPTIONS: SelectOption[] = [
  { label: '审批单', value: 'APPROVAL' },
  { label: '产品附件', value: 'ATTACHMENT' },
]

const FILE_STATUS_OPTIONS: SelectOption[] = [
  { label: '未生成', value: 'NOT_GENERATED' },
  { label: '已生成', value: 'GENERATED' },
  { label: '已上传', value: 'UPLOADED' },
]

const FILE_STATUS_LABELS: Record<string, string> = {
  NOT_GENERATED: '未生成',
  GENERATED: '已生成',
  UPLOADED: '已上传',
}

const FILE_TYPE_LABELS: Record<string, string> = {
  APPROVAL: '审批单',
  ATTACHMENT: '产品附件',
}

const SOURCE_TYPE_LABELS: Record<string, string> = {
  GENERATED: '系统生成',
  UPLOADED: '人工上传',
}

const GEN_DETAIL_STATUS_LABELS: Record<string, string> = {
  PENDING: '待执行',
  RUNNING: '执行中',
  SUCCESS: '成功',
  FAILED: '失败',
  SKIPPED: '跳过',
}

const route = useRoute()

/* ==================== 产品与筛选条件 ==================== */
const productId = ref<string | null>(route.query.productId ? String(route.query.productId) : null)
const selectorValue = ref<SelectValue | null>(productId.value)
const products = ref<ProductVO[]>([])

const productOptions = computed<SelectOption[]>(() =>
  products.value.map((item) => ({ label: `${item.prodName}（${item.prodCode}）`, value: item.id })),
)

const filter = reactive({
  fileType: null as SelectValue | null,
  status: null as SelectValue | null,
})

const loading = ref(false)
const catalog = ref<ProductFileCatalog | null>(null)

/** 清单行：筛选条件只作用于已下发的行，状态与可操作项始终以后端判定为准 */
const rows = computed<ProductFileCatalogItem[]>(() => {
  const items = catalog.value?.items ?? []
  return items.filter((item) => {
    if (filter.fileType !== null && item.fileType !== String(filter.fileType)) return false
    if (filter.status !== null && item.status !== String(filter.status)) return false
    return true
  })
})

const currentProduct = computed(
  () => catalog.value ?? products.value.find((item) => item.id === productId.value) ?? null,
)

function statusLabel(status: string | null): string {
  return status === null ? '—' : FILE_STATUS_LABELS[status] ?? status
}

function statusTagType(status: string): 'default' | 'success' | 'info' {
  if (status === 'GENERATED') return 'success'
  if (status === 'UPLOADED') return 'info'
  return 'default'
}

async function load() {
  if (productId.value === null) {
    catalog.value = null
    return
  }
  loading.value = true
  try {
    catalog.value = await productFileApi.catalog(productId.value)
  } finally {
    loading.value = false
  }
}

async function handleProductChange() {
  productId.value = selectorValue.value === null ? null : String(selectorValue.value)
  stopPolling()
  batch.value = null
  await load()
}

function handleReset() {
  filter.fileType = null
  filter.status = null
}

/* ==================== 生成批次与轮询 ==================== */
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
    batch.value = await productFileApi.batch(pid, batch.value.id)
    if (isBatchFinished(batch.value.status)) {
      stopPolling()
      await load()
    }
  }, 2000)
}

/** 批次结果统一落地：未结束时开启轮询，已结束直接刷新清单 */
async function applyBatch(result: GenBatchVO) {
  batch.value = result
  batchVisible.value = true
  if (isBatchFinished(result.status)) {
    await load()
    return
  }
  startPolling()
}

async function generateAll() {
  const pid = productId.value
  if (pid === null) return
  await applyBatch(await productFileApi.generateAll(pid))
}

async function retryBatch() {
  const pid = productId.value
  if (pid === null || batch.value === null) return
  batch.value = await productFileApi.retryBatch(pid, batch.value.id)
  startPolling()
}

/* ==================== 行内生成 ==================== */
async function generateOne(row: ProductFileCatalogItem) {
  const pid = productId.value
  if (pid === null || !row.canGenerate || row.attachCode === null) return
  await applyBatch(await productFileApi.generate(pid, row.attachCode))
}

/* ==================== 行内上传 ==================== */
const uploadVisible = ref(false)
const uploadTarget = ref<ProductFileCatalogItem | null>(null)
const uploadFile = ref<File | null>(null)
const uploading = ref(false)

function openUpload(row: ProductFileCatalogItem) {
  uploadTarget.value = row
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
  const target = uploadTarget.value
  if (pid === null || target === null || target.attachCode === null) return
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
    await productFileApi.upload(pid, {
      attachCode: target.attachCode,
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

/* ==================== 行内预览、下载、重新生成、删除 ==================== */
async function openFile(recordId: string | null, mode: 'preview' | 'download') {
  const pid = productId.value
  if (pid === null || recordId === null) return
  const url =
    mode === 'preview'
      ? await productFileApi.preview(pid, recordId)
      : await productFileApi.download(pid, recordId)
  openPresigned(url)
}

function regenerate(row: ProductFileCatalogItem) {
  const pid = productId.value
  const recordId = row.fileRecordId
  if (pid === null || recordId === null || !row.canRegenerate) return
  askConfirm(
    '重新生成文件',
    `确认重新生成「${row.fileName}」？同名文件将生成新版本，历史版本保留。`,
    false,
    async () => {
      const fileId = await productFileApi.regenerate(pid, recordId)
      message.success(`已重新生成，新文件 ID ${fileId}`)
      await load()
    },
  )
}

function remove(row: ProductFileCatalogItem) {
  const pid = productId.value
  const recordId = row.fileRecordId
  if (pid === null || recordId === null) return
  if (!row.canDelete) {
    message.warning(row.refFlag === 1 ? '该文件已被审批单引用，不可删除' : '该文件不可删除')
    return
  }
  askConfirm('删除文件', `确认删除「${row.fileName}」的当前版本？历史版本保留。`, true, async () => {
    await productFileApi.remove(pid, recordId)
    message.success('文件已删除')
    await load()
  })
}

/* ==================== 版本记录 ==================== */
const versionVisible = ref(false)
const versionTarget = ref<ProductFileCatalogItem | null>(null)
const versionRows = ref<ProductFileVO[]>([])
const versionLoading = ref(false)

async function openVersions(row: ProductFileCatalogItem) {
  const pid = productId.value
  if (pid === null) return
  versionTarget.value = row
  versionRows.value = []
  versionVisible.value = true
  versionLoading.value = true
  try {
    const page = await productFileApi.page({ productId: pid, fileCode: row.fileCode, pageNum: 1, pageSize: 50 })
    versionRows.value = page.records
  } finally {
    versionLoading.value = false
  }
}

/* ==================== 批次查询 ==================== */
const batchQueryVisible = ref(false)
/** 批次 ID 为后端雪花 ID，以文本录入，按字符串传递 */
const batchQueryId = ref<string | null>(null)
const batchQuerying = ref(false)

function openBatchQuery() {
  batchQueryId.value = null
  batchQueryVisible.value = true
}

async function handleBatchQuery() {
  const pid = productId.value
  const batchId = batchQueryId.value
  if (pid === null) return
  if (!batchId) {
    message.warning('请输入生成批次 ID')
    return
  }
  batchQuerying.value = true
  try {
    const result = await productFileApi.batch(pid, batchId)
    batchQueryVisible.value = false
    await applyBatch(result)
  } finally {
    batchQuerying.value = false
  }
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

/** 行内图标按钮提示：不可操作时优先展示后端下发的受限原因 */
function generateTip(row: ProductFileCatalogItem): string {
  return row.canGenerate ? '生成文件' : row.blockedReason ?? '当前不可生成'
}

function uploadTip(row: ProductFileCatalogItem): string {
  return row.canUpload ? '上传文件' : row.blockedReason ?? '当前不可上传'
}

function regenerateTip(row: ProductFileCatalogItem): string {
  return row.canRegenerate ? '重新生成（生成新版本）' : row.blockedReason ?? '当前不可重新生成'
}

function deleteTip(row: ProductFileCatalogItem): string {
  if (row.canDelete) return '删除当前版本'
  return row.refFlag === 1 ? '已被审批单引用，不可删除' : '无可删除文件'
}

onMounted(async () => {
  const page = await ledgerApi.page({ pageNum: 1, pageSize: 200 })
  products.value = page.records
  if (productId.value !== null) await load()
})

onUnmounted(stopPolling)
</script>

<template>
  <div class="yd-file">
    <section class="yd-card yd-file__head">
      <div>
        <h2 class="yd-file__title">产品文件管理</h2>
        <p class="yd-file__desc">
          清单按产品列示应有文件（审批单与产品附件），未生成的文件同样成行；生成、上传、预览、下载、重新生成与删除均在行内完成。
        </p>
      </div>
      <div class="yd-file__selector">
        <YdSelect
          v-model="selectorValue"
          :options="productOptions"
          placeholder="选择产品"
          @change="handleProductChange"
        />
      </div>
    </section>

    <StandardListPage
      :title="currentProduct ? `${currentProduct.prodName}（${currentProduct.prodCode}）` : '产品文件清单'"
      :total="rows.length"
      :loading="loading"
      :show-pagination="false"
      @search="load"
      @reset="handleReset"
    >
      <template #query>
        <label class="yd-field">
          <span class="yd-field__label">文件类型</span>
          <YdSelect v-model="filter.fileType" :options="FILE_TYPE_OPTIONS" clearable placeholder="全部" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">文件状态</span>
          <YdSelect v-model="filter.status" :options="FILE_STATUS_OPTIONS" clearable placeholder="全部" />
        </label>
      </template>

      <template #actions>
        <YdTooltip content="一键生成全部附件">
          <button
            v-permission="'PRODUCT_FILE_GENERATE_ALL'"
            type="button"
            class="yd-btn yd-btn--primary yd-btn--sm is-icon-only"
            :disabled="productId === null"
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
        <YdTooltip content="生成批次查询">
          <button
            v-permission="'PRODUCT_FILE_BATCH_QUERY'"
            type="button"
            class="yd-btn yd-btn--sm is-icon-only"
            :disabled="productId === null"
            aria-label="生成批次查询"
            @click="openBatchQuery"
          >
            <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
              <circle cx="7" cy="7" r="4.2" stroke="currentColor" stroke-width="1.3" />
              <path d="M10.2 10.2L13.5 13.5" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
            </svg>
          </button>
        </YdTooltip>
        <YdTooltip content="刷新清单">
          <button
            type="button"
            class="yd-btn yd-btn--sm is-icon-only"
            :disabled="productId === null"
            aria-label="刷新清单"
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
      </template>

      <template #table>
        <table class="yd-table">
          <thead>
            <tr>
              <th>文件</th>
              <th>类型</th>
              <th>必需</th>
              <th>状态</th>
              <th>版本</th>
              <th>来源</th>
              <th>引用</th>
              <th>更新时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.rowKey">
              <td>
                <div class="yd-file__name">{{ row.fileName }}</div>
                <div class="yd-file__sub">
                  {{ row.fileType === 'APPROVAL' ? row.fileCode : `附件编码 ${row.attachCode}` }}
                </div>
              </td>
              <td>{{ FILE_TYPE_LABELS[row.fileType] ?? row.fileType }}</td>
              <td>{{ row.requiredFlag === 1 ? '必需' : '可选' }}</td>
              <td>
                <YdTag :text="statusLabel(row.status)" :type="statusTagType(row.status)" />
              </td>
              <td>
                <span v-if="row.versionNo > 0">v{{ row.versionNo }}</span>
                <span v-else class="yd-file__muted">—</span>
                <span v-if="row.versionCount > 0" class="yd-file__muted">（共 {{ row.versionCount }} 版）</span>
              </td>
              <td>{{ row.sourceType === null ? '—' : SOURCE_TYPE_LABELS[row.sourceType] ?? row.sourceType }}</td>
              <td>
                <YdTag
                  :text="row.refFlag === 1 ? '审批引用' : '未引用'"
                  :type="row.refFlag === 1 ? 'warning' : 'default'"
                  size="small"
                />
              </td>
              <td>{{ formatDateTime(row.updateTime) }}</td>
              <td class="yd-file__row-actions">
                <YdTooltip v-if="row.fileType === 'ATTACHMENT'" :content="generateTip(row)">
                  <button
                    v-permission="'PRODUCT_FILE_GENERATE'"
                    type="button"
                    class="yd-btn yd-btn--sm is-icon-only"
                    :disabled="!row.canGenerate"
                    aria-label="生成文件"
                    @click="generateOne(row)"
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
                <YdTooltip v-if="row.fileType === 'ATTACHMENT'" :content="uploadTip(row)">
                  <button
                    v-permission="'PRODUCT_FILE_UPLOAD'"
                    type="button"
                    class="yd-btn yd-btn--sm is-icon-only"
                    :disabled="!row.canUpload"
                    aria-label="上传文件"
                    @click="openUpload(row)"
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
                <YdTooltip :content="row.canPreview ? '预览文件' : '暂无可预览文件'">
                  <button
                    v-permission="'PRODUCT_FILE_PREVIEW'"
                    type="button"
                    class="yd-btn yd-btn--sm is-icon-only"
                    :disabled="!row.canPreview"
                    aria-label="预览文件"
                    @click="openFile(row.fileRecordId, 'preview')"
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
                <YdTooltip :content="row.canDownload ? '下载文件' : '暂无可下载文件'">
                  <button
                    v-permission="'PRODUCT_FILE_DOWNLOAD'"
                    type="button"
                    class="yd-btn yd-btn--sm is-icon-only"
                    :disabled="!row.canDownload"
                    aria-label="下载文件"
                    @click="openFile(row.fileRecordId, 'download')"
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
                <YdTooltip v-if="row.fileType === 'ATTACHMENT' && row.generableFlag === 1" :content="regenerateTip(row)">
                  <button
                    v-permission="'PRODUCT_FILE_REGENERATE'"
                    type="button"
                    class="yd-btn yd-btn--sm is-icon-only"
                    :disabled="!row.canRegenerate"
                    aria-label="重新生成文件"
                    @click="regenerate(row)"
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
                <YdTooltip v-if="row.versionCount > 0" content="版本记录">
                  <button
                    v-permission="'PRODUCT_FILE_LIST'"
                    type="button"
                    class="yd-btn yd-btn--sm is-icon-only"
                    aria-label="版本记录"
                    @click="openVersions(row)"
                  >
                    <svg viewBox="0 0 16 16" width="14" height="14" fill="none" aria-hidden="true">
                      <circle cx="8" cy="8" r="5.4" stroke="currentColor" stroke-width="1.3" />
                      <path d="M8 4.8V8l2.2 1.6" stroke="currentColor" stroke-width="1.3" stroke-linecap="round" />
                    </svg>
                  </button>
                </YdTooltip>
                <YdTooltip v-if="row.fileRecordId !== null" :content="deleteTip(row)">
                  <button
                    v-permission="'PRODUCT_FILE_DELETE'"
                    type="button"
                    class="yd-btn yd-btn--sm yd-btn--danger is-icon-only"
                    :disabled="!row.canDelete"
                    aria-label="删除文件"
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
              <td colspan="9" class="yd-file__empty">
                {{ productId === null ? '请先选择产品' : '暂无文件' }}
              </td>
            </tr>
          </tbody>
        </table>
      </template>
    </StandardListPage>

    <YdDialog v-model:visible="batchVisible" title="文件生成批次" :width="820" :show-footer="false">
      <div v-if="batch" class="yd-file__batch">
        <div class="yd-file__grid">
          <p><span>批次 ID</span>{{ batch.id }}</p>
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
              <td>{{ GEN_DETAIL_STATUS_LABELS[detail.status] ?? detail.status }}</td>
              <td>{{ detail.fileId ?? '—' }}</td>
              <td>{{ detail.failReason ?? '—' }}</td>
              <td>{{ detail.retryCount ?? '—' }}</td>
              <td>{{ formatDateTime(detail.startTime) }}</td>
              <td>{{ formatDateTime(detail.endTime) }}</td>
            </tr>
            <tr v-if="!batch.details || batch.details.length === 0">
              <td colspan="7" class="yd-file__empty">批次执行中，暂无明细</td>
            </tr>
          </tbody>
        </table>
        <div class="yd-file__actions">
          <button
            v-if="!isBatchFinished(batch.status)"
            v-permission="'PRODUCT_FILE_BATCH_QUERY'"
            type="button"
            class="yd-btn"
            @click="startPolling"
          >
            继续轮询
          </button>
          <button
            v-if="batch.status === 'PARTIAL' || batch.status === 'FAILED'"
            v-permission="'PRODUCT_FILE_BATCH_RETRY'"
            type="button"
            class="yd-btn yd-btn--primary"
            @click="retryBatch"
          >
            续生成
          </button>
        </div>
      </div>
    </YdDialog>

    <YdDialog v-model:visible="uploadVisible" title="上传产品文件" :width="600" :show-footer="false">
      <div class="yd-form-grid">
        <label class="yd-field">
          <span class="yd-field__label">文件</span>
          <input class="yd-control" :value="uploadTarget?.fileName ?? ''" readonly disabled />
          <span class="yd-field__desc">
            {{ uploadTarget?.attachName ?? '' }}（附件编码 {{ uploadTarget?.attachCode ?? '—' }}），上传后成为该文件新版本
          </span>
        </label>
        <label class="yd-field">
          <span class="yd-field__label">选择文件<span class="yd-field__required">*</span></span>
          <input type="file" class="yd-control" :disabled="uploading" @change="handleUploadFileChange" />
          <span class="yd-field__desc">文件先直传对象存储，再登记附件元信息</span>
        </label>
      </div>
      <div class="yd-file__actions">
        <button type="button" class="yd-btn" @click="uploadVisible = false">取消</button>
        <button type="button" class="yd-btn yd-btn--primary" :disabled="uploading" @click="handleUpload">
          {{ uploading ? '上传中…' : '上传' }}
        </button>
      </div>
    </YdDialog>

    <YdDialog
      v-model:visible="versionVisible"
      :title="versionTarget ? `版本记录：${versionTarget.fileName}` : '版本记录'"
      :width="760"
      :show-footer="false"
    >
      <table class="yd-table">
        <thead>
          <tr>
            <th>版本</th>
            <th>状态</th>
            <th>来源</th>
            <th>引用</th>
            <th>文件名</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="record in versionRows" :key="record.id">
            <td>v{{ record.versionNo }}</td>
            <td>
              <YdTag
                :text="record.status === 'ENABLED' ? '当前版本' : '历史版本'"
                :type="record.status === 'ENABLED' ? 'success' : 'default'"
                size="small"
              />
            </td>
            <td>{{ SOURCE_TYPE_LABELS[record.sourceType] ?? record.sourceType }}</td>
            <td>{{ record.refFlag === 1 ? '审批引用' : '未引用' }}</td>
            <td>{{ record.fileName }}</td>
            <td>{{ formatDateTime(record.updateTime) }}</td>
            <td class="yd-file__row-actions">
              <YdTooltip content="预览文件">
                <button
                  v-permission="'PRODUCT_FILE_PREVIEW'"
                  type="button"
                  class="yd-btn yd-btn--sm is-icon-only"
                  aria-label="预览文件"
                  @click="openFile(record.id, 'preview')"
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
              <YdTooltip content="下载文件">
                <button
                  v-permission="'PRODUCT_FILE_DOWNLOAD'"
                  type="button"
                  class="yd-btn yd-btn--sm is-icon-only"
                  aria-label="下载文件"
                  @click="openFile(record.id, 'download')"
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
            </td>
          </tr>
          <tr v-if="versionRows.length === 0">
            <td colspan="7" class="yd-file__empty">{{ versionLoading ? '加载中…' : '暂无版本记录' }}</td>
          </tr>
        </tbody>
      </table>
    </YdDialog>

    <YdDialog v-model:visible="batchQueryVisible" title="批次查询" :width="480" :show-footer="false">
      <div class="yd-form-grid">
        <label class="yd-field">
          <span class="yd-field__label">批次 ID<span class="yd-field__required">*</span></span>
          <input v-model="batchQueryId" class="yd-control" placeholder="请输入生成批次 ID" />
        </label>
      </div>
      <div class="yd-file__actions">
        <button type="button" class="yd-btn" @click="batchQueryVisible = false">取消</button>
        <button type="button" class="yd-btn yd-btn--primary" :disabled="batchQuerying" @click="handleBatchQuery">
          {{ batchQuerying ? '查询中…' : '查询' }}
        </button>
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
  </div>
</template>

<style scoped>
.yd-file {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-file__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
}

.yd-file__title {
  font-size: 15px;
  font-weight: 600;
}

.yd-file__desc {
  margin-top: 4px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-file__selector {
  width: 300px;
}

.yd-file__name {
  font-size: 13px;
}

.yd-file__sub {
  margin-top: 2px;
  color: var(--yd-text-tertiary);
  font-size: 11px;
}

.yd-file__muted {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-file__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
}

/* 失效按钮不吞掉鼠标事件，保证 hover 时仍可通过外层 YdTooltip 展示受限原因 */
.yd-file__row-actions button:disabled {
  pointer-events: none;
}

.yd-file__empty {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-file__batch {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.yd-file__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 8px 16px;
  font-size: 12px;
}

.yd-file__grid > p {
  display: flex;
  gap: 8px;
}

.yd-file__grid > p > span:first-child {
  min-width: 96px;
  color: var(--yd-text-tertiary);
}

.yd-file__actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 12px;
}
</style>
