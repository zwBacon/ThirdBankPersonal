<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { approvalDelegateApi, type DelegateVO } from '@/common/api/approval'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdConfirmDialog,
  YdDatePicker,
  YdDialog,
  YdNumberInput,
  YdSelect,
  YdTag,
  YdTextarea,
  type ControlStatus,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { message } from '@/common/utils/message'

/**
 * 审批委托（《产品中心》11.1「审批中心」复用《平台能力》10.4）。
 * 委托期内任务同时可由被委托人处理；委托不得形成环，成环由后端校验拒绝（31023）。
 */
const MODULE_CODE = 'PRODUCT'

/** 业务类型：与 product-service 提交审批时的 bizType 一致，留空表示全部业务类型 */
const BIZ_TYPE_LABELS: Record<string, string> = {
  PRODUCT_DECLARE: '产品申报',
  PRODUCT_ISSUE: '产品发行',
  PRODUCT_CHANGE: '产品变更',
}

/** 委托状态：plt_approval_delegate.status */
const DELEGATE_STATUS_LABELS: Record<string, string> = {
  ENABLED: '生效',
  DISABLED: '停用',
  REVOKED: '已撤销',
}

const BIZ_TYPE_OPTIONS: SelectOption[] = Object.entries(BIZ_TYPE_LABELS).map(([value, label]) => ({
  value,
  label,
}))

function bizTypeText(bizType: string | null): string {
  if (!bizType) return '全部业务类型'
  return BIZ_TYPE_LABELS[bizType] ?? bizType
}

function delegateStatusText(status: string): string {
  return DELEGATE_STATUS_LABELS[status] ?? status
}

function delegateStatusType(status: string): ControlStatus {
  if (status === 'ENABLED') return 'success'
  if (status === 'REVOKED') return 'info'
  return 'default'
}

/* ==================== 委托清单 ==================== */
const loading = ref(false)
const rows = ref<DelegateVO[]>([])

async function load() {
  loading.value = true
  try {
    rows.value = await approvalDelegateApi.list(MODULE_CODE)
  } finally {
    loading.value = false
  }
}

/* ==================== 新增委托 ==================== */
const addVisible = ref(false)
const addSubmitting = ref(false)
const addFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const addForm = reactive({
  delegateeId: null as number | null,
  bizType: null as SelectValue | null,
  startDate: '',
  endDate: '',
  remark: '',
})

const addGroups = [{ key: 'delegate', title: '委托信息' }]

const addRules: FormRules = {
  delegateeId: [{ required: true, message: '请填写被委托人用户 ID' }],
  startDate: [{ required: true, message: '请选择生效开始日期' }],
  endDate: [
    { required: true, message: '请选择生效结束日期' },
    { message: '生效结束日期不得早于开始日期', validator: (value) => String(value) >= addForm.startDate },
  ],
}

function openAdd() {
  addForm.delegateeId = null
  addForm.bizType = null
  addForm.startDate = ''
  addForm.endDate = ''
  addForm.remark = ''
  addVisible.value = true
}

async function handleAdd() {
  const result = addFormRef.value?.validate({
    delegateeId: addForm.delegateeId,
    startDate: addForm.startDate,
    endDate: addForm.endDate,
  })
  if (!result?.valid) return

  addSubmitting.value = true
  try {
    await approvalDelegateApi.add({
      delegateeId: Number(addForm.delegateeId),
      bizType: addForm.bizType === null ? undefined : String(addForm.bizType),
      startDate: addForm.startDate,
      endDate: addForm.endDate,
      remark: addForm.remark || undefined,
    })
    message.success('委托已创建')
    addVisible.value = false
    await load()
  } finally {
    addSubmitting.value = false
  }
}

/* ==================== 修改委托 ==================== */
const editVisible = ref(false)
const editSubmitting = ref(false)
const editFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const editForm = reactive({
  id: null as number | null,
  delegatorName: '',
  delegateeName: '',
  bizType: null as SelectValue | null,
  startDate: '',
  endDate: '',
  version: 0,
})

const editGroups = [{ key: 'delegate', title: '委托期限与业务类型' }]

const editRules: FormRules = {
  startDate: [{ required: true, message: '请选择生效开始日期' }],
  endDate: [
    { required: true, message: '请选择生效结束日期' },
    { message: '生效结束日期不得早于开始日期', validator: (value) => String(value) >= editForm.startDate },
  ],
}

function openEdit(row: DelegateVO) {
  editForm.id = row.id
  editForm.delegatorName = row.delegatorName ?? '—'
  editForm.delegateeName = row.delegateeName ?? '—'
  editForm.bizType = row.bizType
  editForm.startDate = row.startDate
  editForm.endDate = row.endDate
  editForm.version = row.version
  editVisible.value = true
}

async function handleEdit() {
  const id = editForm.id
  if (id === null) return
  const result = editFormRef.value?.validate({
    startDate: editForm.startDate,
    endDate: editForm.endDate,
  })
  if (!result?.valid) return

  editSubmitting.value = true
  try {
    await approvalDelegateApi.update(id, {
      bizType: editForm.bizType === null ? undefined : String(editForm.bizType),
      startDate: editForm.startDate,
      endDate: editForm.endDate,
      version: editForm.version,
    })
    message.success('委托已修改')
    editVisible.value = false
    await load()
  } finally {
    editSubmitting.value = false
  }
}

/* ==================== 撤销委托 ==================== */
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

