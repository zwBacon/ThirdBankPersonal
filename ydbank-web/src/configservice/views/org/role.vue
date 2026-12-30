<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { roleApi, type SysRoleVO } from '@/configservice/api/role'
import RoleGrantPanel from '@/configservice/components/RoleGrantPanel.vue'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdAddButton,
  YdConfirmDialog,
  YdDialog,
  YdSelect,
  YdTag,
  YdTextarea,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDateTime, isEnabled, statusText } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 角色管理（《配置中心 · 组织结构》8.4）。
 * 超级管理员角色不可编辑、停用、删除；授权分页面可见、接口权限、模块范围三部分整体提交。
 */
const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const query = reactive({
  roleCode: '',
  roleName: '',
  status: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<SysRoleVO[]>([])
const total = ref(0)

async function load() {
  loading.value = true
  try {
    const page = await roleApi.page({
      roleCode: query.roleCode || undefined,
      roleName: query.roleName || undefined,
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
  query.roleCode = ''
  query.roleName = ''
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
  roleCode: '',
  roleName: '',
  remark: '',
  version: undefined as number | undefined,
})

const formGroups = [{ key: 'base', title: '角色信息' }]

const formRules: FormRules = {
  roleCode: [{ required: true, message: '请输入角色编码' }],
  roleName: [{ required: true, message: '请输入角色名称' }],
}

function openCreate() {
  editingId.value = null
  form.roleCode = ''
  form.roleName = ''
  form.remark = ''
  form.version = undefined
  dialogVisible.value = true
}

function openEdit(row: SysRoleVO) {
  editingId.value = row.id
  form.roleCode = row.roleCode
  form.roleName = row.roleName
  form.remark = row.remark ?? ''
  form.version = row.version
  dialogVisible.value = true
}

async function handleSubmit() {
  const result = formRef.value?.validate({ roleCode: form.roleCode, roleName: form.roleName })
  if (!result?.valid) return

  submitting.value = true
  try {
    const payload = {
      roleCode: form.roleCode,
      roleName: form.roleName,
      remark: form.remark || undefined,
      version: form.version,
    }
    if (editingId.value === null) {
      await roleApi.add(payload)
      message.success('角色新增成功')
    } else {
      await roleApi.update(editingId.value, payload)
      message.success('角色修改成功')
    }
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

/* ==================== 授权 ==================== */
const grantVisible = ref(false)
const grantRoleId = ref<number | null>(null)
const grantRoleName = ref('')

function openGrant(row: SysRoleVO) {
  grantRoleId.value = row.id
  grantRoleName.value = row.roleName
  grantVisible.value = true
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

function toggleStatus(row: SysRoleVO) {
  if (isEnabled(row.status)) {
    askConfirm('停用角色', `确认停用角色「${row.roleName}」？关联用户将立即失去该角色权限。`, true, async () => {
      await roleApi.disable(row.id)
      message.success('角色已停用')
      await load()
    })
    return
  }
  askConfirm('启用角色', `确认启用角色「${row.roleName}」？`, false, async () => {
    await roleApi.enable(row.id)
    message.success('角色已启用')
    await load()
  })
}

function removeRole(row: SysRoleVO) {
  askConfirm('删除角色', `确认删除角色「${row.roleName}」？被岗位或用户引用时仅可停用。`, true, async () => {
    await roleApi.remove(row.id)
    message.success('角色已删除')
    await load()
  })
}

onMounted(load)
</script>

<template>
  <StandardListPage
    title="角色管理"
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
        <span class="yd-field__label">角色编码</span>
        <input v-model="query.roleCode" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">角色名称</span>
        <input v-model="query.roleName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdAddButton v-permission="'CONFIG_ORG_ROLE_CREATE'" text="新增角色" @click="openCreate" />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>角色编码</th>
            <th>角色名称</th>
            <th>角色类型</th>
            <th>超级管理员</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.roleCode }}</td>
            <td>{{ row.roleName }}</td>
            <td>{{ row.roleType === 'SYSTEM' ? '内置角色' : '业务角色' }}</td>
            <td>{{ row.superAdminFlag === 1 ? '是' : '否' }}</td>
            <td>
              <YdTag :text="statusText(row.status)" :type="isEnabled(row.status) ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.updateTime) }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_ORG_ROLE_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                :disabled="row.superAdminFlag === 1"
                @click="openEdit(row)"
              >
                修改
              </button>
              <button
                v-permission="'CONFIG_ORG_ROLE_GRANT'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                :disabled="row.superAdminFlag === 1"
                @click="openGrant(row)"
              >
                授权
              </button>
              <button
                v-permission="['CONFIG_ORG_ROLE_ENABLE', 'CONFIG_ORG_ROLE_DISABLE']"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                :disabled="row.superAdminFlag === 1"
                @click="toggleStatus(row)"
              >
                {{ isEnabled(row.status) ? '停用' : '启用' }}
              </button>
              <button
                v-permission="'CONFIG_ORG_ROLE_DELETE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                :disabled="row.superAdminFlag === 1"
                @click="removeRole(row)"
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
    :title="editingId === null ? '新增角色' : '修改角色'"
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
            <span class="yd-field__label">角色编码<span class="yd-field__required">*</span></span>
            <input v-model="form.roleCode" class="yd-control" :disabled="editingId !== null" placeholder="全局唯一，创建后不可修改" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">角色名称<span class="yd-field__required">*</span></span>
            <input v-model="form.roleName" class="yd-control" placeholder="请输入角色名称" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="form.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <RoleGrantPanel v-model:visible="grantVisible" :role-id="grantRoleId" :role-name="grantRoleName" @saved="load" />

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
