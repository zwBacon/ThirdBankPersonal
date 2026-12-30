<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { deptApi, type SysDeptVO } from '@/configservice/api/dept'
import { orgApi, type SysOrgVO } from '@/configservice/api/org'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdAddButton,
  YdConfirmDialog,
  YdDialog,
  YdNumberInput,
  YdSelect,
  YdTag,
  YdTextarea,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDateTime, isEnabled, statusText } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 部门管理（《配置中心 · 组织结构》8.2）。
 * 部门归属内部机构，按机构筛选；被岗位或用户引用时仅可停用。
 */
const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const query = reactive({
  orgId: null as SelectValue | null,
  deptCode: '',
  deptName: '',
  status: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<SysDeptVO[]>([])
const total = ref(0)

/** 内部机构下拉：部门只能挂在内部机构下 */
const orgs = ref<SysOrgVO[]>([])
const orgOptions = computed<SelectOption[]>(() => {
  const list: SelectOption[] = []
  const walk = (nodes: SysOrgVO[]) => {
    nodes.forEach((node) => {
      list.push({ label: node.orgName, value: node.id, disabled: !isEnabled(node.status) })
      walk(node.children ?? [])
    })
  }
  walk(orgs.value)
  return list
})

async function loadOrgs() {
  orgs.value = await orgApi.tree({ orgType: 'INTERNAL' })
}

async function load() {
  loading.value = true
  try {
    const page = await deptApi.page({
      orgId: query.orgId === null ? undefined : Number(query.orgId),
      deptCode: query.deptCode || undefined,
      deptName: query.deptName || undefined,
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

function handleSearch() {
  query.pageNum = 1
  load()
}

function handleReset() {
  query.orgId = null
  query.deptCode = ''
  query.deptName = ''
  query.status = null
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/* ==================== 新增 / 修改 ==================== */
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const form = reactive({
  deptCode: '',
  deptName: '',
  orgId: null as SelectValue | null,
  sortNo: null as number | null,
  remark: '',
  version: undefined as number | undefined,
})

const formGroups = [{ key: 'base', title: '部门信息' }]

const formRules: FormRules = {
  deptCode: [{ required: true, message: '请输入部门编码' }],
  deptName: [{ required: true, message: '请输入部门名称' }],
  orgId: [{ required: true, message: '请选择所属机构' }],
}

function openCreate() {
  editingId.value = null
  form.deptCode = ''
  form.deptName = ''
  form.orgId = query.orgId
  form.sortNo = null
  form.remark = ''
  form.version = undefined
  dialogVisible.value = true
}

function openEdit(row: SysDeptVO) {
  editingId.value = row.id
  form.deptCode = row.deptCode
  form.deptName = row.deptName
  form.orgId = row.orgId
  form.sortNo = row.sortNo
  form.remark = row.remark ?? ''
  form.version = row.version
  dialogVisible.value = true
}

async function handleSubmit() {
  const result = formRef.value?.validate({
    deptCode: form.deptCode,
    deptName: form.deptName,
    orgId: form.orgId,
  })
  if (!result?.valid) return

  submitting.value = true
  try {
    const payload = {
      deptCode: form.deptCode,
      deptName: form.deptName,
      orgId: form.orgId === null ? null : Number(form.orgId),
      sortNo: form.sortNo,
      remark: form.remark || undefined,
      version: form.version,
    }
    if (editingId.value === null) {
      await deptApi.add(payload)
      message.success('部门新增成功')
    } else {
      await deptApi.update(editingId.value, payload)
      message.success('部门修改成功')
    }
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

/* ==================== 启停 / 删除 ==================== */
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

function toggleStatus(row: SysDeptVO) {
  if (isEnabled(row.status)) {
    askConfirm('停用部门', `确认停用部门「${row.deptName}」？`, true, async () => {
      await deptApi.disable(row.id)
      message.success('部门已停用')
      await load()
    })
    return
  }
  askConfirm('启用部门', `确认启用部门「${row.deptName}」？`, false, async () => {
    await deptApi.enable(row.id)
    message.success('部门已启用')
    await load()
  })
}

function removeDept(row: SysDeptVO) {
  askConfirm('删除部门', `确认删除部门「${row.deptName}」？被岗位或用户引用时仅可停用。`, true, async () => {
    await deptApi.remove(row.id)
    message.success('部门已删除')
    await load()
  })
}

onMounted(async () => {
  await Promise.all([loadOrgs(), load()])
})
</script>

<template>
  <StandardListPage
    title="部门管理"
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
        <span class="yd-field__label">所属机构</span>
        <YdSelect v-model="query.orgId" :options="orgOptions" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">部门编码</span>
        <input v-model="query.deptCode" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">部门名称</span>
        <input v-model="query.deptName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdAddButton v-permission="'CONFIG_ORG_DEPT_CREATE'" text="新增部门" @click="openCreate" />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>部门编码</th>
            <th>部门名称</th>
            <th>所属机构</th>
            <th>排序</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.deptCode }}</td>
            <td>{{ row.deptName }}</td>
            <td>{{ row.orgName }}</td>
            <td>{{ row.sortNo }}</td>
            <td>
              <YdTag :text="statusText(row.status)" :type="isEnabled(row.status) ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.updateTime) }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_ORG_DEPT_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openEdit(row)"
              >
                修改
              </button>
              <button
                v-permission="['CONFIG_ORG_DEPT_ENABLE', 'CONFIG_ORG_DEPT_DISABLE']"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="toggleStatus(row)"
              >
                {{ isEnabled(row.status) ? '停用' : '启用' }}
              </button>
              <button
                v-permission="'CONFIG_ORG_DEPT_DELETE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="removeDept(row)"
              >
                删除
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="7" class="yd-list-page__empty-cell">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog
    v-model:visible="dialogVisible"
    :title="editingId === null ? '新增部门' : '修改部门'"
    :width="560"
    :show-footer="false"
  >
    <StandardFormPage
      ref="formRef"
      :groups="formGroups"
      :rules="formRules"
      :submitting="submitting"
      :show-draft="false"
      :show-cancel="true"
      @submit="handleSubmit"
      @cancel="dialogVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">部门编码<span class="yd-field__required">*</span></span>
            <input v-model="form.deptCode" class="yd-control" placeholder="全局唯一" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">部门名称<span class="yd-field__required">*</span></span>
            <input v-model="form.deptName" class="yd-control" placeholder="同一机构内唯一" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">所属机构<span class="yd-field__required">*</span></span>
            <YdSelect v-model="form.orgId" :options="orgOptions" placeholder="请选择内部机构" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">排序号</span>
            <YdNumberInput v-model="form.sortNo" :min="0" placeholder="数值越小越靠前" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="form.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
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
</template>

<style scoped>
.yd-list-page__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
}

.yd-list-page__empty-cell {
  padding: 28px 0;
  color: var(--yd-text-tertiary);
  text-align: center;
}
</style>
