<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  issueApi,
  type IssueAttachmentVO,
  type IssueCompletenessVO,
  type IssueInfoVO,
} from '@/productservice/api/issue'
import { ledgerApi, type ProductVO } from '@/productservice/api/ledger'
import type { GenBatchVO } from '@/productservice/api/productfile'
import {
  GEN_BATCH_STATUS_LABELS,
  isBatchFinished,
  productStatusText,
  productStatusType,
} from '@/productservice/constant/product'
import { platformFileApi } from '@/common/api/file'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import {
  YdDialog,
  YdProgress,
  YdSelect,
  YdTag,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDateTime } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 产品发行信息补充（《产品中心》11.5、R-025、R-028）。
 * 整表拆分为分组子表单可分别保存；完整性结果可视化；附件生成为异步批次，按批次号轮询进度。
 */
const route = useRoute()

/** 附件直传业务类型：产品附件（取值见 docs/progress.md 待确认项） */
const UPLOAD_BIZ_TYPE = 'PRODUCT_ATTACHMENT'

const productId = ref<number | null>(route.query.productId ? Number(route.query.productId) : null)
const info = ref<IssueInfoVO | null>(null)
const loading = ref(false)
const savingDraft = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)
const fieldValues = reactive<Record<string, string>>({})

const products = ref<ProductVO[]>([])
const selectorValue = ref<SelectValue | null>(productId.value)

const productOptions = computed<SelectOption[]>(() =>
  products.value.map((item) => ({ label: `${item.prodName}（${item.prodCode}）`, value: item.id })),
)

const groups = computed(() =>
  (info.value?.groups ?? []).map((group, index) => ({ key: `g${index}`, title: group.groupName, fields: group.fields })),
)

const completeness = ref<IssueCompletenessVO | null>(null)

const completePercent = computed(() => {
  const value = completeness.value
  if (!value || value.totalCount === 0) return 0
  return Math.round((value.completedCount / value.totalCount) * 100)
})

async function load() {
  if (productId.value === null) return
  loading.value = true
  try {
    info.value = await issueApi.detail(productId.value)
    completeness.value = info.value.completeness
    Object.keys(fieldValues).forEach((key) => delete fieldValues[key])
    info.value.groups.forEach((group) => {
      group.fields.forEach((field) => {
        fieldValues[field.fieldCode] = field.fieldValue ?? ''
      })
    })
  } finally {
    loading.value = false
  }
}

async function handleProductChange() {
  productId.value = selectorValue.value === null ? null : Number(selectorValue.value)
  info.value = null
  completeness.value = null
  batch.value = null
  await load()
}

/** 分组保存：当前页面字段整体提交，未变更字段保持原值 */
async function handleSave() {
  if (productId.value === null) return
  savingDraft.value = true
  try {
    completeness.value = await issueApi.save(productId.value, {
      fields: Object.entries(fieldValues).map(([fieldCode, fieldValue]) => ({ fieldCode, fieldValue })),
    })
    message.success('发行信息已保存')
    await load()
  } finally {
    savingDraft.value = false
  }
}

async function refreshCompleteness() {
  if (productId.value === null) return
  completeness.value = await issueApi.completeness(productId.value)
}

/* ==================== 附件生成批次 ==================== */
const batch = ref<GenBatchVO | null>(null)
const batchVisible = ref(false)
let pollTimer: number | null = null

function stopPolling() {
  if (pollTimer !== null) {
    window.clearInterval(pollTimer)
    pollTimer = null
  }
}

function startPolling() {
  stopPolling()
  pollTimer = window.setInterval(async () => {
    if (productId.value === null || batch.value === null) {
      stopPolling()
      return
    }
    batch.value = await issueApi.batch(productId.value, batch.value.id)
    if (isBatchFinished(batch.value.status)) {
      stopPolling()
      await load()
    }
  }, 2000)
}

async function generateOne(attachment: IssueAttachmentVO) {
  if (productId.value === null) return
  batch.value = await issueApi.generate(productId.value, attachment.attachCode)
  batchVisible.value = true
  startPolling()
}

async function generateAll() {
  if (productId.value === null) return
  batch.value = await issueApi.generateAll(productId.value)
  batchVisible.value = true
  startPolling()
}

async function retryBatch() {
  if (productId.value === null || batch.value === null) return
  batch.value = await issueApi.retryBatch(productId.value, batch.value.id)
  startPolling()
}

/* ==================== 附件上传 ==================== */
const uploadVisible = ref(false)
const uploadAttachCode = ref<SelectValue | null>(null)
const uploading = ref(false)

const uploadableOptions = computed<SelectOption[]>(() =>
  (info.value?.attachments ?? [])
    .filter((item) => item.generableFlag === 0)
    .map((item) => ({ label: `${item.attachName}（${item.attachCode}）`, value: item.attachCode })),
)

function openUpload() {
  uploadAttachCode.value = null
  uploadVisible.value = true
}

