<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  platformFileApi,
  type FileVersionVO,
  type FileVO,
} from '@/common/api/file'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdConfirmDialog,
  YdDialog,
  YdTag,
  YdTextarea,
} from '@/common/components'
import { downloadWithAuth, openPresigned } from '@/common/utils/download'
import { formatDateTime, statusText } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 产品中心 · 公共底座 · 文件柜（《平台能力》9.6、R-031、R-032）。
 * 文件按模块、业务类型与业务对象归属；同名文件生成新版本，被业务绑定的文件不可删除。
 */
const query = reactive({
  fileName: '',
  fileCode: '',
  fileType: '',
  category: '',
  bizType: '',
  bizId: '',
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<FileVO[]>([])
const total = ref(0)

async function load() {
  loading.value = true
  try {
    const page = await platformFileApi.page({
      fileName: query.fileName || undefined,
      fileCode: query.fileCode || undefined,
      fileType: query.fileType || undefined,
      category: query.category || undefined,
      bizType: query.bizType || undefined,
      bizId: query.bizId || undefined,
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
  query.fileName = ''
  query.fileCode = ''
  query.fileType = ''
  query.category = ''
  query.bizType = ''
  query.bizId = ''
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/* ==================== 上传 ==================== */
const uploadVisible = ref(false)
const uploading = ref(false)
const uploadFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const uploadForm = reactive({
  fileCode: '',
  fileType: '',
  bizType: '',
  bizId: '',
  bizNo: '',
  category: '',
  remark: '',
  file: null as File | null,
})

const uploadGroups = [{ key: 'base', title: '文件信息' }]

const uploadRules: FormRules = {
  bizType: [{ required: true, message: '请输入业务类型' }],
  bizId: [{ required: true, message: '请输入业务对象 ID' }],
}

function openUpload() {
  uploadForm.fileCode = ''
  uploadForm.fileType = ''
  uploadForm.bizType = 'PRODUCT'
  uploadForm.bizId = ''
  uploadForm.bizNo = ''
  uploadForm.category = ''
  uploadForm.remark = ''
  uploadForm.file = null
  uploadVisible.value = true
}

function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  uploadForm.file = input.files?.[0] ?? null
}

async function handleUpload() {
  const result = uploadFormRef.value?.validate({ bizType: uploadForm.bizType, bizId: uploadForm.bizId })
  if (!result?.valid) return
  if (!uploadForm.file) {
    message.warning('请选择要上传的文件')
    return
  }

  uploading.value = true
  try {
    await platformFileApi.upload(
      {
        fileCode: uploadForm.fileCode || undefined,
        fileType: uploadForm.fileType || undefined,
        bizType: uploadForm.bizType,
        bizId: uploadForm.bizId,
        bizNo: uploadForm.bizNo || undefined,
        category: uploadForm.category || undefined,
        remark: uploadForm.remark || undefined,
      },
      uploadForm.file,
    )
    message.success('文件上传成功')
    uploadVisible.value = false
    await load()
  } finally {
    uploading.value = false
  }
}

/* ==================== 下载 / 预览 ==================== */
async function handleDownload(row: FileVO) {
  await downloadWithAuth(`/config/platform/file/${row.id}/download`, undefined, row.fileName)
}

async function handlePreview(row: FileVO) {
  const presign = await platformFileApi.preview(row.id)
  openPresigned(presign.url)
}

/* ==================== 版本 ==================== */
const versionVisible = ref(false)
const versionLoading = ref(false)
const versions = ref<FileVersionVO[]>([])
const versionFile = ref<FileVO | null>(null)

async function openVersions(row: FileVO) {
  versionFile.value = row
  versionVisible.value = true
  versionLoading.value = true
  try {
    versions.value = await platformFileApi.versions(row.id)
  } finally {
    versionLoading.value = false
  }
}

async function downloadVersion(version: FileVersionVO) {
  if (!versionFile.value) return
  await downloadWithAuth(
    `/config/platform/file/${versionFile.value.id}/download`,
    { versionNo: version.versionNo },
    version.fileName,
  )
}

/* ==================== 归类 ==================== */
const classifyVisible = ref(false)
const classifySubmitting = ref(false)
const classifyFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)
const classifyTarget = ref<FileVO | null>(null)
const classifyForm = reactive({ category: '', remark: '' })

const classifyGroups = [{ key: 'base', title: '归类分档' }]
const classifyRules: FormRules = {
  category: [{ required: true, message: '请输入归类' }],
}

function openClassify(row: FileVO) {
  classifyTarget.value = row
  classifyForm.category = row.category ?? ''
  classifyForm.remark = row.remark ?? ''
  classifyVisible.value = true
}

async function handleClassify() {
  const result = classifyFormRef.value?.validate({ category: classifyForm.category })
  if (!result?.valid || !classifyTarget.value) return

  classifySubmitting.value = true
  try {
    await platformFileApi.classify(classifyTarget.value.id, classifyForm.category, classifyForm.remark || undefined)
    message.success('文件归类已保存')
    classifyVisible.value = false
    await load()
  } finally {
    classifySubmitting.value = false
  }
}

/* ==================== 删除 ==================== */
const confirmVisible = ref(false)
const confirmContent = ref('')
const confirmDanger = ref(true)
const confirming = ref(false)
let confirmAction: (() => Promise<void>) | null = null

function askConfirm(content: string, danger: boolean, action: () => Promise<void>) {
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

function removeFile(row: FileVO) {
  askConfirm(`确认删除文件「${row.fileName}」？被业务引用的文件不可删除。`, true, async () => {
    await platformFileApi.remove(row.id)
    message.success('文件已删除')
    await load()
  })
}

/** 文件类型取值提示：后端接受 UPLOADED / GENERATED / TEMPLATE */
const FILE_TYPE_HINT = 'UPLOADED / GENERATED / TEMPLATE'

onMounted(load)
</script>

<template>
  <StandardListPage
    title="文件柜"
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
        <span class="yd-field__label">文件名</span>
        <input v-model="query.fileName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">文件编码</span>
        <input v-model="query.fileCode" class="yd-control" placeholder="精确匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">文件类型</span>
        <input v-model="query.fileType" class="yd-control" placeholder="UPLOADED / GENERATED / TEMPLATE" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">归类</span>
        <input v-model="query.category" class="yd-control" placeholder="归类/分档" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">业务类型</span>
        <input v-model="query.bizType" class="yd-control" placeholder="业务类型" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">业务对象 ID</span>
        <input v-model="query.bizId" class="yd-control" placeholder="业务对象 ID" />
      </label>
    </template>

    <template #actions>
      <button v-permission="'CONFIG_PLATFORM_FILE_UPLOAD'" type="button" class="yd-btn yd-btn--primary" @click="openUpload">
        上传文件
      </button>
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>文件名</th>
            <th>文件编码</th>
            <th>文件类型</th>
            <th>后缀</th>
            <th>大小（字节）</th>
            <th>归类</th>
            <th>当前版本</th>
            <th>状态</th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.fileName }}</td>
            <td>{{ row.fileCode }}</td>
            <td>{{ row.fileType ?? '—' }}</td>
            <td>{{ row.fileSuffix ?? '—' }}</td>
            <td>{{ row.sizeBytes ?? '—' }}</td>
            <td>{{ row.category ?? '—' }}</td>
            <td>V{{ row.currentVersion }}</td>
            <td>
              <YdTag :text="statusText(row.status)" :type="row.status === 'ENABLED' ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.createTime) }}</td>
            <td class="yd-file__row-actions">
              <button
                v-permission="'CONFIG_PLATFORM_FILE_DOWNLOAD'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="handleDownload(row)"
              >
                下载
              </button>
              <button
                v-permission="'CONFIG_PLATFORM_FILE_PREVIEW'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="handlePreview(row)"
              >
                预览
              </button>
              <button
                v-permission="'CONFIG_PLATFORM_FILE_VERSIONS'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openVersions(row)"
              >
                版本
              </button>
              <button
                v-permission="'CONFIG_PLATFORM_FILE_CLASSIFY'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openClassify(row)"
              >
                归类
              </button>
              <button
                v-permission="'CONFIG_PLATFORM_FILE_DELETE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="removeFile(row)"
              >
                删除
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="10" class="yd-file__empty">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog v-model:visible="uploadVisible" title="上传文件" :width="680" :show-footer="false">
    <StandardFormPage
      ref="uploadFormRef"
      :groups="uploadGroups"
      :rules="uploadRules"
      :submitting="uploading"
      :show-draft="false"
      :show-cancel="true"
      submit-text="上传"
      @submit="handleUpload"
      @cancel="uploadVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">业务类型<span class="yd-field__required">*</span></span>
            <input v-model="uploadForm.bizType" class="yd-control" placeholder="如 PRODUCT" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">业务对象 ID<span class="yd-field__required">*</span></span>
            <input v-model="uploadForm.bizId" class="yd-control" placeholder="业务对象主键" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">业务对象编号</span>
            <input v-model="uploadForm.bizNo" class="yd-control" placeholder="业务编号" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">文件编码</span>
            <input v-model="uploadForm.fileCode" class="yd-control" placeholder="相同编码生成新版本" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">文件类型</span>
            <input v-model="uploadForm.fileType" class="yd-control" :placeholder="FILE_TYPE_HINT" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">归类</span>
            <input v-model="uploadForm.category" class="yd-control" placeholder="归类/分档" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">文件<span class="yd-field__required">*</span></span>
            <input type="file" class="yd-control" @change="handleFileChange" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="uploadForm.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdDialog
    v-model:visible="versionVisible"
    :title="`文件版本 · ${versionFile?.fileName ?? ''}`"
    :width="820"
    :show-footer="false"
  >
    <div v-if="versionLoading" class="yd-file__empty">加载中…</div>
    <table v-else class="yd-table">
      <thead>
        <tr>
          <th>版本</th>
          <th>文件名</th>
          <th>大小（字节）</th>
          <th>摘要</th>
          <th>创建时间</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="version in versions" :key="version.id">
          <td>V{{ version.versionNo }}</td>
          <td>{{ version.fileName }}</td>
          <td>{{ version.sizeBytes ?? '—' }}</td>
          <td>{{ version.fileHash ?? '—' }}</td>
          <td>{{ formatDateTime(version.createTime) }}</td>
          <td>
            <button
              v-permission="'CONFIG_PLATFORM_FILE_DOWNLOAD'"
              type="button"
              class="yd-btn yd-btn--text yd-btn--sm"
              @click="downloadVersion(version)"
            >
              下载
            </button>
          </td>
        </tr>
        <tr v-if="versions.length === 0">
          <td colspan="6" class="yd-file__empty">暂无版本记录</td>
        </tr>
      </tbody>
    </table>
  </YdDialog>

  <YdDialog v-model:visible="classifyVisible" title="归类分档" :width="560" :show-footer="false">
    <StandardFormPage
      ref="classifyFormRef"
      :groups="classifyGroups"
      :rules="classifyRules"
      :submitting="classifySubmitting"
      :show-draft="false"
      :show-cancel="true"
      @submit="handleClassify"
      @cancel="classifyVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">归类<span class="yd-field__required">*</span></span>
            <input v-model="classifyForm.category" class="yd-control" placeholder="归类/分档" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="classifyForm.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdConfirmDialog
    v-model:visible="confirmVisible"
    title="删除文件"
    :content="confirmContent"
    :type="confirmDanger ? 'danger' : 'warning'"
    :loading="confirming"
    @confirm="handleConfirm"
  />
</template>

<style scoped>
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

.yd-form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 14px;
}
</style>
