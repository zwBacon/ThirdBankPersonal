<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { deptApi, type SysDeptVO } from '@/configservice/api/dept'
import { orgApi, type SysOrgVO } from '@/configservice/api/org'
import { positionApi, type SysPositionVO } from '@/configservice/api/position'
import { roleApi, type SysRoleVO } from '@/configservice/api/role'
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
 * 岗位管理（《配置中心 · 组织结构》8.3）。
 * 岗位归属部门，必须绑定一个岗位角色；机构 + 部门组合筛选；被用户引用时仅可停用。
 */
const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const query = reactive({
  orgId: null as SelectValue | null,
  deptId: null as SelectValue | null,
  positionCode: '',
  positionName: '',
  status: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<SysPositionVO[]>([])
const total = ref(0)

const orgs = ref<SysOrgVO[]>([])
const depts = ref<SysDeptVO[]>([])
const roles = ref<SysRoleVO[]>([])

const orgOptions = computed<SelectOption[]>(() =>
  orgs.value.map((item) => ({ label: item.orgName, value: item.id, disabled: !isEnabled(item.status) })),
)

const deptOptions = computed<SelectOption[]>(() =>
  depts.value.map((item) => ({ label: item.deptName, value: item.id, disabled: !isEnabled(item.status) })),
)

const roleOptions = computed<SelectOption[]>(() =>
  roles.value.map((item) => ({ label: `${item.roleName}（${item.roleCode}）`, value: item.id })),
)

async function loadOrgs() {
  orgs.value = await orgApi.tree({ orgType: 'INTERNAL' })
}

async function loadDepts(orgId: number | null) {
  if (orgId === null) {
    depts.value = []
    return
  }
  const page = await deptApi.page({ orgId, pageNum: 1, pageSize: 200 })
  depts.value = page.records
}

async function loadRoles() {
  const page = await roleApi.page({ status: 'ENABLED', pageNum: 1, pageSize: 200 })
  roles.value = page.records
}

async function load() {
  loading.value = true
  try {
    const page = await positionApi.page({
      orgId: query.orgId === null ? undefined : Number(query.orgId),
      deptId: query.deptId === null ? undefined : Number(query.deptId),
      positionCode: query.positionCode || undefined,
      positionName: query.positionName || undefined,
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
  query.positionCode = ''
  query.positionName = ''
  query.status = null
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/** 查询区机构变更：联动部门下拉并清空已选部门 */
async function handleQueryOrgChange() {
  query.deptId = null
  await loadDepts(query.orgId === null ? null : Number(query.orgId))
}

/* ==================== 新增 / 修改 ==================== */
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const form = reactive({
  positionCode: '',
  positionName: '',
  orgId: null as SelectValue | null,
  deptId: null as SelectValue | null,
  roleId: null as SelectValue | null,
  sortNo: null as number | null,
  remark: '',
  version: undefined as number | undefined,
})

const formGroups = [{ key: 'base', title: '岗位信息' }]

const formRules: FormRules = {
  positionCode: [{ required: true, message: '请输入岗位编码' }],
  positionName: [{ required: true, message: '请输入岗位名称' }],
  deptId: [{ required: true, message: '请选择所属部门' }],
  roleId: [{ required: true, message: '请选择岗位角色' }],
}

/** 表单机构变更：联动表单部门下拉并清空已选部门 */
async function handleFormOrgChange() {
  form.deptId = null
  await loadDepts(form.orgId === null ? null : Number(form.orgId))
}

async function openCreate() {
  editingId.value = null
  form.positionCode = ''
  form.positionName = ''
  form.orgId = query.orgId
  form.deptId = query.deptId
  form.roleId = null
  form.sortNo = null
  form.remark = ''
  form.version = undefined
  await loadDepts(form.orgId === null ? null : Number(form.orgId))
  dialogVisible.value = true
}

async function openEdit(row: SysPositionVO) {
  editingId.value = row.id
  form.positionCode = row.positionCode
  form.positionName = row.positionName
  form.orgId = row.orgId
  form.deptId = row.deptId
  form.roleId = row.roleId
  form.sortNo = row.sortNo
  form.remark = row.remark ?? ''
  form.version = row.version
  await loadDepts(row.orgId)
  dialogVisible.value = true
}

async function handleSubmit() {
  const result = formRef.value?.validate({
    positionCode: form.positionCode,
    positionName: form.positionName,
    deptId: form.deptId,
    roleId: form.roleId,
  })
  if (!result?.valid) return

  submitting.value = true
  try {
    const payload = {
      positionCode: form.positionCode,
      positionName: form.positionName,
      orgId: form.orgId === null ? null : Number(form.orgId),
      deptId: form.deptId === null ? null : Number(form.deptId),
      roleId: form.roleId === null ? null : Number(form.roleId),
      sortNo: form.sortNo,
      remark: form.remark || undefined,
      version: form.version,
    }
    if (editingId.value === null) {
      await positionApi.add(payload)
      message.success('岗位新增成功')
    } else {
      await positionApi.update(editingId.value, payload)
      message.success('岗位修改成功')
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

function toggleStatus(row: SysPositionVO) {
  if (isEnabled(row.status)) {
    askConfirm('停用岗位', `确认停用岗位「${row.positionName}」？`, true, async () => {
      await positionApi.disable(row.id)
      message.success('岗位已停用')
      await load()
    })
    return
  }
  askConfirm('启用岗位', `确认启用岗位「${row.positionName}」？`, false, async () => {
    await positionApi.enable(row.id)
    message.success('岗位已启用')
    await load()
  })
}

function removePosition(row: SysPositionVO) {
  askConfirm('删除岗位', `确认删除岗位「${row.positionName}」？被用户引用时仅可停用。`, true, async () => {
    await positionApi.remove(row.id)
    message.success('岗位已删除')
    await load()
  })
}

onMounted(async () => {
  await Promise.all([loadOrgs(), loadRoles(), load()])
})
</script>

<template>
  <StandardListPage
    title="岗位管理"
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
        <YdSelect v-model="query.deptId" :options="deptOptions" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">岗位编码</span>
        <input v-model="query.positionCode" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">岗位名称</span>
        <input v-model="query.positionName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdAddButton v-permission="'CONFIG_ORG_POSITION_CREATE'" text="新增岗位" @click="openCreate" />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>岗位编码</th>
            <th>岗位名称</th>
            <th>所属机构</th>
            <th>所属部门</th>
            <th>岗位角色</th>
            <th>排序</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.positionCode }}</td>
            <td>{{ row.positionName }}</td>
            <td>{{ row.orgName }}</td>
            <td>{{ row.deptName }}</td>
            <td>{{ row.roleName }}</td>
            <td>{{ row.sortNo }}</td>
            <td>
              <YdTag :text="statusText(row.status)" :type="isEnabled(row.status) ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.updateTime) }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_ORG_POSITION_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openEdit(row)"
              >
                修改
              </button>
              <button
                v-permission="['CONFIG_ORG_POSITION_ENABLE', 'CONFIG_ORG_POSITION_DISABLE']"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="toggleStatus(row)"
              >
                {{ isEnabled(row.status) ? '停用' : '启用' }}
              </button>
              <button
                v-permission="'CONFIG_ORG_POSITION_DELETE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="removePosition(row)"
              >
                删除
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="9" class="yd-list-page__empty-cell">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog
    v-model:visible="dialogVisible"
    :title="editingId === null ? '新增岗位' : '修改岗位'"
    :width="600"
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
            <span class="yd-field__label">岗位编码<span class="yd-field__required">*</span></span>
            <input v-model="form.positionCode" class="yd-control" placeholder="全局唯一" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">岗位名称<span class="yd-field__required">*</span></span>
            <input v-model="form.positionName" class="yd-control" placeholder="同一部门内唯一" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">所属机构</span>
            <YdSelect v-model="form.orgId" :options="orgOptions" placeholder="请选择机构" @change="handleFormOrgChange" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">所属部门<span class="yd-field__required">*</span></span>
            <YdSelect v-model="form.deptId" :options="deptOptions" placeholder="请先选择机构" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">岗位角色<span class="yd-field__required">*</span></span>
            <YdSelect v-model="form.roleId" :options="roleOptions" placeholder="请选择岗位角色" />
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