/** 直传对象存储后登记附件元信息（R-031） */
async function handleUploadFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file || productId.value === null || uploadAttachCode.value === null) return
  uploading.value = true
  try {
    const presign = await platformFileApi.presignUpload({
      fileName: file.name,
      bizType: UPLOAD_BIZ_TYPE,
      bizId: String(productId.value),
    })
    await fetch(presign.url, { method: 'PUT', body: file })
    await issueApi.upload(productId.value, {
      attachCode: String(uploadAttachCode.value),
      fileName: file.name,
      storageBucket: presign.bucket,
      storagePath: presign.objectName,
      sizeBytes: file.size,
      mimeType: file.type || undefined,
    })
    await load()
    uploadVisible.value = false
    message.success('附件已上传')
  } finally {
    uploading.value = false
    input.value = ''
  }
}

/* ==================== 提交发行审批 ==================== */
const resultVisible = ref(false)
const submitInstanceNo = ref<string | null>(null)
const submitStatus = ref<string | null>(null)

async function handleSubmit() {
  if (productId.value === null) return
  submitting.value = true
  try {
    await handleSave()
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
          发行信息补充完整且必需附件齐备后方可提交发行审批；附件生成异步执行，可查看批次进度并续生成。
        </p>
      </div>
      <div class="yd-issue__selector">
        <YdSelect
          v-model="selectorValue"
          :options="productOptions"
          placeholder="选择产品"
          @change="handleProductChange"
        />
      </div>
    </section>

    <template v-if="info">
      <section class="yd-card yd-issue__summary">
        <div class="yd-issue__summary-head">
          <h3 class="yd-issue__summary-title">{{ info.prodName }}（{{ info.prodCode }}）</h3>
          <YdTag :text="productStatusText(info.prodStatus)" :type="productStatusType(info.prodStatus)" />
        </div>
        <div class="yd-issue__summary-grid">
          <p><span>字段定义版本</span>{{ info.fieldVersion }}</p>
          <p><span>申报信息锁定</span>{{ info.baseInfoLocked ? '已锁定' : '未锁定' }}</p>
          <p><span>发行信息完整性</span>{{ info.issueCompleteFlag === 1 ? '完整' : '未完整' }}</p>
        </div>
      </section>

      <section class="yd-card yd-issue__complete">
        <div class="yd-issue__complete-head">
          <h3 class="yd-issue__summary-title">完整性校验</h3>
          <span class="yd-issue__hint">
            已完成 {{ completeness?.completedCount ?? 0 }} / {{ completeness?.totalCount ?? 0 }} 项
          </span>
        </div>
        <YdProgress
          :percentage="completePercent"
          :status="completeness?.complete ? 'success' : 'warning'"
          :stroke-width="10"
        />
        <ul v-if="completeness && completeness.items && completeness.items.length > 0" class="yd-issue__incomplete">
          <li v-for="item in completeness.items" :key="item.fieldCode">
            <YdTag :text="item.groupName ?? '未分组'" type="info" />
            <span class="yd-issue__incomplete-name">{{ item.fieldName }}</span>
            <span class="yd-issue__incomplete-msg">{{ item.message ?? item.reason }}</span>
          </li>
        </ul>
        <p v-else class="yd-issue__hint">校验通过，未发现未完成项。</p>
        <div class="yd-issue__actions">
          <button type="button" class="yd-btn" @click="refreshCompleteness">重新校验</button>
        </div>
      </section>

      <StandardFormPage
        ref="formRef"
        :groups="groups"
        :submitting="submitting"
        :saving-draft="savingDraft"
        submit-text="提交发行审批"
        draft-text="保存发行信息"
        :show-cancel="false"
        @submit="handleSubmit"
        @draft="handleSave"
      >
        <template v-for="group in groups" :key="group.key" #[`group-${group.key}`]>
          <label v-for="field in group.fields" :key="field.fieldCode" class="yd-field">
            <span class="yd-field__label">
              {{ field.fieldName }}<span v-if="field.requiredFlag === 1" class="yd-field__required">*</span>
            </span>
            <input
              v-model="fieldValues[field.fieldCode]"
              class="yd-control"
              :inputmode="field.dataType === 'NUMBER' || field.dataType === 'RATE' ? 'decimal' : 'text'"
              :placeholder="`请输入${field.fieldName}`"
            />
            <span class="yd-field__desc">{{ field.fieldCode }} · {{ field.dataType }}</span>
          </label>
        </template>
      </StandardFormPage>

      <section class="yd-card yd-issue__attachments">
        <div class="yd-issue__complete-head">
          <h3 class="yd-issue__summary-title">附件清单</h3>
          <div class="yd-issue__actions">
            <button type="button" class="yd-btn" @click="openUpload">上传附件</button>
            <button
              v-permission="'PRODUCT_ISSUE_ATTACHMENT_GENERATE_ALL'"
              type="button"
              class="yd-btn yd-btn--primary"
              @click="generateAll"
            >
              一键生成全部附件
            </button>
          </div>
        </div>
        <table class="yd-table">
          <thead>
            <tr>
              <th>附件编码</th>
              <th>附件名称</th>
              <th>是否必需</th>
              <th>是否可生成</th>
              <th>当前文件 ID</th>
              <th>来源</th>
              <th>最近更新</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in info.attachments" :key="item.attachCode">
              <td>{{ item.attachCode }}</td>
              <td>{{ item.attachName }}</td>
              <td>{{ item.requiredFlag === 1 ? '必需' : '可选' }}</td>
              <td>{{ item.generableFlag === 1 ? '可生成' : '仅上传' }}</td>
              <td>{{ item.fileId ?? '—' }}</td>
              <td>{{ item.sourceType ?? '—' }}</td>
              <td>{{ formatDateTime(item.updateTime) }}</td>
              <td class="yd-issue__row-actions">
                <button
                  v-if="item.generableFlag === 1"
                  v-permission="'PRODUCT_ISSUE_ATTACHMENT_GENERATE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="generateOne(item)"
                >
                  生成
                </button>
              </td>
            </tr>
            <tr v-if="info.attachments.length === 0">
              <td colspan="8" class="yd-issue__empty">该产品类型未配置附件</td>
            </tr>
          </tbody>
        </table>
      </section>
    </template>

    <section v-else-if="!loading" class="yd-issue__placeholder">
      请选择需要补充发行信息的产品；也可从产品台账的「发行补充」入口进入。
    </section>

    <YdDialog v-model:visible="batchVisible" title="附件生成批次" :width="760" :show-footer="false">
      <div v-if="batch" class="yd-issue__batch">
        <div class="yd-issue__summary-grid">
          <p><span>批次号</span>{{ batch.batchNo }}</p>
          <p><span>批次状态</span>{{ GEN_BATCH_STATUS_LABELS[batch.status] ?? batch.status }}</p>
          <p><span>成功 / 失败</span>{{ batch.successCount }} / {{ batch.failCount }}</p>
          <p><span>开始时间</span>{{ formatDateTime(batch.startTime) }}</p>
          <p><span>结束时间</span>{{ formatDateTime(batch.endTime) }}</p>
        </div>
        <YdProgress
          :percentage="batch.totalCount === 0 ? 0 : Math.round(((batch.successCount + batch.failCount) / batch.totalCount) * 100)"
          :status="batch.status === 'FAILED' ? 'danger' : batch.status === 'PARTIAL' ? 'warning' : 'success'"
        />
        <table class="yd-table">
          <thead>
            <tr>
              <th>附件编码</th>
              <th>状态</th>
              <th>文件 ID</th>
              <th>失败原因</th>
              <th>重试次数</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="detail in batch.details ?? []" :key="detail.id">
              <td>{{ detail.attachCode ?? '—' }}</td>
              <td>{{ detail.status }}</td>
              <td>{{ detail.fileId ?? '—' }}</td>
              <td>{{ detail.failReason ?? '—' }}</td>
              <td>{{ detail.retryCount ?? 0 }}</td>
            </tr>
            <tr v-if="!batch.details || batch.details.length === 0">
              <td colspan="5" class="yd-issue__empty">批次执行中，暂无明细</td>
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
            续生成
          </button>
        </div>
      </div>
    </YdDialog>

    <YdDialog v-model:visible="uploadVisible" title="上传附件" :width="620" :show-footer="false">
      <div class="yd-form-grid">
        <label class="yd-field">
          <span class="yd-field__label">附件类型<span class="yd-field__required">*</span></span>
          <YdSelect v-model="uploadAttachCode" :options="uploadableOptions" placeholder="仅可上传类附件" />
          <span class="yd-field__desc">可生成类附件请使用「生成」，生成失败可续生成</span>
        </label>
        <label class="yd-field">
          <span class="yd-field__label">附件文件</span>
          <input
            type="file"
            class="yd-control"
            :disabled="uploading || uploadAttachCode === null"
            @change="handleUploadFile"
          />
        </label>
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
.yd-issue__complete,
.yd-issue__attachments {
  padding: 14px 16px;
}

.yd-issue__summary-head,
.yd-issue__complete-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.yd-issue__summary-title {
  font-size: 13px;
  font-weight: 600;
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
  min-width: 90px;
  color: var(--yd-text-tertiary);
}

.yd-issue__incomplete {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 10px;
  padding: 0;
  list-style: none;
  font-size: 12px;
}

.yd-issue__incomplete > li {
  display: flex;
  align-items: center;
  gap: 8px;
}

.yd-issue__incomplete-name {
  min-width: 140px;
  font-weight: 600;
}

.yd-issue__incomplete-msg {
  color: var(--yd-text-secondary);
}

.yd-issue__actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.yd-issue__hint {
  color: var(--yd-text-tertiary);
  font-size: 12px;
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
</style>
