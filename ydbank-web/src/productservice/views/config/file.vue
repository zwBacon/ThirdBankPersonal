<script setup lang="ts">
/**
 * 产品文件管理（《产品中心》11.7、R-028、R-031、R-032）。
 *
 * 页面职责：
 * 1. 按产品维度查看审批单与产品附件：文件类型 / 版本状态 / 附件编码筛选；
 * 2. 一键生成全部附件与单附件生成均为异步批次，创建批次后每 2 秒轮询进度，批次结束后刷新列表；
 * 3. 批次明细可查看并续生成失败明细；支持按批次 ID 查询；
 * 4. 附件上传走预签名直传（presign → PUT → 登记元信息），预览 / 下载使用预签名地址打开；
 * 5. 被审批引用的文件（refFlag=1）不可删除，删除按钮禁用并提示。
 */
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ledgerApi, type ProductVO } from '@/productservice/api/ledger'
import { productFileApi, type GenBatchVO, type ProductFileVO } from '@/productservice/api/productfile'
import { GEN_BATCH_STATUS_LABELS, isBatchFinished } from '@/productservice/constant/product'
import { platformFileApi } from '@/common/api/file'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import {
  YdConfirmDialog,
  YdDialog,
  YdNumberInput,
  YdProgress,
  YdSelect,
  YdTag,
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
  { label: '当前版本', value: 'ENABLED' },
  { label: '历史版本', value: 'HISTORY' },
]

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

/* ==================== 产品与查询条件 ==================== */
const productId = ref<number | null>(route.query.productId ? Number(route.query.productId) : null)
const selectorValue = ref<SelectValue | null>(productId.value)
const products = ref<ProductVO[]>([])

const productOptions = computed<SelectOption[]>(() =>
  products.value.map((item) => ({ label: `${item.prodName}（${item.prodCode}）`, value: item.id })),
)

const currentProduct = computed(() => products.value.find((item) => item.id === productId.value) ?? null)