function revoke(row: DelegateVO) {
  askConfirm(
    '撤销委托',
    `确认撤销「${row.delegatorName ?? '—'} → ${row.delegateeName ?? '—'}」的委托？撤销后委托期内被委托人不再具备处理权限。`,
    true,
    async () => {
      await approvalDelegateApi.revoke(row.id)
      message.success('委托已撤销')
      await load()
    },
  )
}

onMounted(load)
</script>

<template>
  <div class="yd-delegate">
    <p class="yd-delegate__notice">
      委托期内任务同时可由被委托人处理，委托人本人仍可审批；委托链不得形成环，由后端校验拒绝；用户停用前须完成在途任务交接。
    </p>

    <StandardListPage
      title="审批委托"
      :total="rows.length"
      :loading="loading"
      :show-pagination="false"
    >
      <template #actions>
        <button
          v-permission="'CONFIG_PLATFORM_APPROVAL_DELEGATE_QUERY'"
          type="button"
          class="yd-btn"
          :disabled="loading"
          @click="load"
        >
          {{ loading ? '刷新中…' : '刷新' }}
        </button>
        <button
          v-permission="'CONFIG_PLATFORM_APPROVAL_DELEGATE_ADD'"
          type="button"
          class="yd-btn yd-btn--primary"
          @click="openAdd"
        >
          新增委托
        </button>
      </template>

      <template #table>
        <table class="yd-table">
          <thead>
            <tr>
              <th>委托人</th>
              <th>被委托人</th>
              <th>业务类型</th>
              <th>生效起止</th>
              <th>状态</th>
              <th>备注</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.id">
              <td>{{ row.delegatorName ?? '—' }}</td>
              <td>{{ row.delegateeName ?? '—' }}</td>
              <td>{{ bizTypeText(row.bizType) }}</td>
              <td>{{ row.startDate }} 至 {{ row.endDate }}</td>
              <td>
                <YdTag :text="delegateStatusText(row.status)" :type="delegateStatusType(row.status)" />
              </td>
              <td>{{ row.remark ?? '—' }}</td>
              <td class="yd-delegate__row-actions">
                <button
                  v-if="row.status !== 'REVOKED'"
                  v-permission="'CONFIG_PLATFORM_APPROVAL_DELEGATE_UPDATE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openEdit(row)"
                >
                  修改
                </button>
                <button
                  v-if="row.status !== 'REVOKED'"
                  v-permission="'CONFIG_PLATFORM_APPROVAL_DELEGATE_REVOKE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="revoke(row)"
                >
                  撤销
                </button>
              </td>
            </tr>
            <tr v-if="rows.length === 0">
              <td colspan="7" class="yd-delegate__empty">暂无委托</td>
            </tr>
          </tbody>
        </table>
      </template>
    </StandardListPage>

    <YdDialog v-model:visible="addVisible" title="新增审批委托" :width="640" :show-footer="false">
      <StandardFormPage
        ref="addFormRef"
        :groups="addGroups"
        :rules="addRules"
        :submitting="addSubmitting"
        :show-draft="false"
        :show-cancel="true"
        submit-text="创建委托"
        @submit="handleAdd"
        @cancel="addVisible = false"
      >
        <template #group-delegate>
          <label class="yd-field">
            <span class="yd-field__label">被委托人用户 ID<span class="yd-field__required">*</span></span>
            <YdNumberInput v-model="addForm.delegateeId" :min="1" placeholder="被委托人 userId" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">业务类型</span>
            <YdSelect v-model="addForm.bizType" :options="BIZ_TYPE_OPTIONS" clearable placeholder="全部业务类型" />
            <span class="yd-field__desc">留空表示委托全部业务类型</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">生效开始日期<span class="yd-field__required">*</span></span>
            <YdDatePicker v-model="addForm.startDate" placeholder="请选择开始日期" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">生效结束日期<span class="yd-field__required">*</span></span>
            <YdDatePicker v-model="addForm.endDate" :min="addForm.startDate" placeholder="请选择结束日期" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="addForm.remark" :rows="2" :maxlength="500" placeholder="委托说明" />
          </label>
        </template>
      </StandardFormPage>
    </YdDialog>

    <YdDialog v-model:visible="editVisible" title="修改审批委托" :width="640" :show-footer="false">
      <StandardFormPage
        ref="editFormRef"
        :groups="editGroups"
        :rules="editRules"
        :submitting="editSubmitting"
        :show-draft="false"
        :show-cancel="true"
        submit-text="保存修改"
        @submit="handleEdit"
        @cancel="editVisible = false"
      >
        <template #group-delegate>
          <p class="yd-delegate__readonly">委托人：{{ editForm.delegatorName }}</p>
          <p class="yd-delegate__readonly">被委托人：{{ editForm.delegateeName }}</p>
          <label class="yd-field">
            <span class="yd-field__label">业务类型</span>
            <YdSelect v-model="editForm.bizType" :options="BIZ_TYPE_OPTIONS" clearable placeholder="全部业务类型" />
            <span class="yd-field__desc">留空表示委托全部业务类型</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">生效开始日期<span class="yd-field__required">*</span></span>
            <YdDatePicker v-model="editForm.startDate" placeholder="请选择开始日期" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">生效结束日期<span class="yd-field__required">*</span></span>
            <YdDatePicker v-model="editForm.endDate" :min="editForm.startDate" placeholder="请选择结束日期" />
          </label>
        </template>
      </StandardFormPage>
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
.yd-delegate {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-delegate__notice {
  padding: 10px 14px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-subtle);
  color: var(--yd-text-secondary);
  font-size: 12px;
  line-height: 1.6;
}

.yd-delegate__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
}

.yd-delegate__empty {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-delegate__readonly {
  color: var(--yd-text-secondary);
  font-size: 12px;
}
</style>
