<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { deptApi, type SysDeptVO } from '@/configservice/api/dept'
import { orgApi, type SysOrgVO } from '@/configservice/api/org'
import { positionApi, type SysPositionVO } from '@/configservice/api/position'
import { roleApi, type SysRoleVO } from '@/configservice/api/role'
import { userApi, type SysUserVO } from '@/configservice/api/user'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdAddButton,
  YdConfirmDialog,
  YdDialog,
  YdMultiSelect,
  YdRadioGroup,
  YdSelect,
  YdTag,
  YdTextarea,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDateTime, isEnabled, statusText } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 用户管理（《配置中心 · 组织结构》8.5）。
 * 用户必须四要素齐全：机构、部门、岗位、岗位角色；停用前须完成离岗交接。
 */
const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const APPROVAL_OPTIONS: SelectOption[] = [
  { label: '具备审批资格', value: 1 },
  { label: '不具备', value: 0 },
]

const query = reactive({
  orgId: null as SelectValue | null,
  deptId: null as SelectValue | null,
  username: '',
  realName: '',
  status: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<SysUserVO[]>([])
const total = ref(0)

const orgs = ref<SysOrgVO[]>([])
const queryDepts = ref<SysDeptVO[]>([])
const formDepts = ref<SysDeptVO[]>([])
const formPositions = ref<SysPositionVO[]>([])
const roles = ref<SysRoleVO[]>([])

const orgOptions = computed<SelectOption[]>(() =>
  orgs.value.map((item) => ({ label: item.orgName, value: item.id, disabled: !isEnabled(item.status) })),
)

const queryDeptOptions = computed<SelectOption[]>(() =>
  queryDepts.value.map((item) => ({ label: item.deptName, value: item.id, disabled: !isEnabled(item.status) })),
)

const formDeptOptions = computed<SelectOption[]>(() =>
  formDepts.value.map((item) => ({ label: item.deptName, value: item.id, disabled: !isEnabled(item.status) })),
)

const formPositionOptions = computed<SelectOption[]>(() =>
  formPositions.value.map((item) => ({
    label: `${item.positionName}（${item.roleName}）`,
    value: item.id,
    disabled: !isEnabled(item.status),
  })),
)

const extraRoleOptions = computed<SelectOption[]>(() =>
  roles.value.map((item) => ({ label: `${item.roleName}（${item.roleCode}）`, value: item.id })),
)

async function loadOrgs() {
  orgs.value = await orgApi.tree({ orgType: 'INTERNAL' })
}

async function loadDepts(target: typeof queryDepts, orgId: number | null) {
  if (orgId === null) {
    target.value = []
    return
  }
  const page = await deptApi.page({ orgId, pageNum: 1, pageSize: 200 })
  target.value = page.records
}

async function loadPositions(deptId: number | null) {
  if (deptId === null) {
    formPositions.value = []
    return
  }
  const page = await positionApi.page({ deptId, status: 'ENABLED', pageNum: 1, pageSize: 200 })
  formPositions.value = page.records
}

async function loadRoles() {
  const page = await roleApi.page({ status: 'ENABLED', pageNum: 1, pageSize: 200 })
  roles.value = page.records
}

async function load() {
  loading.value = true
  try {
    const page = await userApi.page({
      orgId: query.orgId === null ? undefined : Number(query.orgId),
      deptId: query.deptId === null ? undefined : Number(query.deptId),
      username: query.username || undefined,
      realName: query.realName || undefined,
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
  query.deptId = null
  query.username = ''
  query.realName = ''
  query.status = null
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

async function handleQueryOrgChange() {
  query.deptId = null
  await loadDepts(queryDepts, query.orgId === null ? null : Number(query.orgId))
}

/* ==================== 新增 / 修改 ==================== */
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const form = reactive({
  username: '',
  realName: '',
  orgId: null as SelectValue | null,
  deptId: null as SelectValue | null,
  positionId: null as SelectValue | null,
  extraRoleIds: [] as SelectValue[],
  mobile: '',
  email: '',
  phone: '',
  address: '',
  avatar: '',
  approvalEnabled: 0 as SelectValue,
  remark: '',
  version: undefined as number | undefined,
})

const formGroups = [
  { key: 'base', title: '基本信息' },
  { key: 'contact', title: '联系方式' },
]

const formRules: FormRules = {
  username: [{ required: true, message: '请输入用户名' }],
  realName: [{ required: true, message: '请输入姓名' }],
  orgId: [{ required: true, message: '请选择所属机构' }],
  deptId: [{ required: true, message: '请选择所属部门' }],
  positionId: [{ required: true, message: '请选择所属岗位' }],
  email: [
    {
      message: '邮箱格式不正确',
      validator: (value) => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(String(value)),
    },
  ],
}

async function handleFormOrgChange() {
  form.deptId = null
  form.positionId = null
  formPositions.value = []
  await loadDepts(formDepts, form.orgId === null ? null : Number(form.orgId))
}

async function handleFormDeptChange() {
  form.positionId = null
  await loadPositions(form.deptId === null ? null : Number(form.deptId))
}

async function openCreate() {
  editingId.value = null
  form.username = ''
  form.realName = ''
  form.orgId = query.orgId
  form.deptId = query.deptId
  form.positionId = null
  form.extraRoleIds = []
  form.mobile = ''
  form.email = ''
  form.phone = ''
  form.address = ''
  form.avatar = ''
  form.approvalEnabled = 0
  form.remark = ''
  form.version = undefined
  await Promise.all([
    loadDepts(formDepts, form.orgId === null ? null : Number(form.orgId)),
    loadPositions(form.deptId === null ? null : Number(form.deptId)),
  ])
  dialogVisible.value = true
}

async function openEdit(row: SysUserVO) {
  editingId.value = row.id
  form.username = row.username
  form.realName = row.realName
  form.orgId = row.orgId
  form.deptId = row.deptId
  form.positionId = row.positionId
  form.extraRoleIds = row.extraRoleIds
  form.mobile = row.mobile ?? ''
  form.email = row.email ?? ''
  form.phone = row.phone ?? ''
  form.address = row.address ?? ''
  form.avatar = row.avatar ?? ''
  form.approvalEnabled = row.approvalEnabled
  form.remark = row.remark ?? ''
  form.version = row.version
  await Promise.all([loadDepts(formDepts, row.orgId), loadPositions(row.deptId)])
  dialogVisible.value = true
}

async function handleSubmit() {
  const result = formRef.value?.validate({
    username: form.username,
    realName: form.realName,
    orgId: form.orgId,
    deptId: form.deptId,
    positionId: form.positionId,
    email: form.email,
  })
  if (!result?.valid) return

  submitting.value = true
  try {
    const payload = {
      username: form.username,
      realName: form.realName,
      orgId: form.orgId === null ? null : Number(form.orgId),
      deptId: form.deptId === null ? null : Number(form.deptId),
      positionId: form.positionId === null ? null : Number(form.positionId),
      extraRoleIds: form.extraRoleIds.map((item) => Number(item)),
      mobile: form.mobile || undefined,
      email: form.email || undefined,
      phone: form.phone || undefined,
      address: form.address || undefined,
      avatar: form.avatar || undefined,
      approvalEnabled: Number(form.approvalEnabled),
      remark: form.remark || undefined,
      version: form.version,
    }
    if (editingId.value === null) {
      await userApi.add(payload)
      message.success('用户新增成功，初始口令由系统生成并置首登标志')
    } else {
      await userApi.update(editingId.value, payload)
      message.success('用户修改成功')
    }
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

/* ==================== 启停 / 重置密码 ==================== */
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

async function toggleStatus(row: SysUserVO) {
  if (isEnabled(row.status)) {
    const pending = await userApi.pendingApprovals(row.id)
    if (pending > 0) {
      message.warning(`该用户存在 ${pending} 个在途审批任务，须先完成离岗交接后方可停用`)
      return
    }
    askConfirm('停用用户', `确认停用用户「${row.realName}」？停用后禁止登录。`, true, async () => {
      await userApi.disable(row.id)
      message.success('用户已停用')
      await load()
    })
    return
  }
  askConfirm('启用用户', `确认启用用户「${row.realName}」？`, false, async () => {
    await userApi.enable(row.id)
    message.success('用户已启用')
    await load()
  })
}

function resetPassword(row: SysUserVO) {
  askConfirm('重置密码', `确认重置用户「${row.realName}」的密码？将重置为初始口令并要求首登改密。`, true, async () => {
    await userApi.resetPassword(row.id)
    message.success('密码已重置为初始口令')
  })
}

onMounted(async () => {
  await Promise.all([loadOrgs(), loadRoles(), load()])
})
</script>

<template>
  <StandardListPage
    title="用户管理"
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
        <YdSelect v-model="query.orgId" :options="orgOptions" clearable placeholder="全部" @change="handleQueryOrgChange" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">所属部门</span>
        <YdSelect v-model="query.deptId" :options="queryDeptOptions" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">用户名</span>
        <input v-model="query.username" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">姓名</span>
        <input v-model="query.realName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdAddButton v-permission="'CONFIG_ORG_USER_CREATE'" text="新增用户" @click="openCreate" />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>用户名</th>
            <th>姓名</th>
            <th>所属机构</th>
            <th>所属部门</th>
            <th>岗位</th>
            <th>岗位角色</th>
            <th>附加角色</th>
            <th>审批资格</th>
            <th>状态</th>
            <th>最近登录</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.username }}</td>
            <td>{{ row.realName }}</td>
            <td>{{ row.orgName }}</td>
            <td>{{ row.deptName }}</td>
            <td>{{ row.positionName }}</td>
            <td>{{ row.roleName }}</td>
            <td>{{ row.extraRoleNames.length > 0 ? row.extraRoleNames.join('、') : '—' }}</td>
            <td>{{ row.approvalEnabled === 1 ? '具备' : '不具备' }}</td>
            <td>
              <YdTag :text="statusText(row.status)" :type="isEnabled(row.status) ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.lastLoginTime) }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_ORG_USER_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openEdit(row)"
              >
                修改
              </button>
              <button
                v-permission="['CONFIG_ORG_USER_ENABLE', 'CONFIG_ORG_USER_DISABLE']"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="toggleStatus(row)"
              >
                {{ isEnabled(row.status) ? '停用' : '启用' }}
              </button>
              <button
                v-permission="'CONFIG_ORG_USER_RESET_PASSWORD'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="resetPassword(row)"
              >
                重置密码
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="11" class="yd-list-page__empty-cell">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog
    v-model:visible="dialogVisible"
    :title="editingId === null ? '新增用户' : '修改用户'"
    :width="760"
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
            <span class="yd-field__label">用户名<span class="yd-field__required">*</span></span>
            <input v-model="form.username" class="yd-control" placeholder="登录名，全局唯一" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">姓名<span class="yd-field__required">*</span></span>
            <input v-model="form.realName" class="yd-control" placeholder="请输入姓名" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">所属机构<span class="yd-field__required">*</span></span>
            <YdSelect v-model="form.orgId" :options="orgOptions" placeholder="请选择机构" @change="handleFormOrgChange" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">所属部门<span class="yd-field__required">*</span></span>
            <YdSelect v-model="form.deptId" :options="formDeptOptions" placeholder="请先选择机构" @change="handleFormDeptChange" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">所属岗位<span class="yd-field__required">*</span></span>
            <YdSelect v-model="form.positionId" :options="formPositionOptions" placeholder="请先选择部门" />
            <span class="yd-field__desc">岗位角色由所选岗位自动带出</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">附加角色</span>
            <YdMultiSelect v-model="form.extraRoleIds" :options="extraRoleOptions" clearable placeholder="可多选" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">审批资格</span>
            <YdRadioGroup v-model="form.approvalEnabled" :options="APPROVAL_OPTIONS" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="form.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>

      <template #group-contact>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">手机号</span>
            <input v-model="form.mobile" class="yd-control" placeholder="请输入手机号" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">邮箱</span>
            <input v-model="form.email" class="yd-control" placeholder="请输入邮箱" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">联系电话</span>
            <input v-model="form.phone" class="yd-control" placeholder="请输入联系电话" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">地址</span>
            <input v-model="form.address" class="yd-control" placeholder="请输入地址" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">头像地址</span>
            <input v-model="form.avatar" class="yd-control" placeholder="头像图片地址" />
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