const query = reactive({
  fileType: null as SelectValue | null,
  status: null as SelectValue | null,
  fileCode: '',
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<ProductFileVO[]>([])
const total = ref(0)

/** 附件编码候选：取当前列表已出现的附件编码，用于生成 / 上传时选择 */
const attachCodeOptions = computed<string[]>(() => {
  const codes = rows.value.map((item) => item.attachCode).filter((code): code is string => Boolean(code))
  return Array.from(new Set(codes))
})

async function load() {
  if (productId.value === null) {
    rows.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const page = await productFileApi.page({
      productId: productId.value,
      fileType: query.fileType === null ? undefined : String(query.fileType),
      fileCode: query.fileCode || undefined,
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

async function handleProductChange() {
  productId.value = selectorValue.value === null ? null : Number(selectorValue.value)
  query.pageNum = 1
  stopPolling()
  batch.value = null
  await load()
}

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.fileType = null
  query.status = null
  query.fileCode = ''
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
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

/** 批次结果统一落地：未结束时开启轮询，已结束直接刷新列表 */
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

/* ==================== 单附件生成 ==================== */
const generateVisible = ref(false)
const generateCode = ref('')
const generating = ref(false)

function openGenerate() {
  generateCode.value = ''
  generateVisible.value = true
}

async function handleGenerate() {
  const pid = productId.value
  if (pid === null) return
  if (!generateCode.value) {
    message.warning('请输入或选择附件编码')
    return
  }
  generating.value = true
  try {
    await applyBatch(await productFileApi.generate(pid, generateCode.value))
    generateVisible.value = false
  } finally {
    generating.value = false
  }
}

/* ==================== 批次查询 ==================== */
const batchQueryVisible = ref(false)
const batchQueryId = ref<number | null>(null)
const batchQuerying = ref(false)

function openBatchQuery() {
  batchQueryId.value = null
  batchQueryVisible.value = true
}

async function handleBatchQuery() {
  const pid = productId.value
  if (pid === null) return
  if (batchQueryId.value === null) {
    message.warning('请输入生成批次 ID')
    return
  }
  batchQuerying.value = true
  try {
    const result = await productFileApi.batch(pid, batchQueryId.value)
    batchQueryVisible.value = false
    await applyBatch(result)
  } finally {
    batchQuerying.value = false
  }
}

/* ==================== 附件上传 ==================== */
const uploadVisible = ref(false)
const uploadCode = ref('')
const uploadFile = ref<File | null>(null)
const uploading = ref(false)

function openUpload() {
  uploadCode.value = ''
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
  if (!uploadCode.value) {
    message.warning('请输入附件编码')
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
      bizId: String(pid),
    })
    await fetch(presign.url, { method: 'PUT', body: file })
    await productFileApi.upload(pid, {
      attachCode: uploadCode.value,
      fileName: file.name,
      storageBucket: presign.bucket,
      storagePath: presign.objectName,
      sizeBytes: file.size,
      mimeType: file.type || undefined,
    })
    message.success('附件已上传')
    uploadVisible.value = false
    await load()
  } finally {
    uploading.value = false
  }
}

/* ==================== 行内操作 ==================== */
async function openFile(row: ProductFileVO, mode: 'preview' | 'download') {
  const pid = productId.value
  if (pid === null) return
  const url =
    mode === 'preview'
      ? await productFileApi.preview(pid, row.id)
      : await productFileApi.download(pid, row.id)
  openPresigned(url)
}

function remove(row: ProductFileVO) {
  const pid = productId.value
  if (pid === null) return
  if (row.refFlag === 1) {
    message.warning('该文件已被审批单引用，不可删除')
    return
  }
  askConfirm('删除文件', `确认删除文件「${row.fileName}」？删除后不可恢复。`, true, async () => {
    await productFileApi.remove(pid, row.id)
    message.success('文件已删除')
    await load()
  })
}

function regenerate(row: ProductFileVO) {
  const pid = productId.value
  if (pid === null) return
  askConfirm(
    '重新生成文件',
    `确认重新生成文件「${row.fileName}」？将生成新版本，历史版本保留。`,
    false,
    async () => {
      const fileId = await productFileApi.regenerate(pid, row.id)
      message.success(`已重新生成，新文件 ID ${fileId}`)
      await load()
    },
  )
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
          审批单与产品附件统一管理；一键生成附件为异步批次，可查看批次明细并续生成；被审批引用的文件不可删除。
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
      :title="currentProduct ? `${currentProduct.prodName}（${currentProduct.prodCode}）` : '产品文件'"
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
          <span class="yd-field__label">文件类型</span>
          <YdSelect v-model="query.fileType" :options="FILE_TYPE_OPTIONS" clearable placeholder="全部" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">版本状态</span>
          <YdSelect v-model="query.status" :options="FILE_STATUS_OPTIONS" clearable placeholder="全部" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">附件编码</span>
          <input v-model="query.fileCode" class="yd-control" placeholder="按附件编码精确匹配" />
        </label>
      </template>

      <template #actions>
        <button
          v-permission="'PRODUCT_FILE_GENERATE'"
          type="button"
          class="yd-btn"
          :disabled="productId === null"
          @click="openGenerate"
        >
          单附件生成
        </button>
        <button
          v-permission="'PRODUCT_FILE_GENERATE_ALL'"
          type="button"
          class="yd-btn yd-btn--primary"
          :disabled="productId === null"
          @click="generateAll"
        >
          一键生成全部附件
        </button>
        <button
          v-permission="'PRODUCT_FILE_UPLOAD'"
          type="button"
          class="yd-btn"
          :disabled="productId === null"
          @click="openUpload"
        >
          上传文件
        </button>
        <button
          v-permission="'PRODUCT_FILE_BATCH_QUERY'"
          type="button"
          class="yd-btn"
          :disabled="productId === null"
          @click="openBatchQuery"
        >
          批次查询
        </button>
      </template>

      <template #table>
        <table class="yd-table">
          <thead>
            <tr>
              <th>文件编码</th>
              <th>文件名称</th>
              <th>文件类型</th>
              <th>来源</th>
              <th>附件编码</th>
              <th>版本</th>
              <th>状态</th>
              <th>引用</th>
              <th>更新时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.id">
              <td>{{ row.fileCode }}</td>
              <td>{{ row.fileName }}</td>
              <td>{{ FILE_TYPE_LABELS[row.fileType] ?? row.fileType }}</td>
              <td>{{ SOURCE_TYPE_LABELS[row.sourceType] ?? row.sourceType }}</td>
              <td>{{ row.attachCode ?? '—' }}</td>
              <td>{{ row.versionNo }}</td>
              <td>
                <YdTag
                  :text="FILE_STATUS_OPTIONS.find((item) => item.value === row.status)?.label ?? row.status"
                  :type="row.status === 'ENABLED' ? 'success' : 'default'"
                />
              </td>
              <td>
                <YdTag :text="row.refFlag === 1 ? '审批引用' : '未引用'" :type="row.refFlag === 1 ? 'warning' : 'default'" />
              </td>
              <td>{{ formatDateTime(row.updateTime) }}</td>
              <td class="yd-file__row-actions">
                <button
                  v-permission="'PRODUCT_FILE_PREVIEW'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openFile(row, 'preview')"
                >
                  预览
                </button>
                <button
                  v-permission="'PRODUCT_FILE_DOWNLOAD'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openFile(row, 'download')"
                >
                  下载
                </button>
                <button
                  v-permission="'PRODUCT_FILE_REGENERATE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="regenerate(row)"
                >
                  重新生成
                </button>
                <button
                  v-permission="'PRODUCT_FILE_DELETE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  :disabled="row.refFlag === 1"
                  :title="row.refFlag === 1 ? '已被审批单引用，不可删除' : ''"
                  @click="remove(row)"
                >
                  删除
                </button>
              </td>
            </tr>
            <tr v-if="rows.length === 0">
              <td colspan="10" class="yd-file__empty">
                {{ productId === null ? '请先选择产品' : '暂无文件记录' }}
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

    <YdDialog v-model:visible="generateVisible" title="单附件生成" :width="560" :show-footer="false">
      <div class="yd-form-grid">
        <label class="yd-field">
          <span class="yd-field__label">附件编码<span class="yd-field__required">*</span></span>
          <input
            v-model="generateCode"
            class="yd-control"
            list="yd-file-attach-codes"
            placeholder="输入或选择附件编码"
          />
          <datalist id="yd-file-attach-codes">
            <option v-for="code in attachCodeOptions" :key="code" :value="code" />
          </datalist>
          <span class="yd-field__desc">下拉候选来自当前列表已出现的附件编码</span>
        </label>
      </div>
      <div class="yd-file__actions">
        <button type="button" class="yd-btn" @click="generateVisible = false">取消</button>
        <button type="button" class="yd-btn yd-btn--primary" :disabled="generating" @click="handleGenerate">
          {{ generating ? '提交中…' : '生成' }}
        </button>
      </div>
    </YdDialog>

    <YdDialog v-model:visible="uploadVisible" title="上传产品文件" :width="600" :show-footer="false">
      <div class="yd-form-grid">
        <label class="yd-field">
          <span class="yd-field__label">附件编码<span class="yd-field__required">*</span></span>
          <input
            v-model="uploadCode"
            class="yd-control"
            list="yd-file-upload-codes"
            placeholder="输入或选择附件编码"
          />
          <datalist id="yd-file-upload-codes">
            <option v-for="code in attachCodeOptions" :key="code" :value="code" />
          </datalist>
        </label>
        <label class="yd-field">
          <span class="yd-field__label">文件<span class="yd-field__required">*</span></span>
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

    <YdDialog v-model:visible="batchQueryVisible" title="批次查询" :width="480" :show-footer="false">
      <div class="yd-form-grid">
        <label class="yd-field">
          <span class="yd-field__label">批次 ID<span class="yd-field__required">*</span></span>
          <YdNumberInput v-model="batchQueryId" :min="1" placeholder="请输入生成批次 ID" />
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

.yd-file__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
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
