<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { permissionApi, type SysPermissionRole, type SysPermissionVO } from '@/configservice/api/permission'
import { MODULE_OPTIONS, moduleName } from '@/configservice/constant/modules'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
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
 * 权限管理（《菜单与权限》9.2）。
 * 权限资源只能由启动扫描注册，不提供手工新增；可编辑名称与分组、启停、查看引用角色。
 */
const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const PERM_TYPE_OPTIONS: SelectOption[] = [
  { label: '新增', value: 'CREATE' },
  { label: '删除', value: 'DELETE' },
  { label: '修改', value: 'UPDATE' },
  { label: '查询', value: 'QUERY' },
  { label: '交易', value: 'TRADE' },
  { label: '文件', value: 'FILE' },
  { label: '其他', value: 'OTHER' },
]

function permTypeText(type: string | null): string {
  return PERM_TYPE_OPTIONS.find((option) => option.value === type)?.label ?? type ?? '—'
}

const query = reactive({
  moduleCode: null as SelectValue | null,
  permCode: '',
  permName: '',
  permType: null as SelectValue | null,
  status: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<SysPermissionVO[]>([])
const total = ref(0)

async function load() {
  loading.value = true
  try {
    const page = await permissionApi.page({
      moduleCode: query.moduleCode === null ? undefined : String(query.moduleCode),
      permCode: query.permCode || undefined,
      permName: query.permName || undefined,
      permType: query.permType === null ? undefined : String(query.permType),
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
  query.moduleCode = null
  query.permCode = ''
  query.permName = ''
  query.permType = null
  query.status = null
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/* ==================== 编辑 ==================== */
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const editingCode = ref('')
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const form = reactive({
  permName: '',
  groupName: '',
  remark: '',
  version: undefined as number | undefined,
})

const formGroups = [{ key: 'base', title: '权限资源' }]

const formRules: FormRules = {
  permName: [{ required: true, message: '请输入权限名称' }],
}

function openEdit(row: SysPermissionVO) {
  editingId.value = row.id
  editingCode.value = row.permCode
  form.permName = row.permName
  form.groupName = row.groupName ?? ''
  form.remark = row.remark ?? ''
  form.version = row.version
  dialogVisible.value = true
}

async function handleSubmit() {
  const result = formRef.value?.validate({ permName: form.permName })
  if (!result?.valid || editingId.value === null) return

  submitting.value = true
  try {
    await permissionApi.update(editingId.value, {
      permName: form.permName,
      groupName: form.groupName || undefined,
      remark: form.remark || undefined,
      version: form.version,
    })
    message.success('权限资源已保存')
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

/* ==================== 启停 ==================== */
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

function toggleStatus(row: SysPermissionVO) {
  if (isEnabled(row.status)) {
    askConfirm('停用权限资源', `确认停用「${row.permName}」？网关将拦截该权限码的调用并返回 423。`, true, async () => {
      await permissionApi.disable(row.id)
      message.success('权限资源已停用')
      await load()
    })
    return
  }
  askConfirm('启用权限资源', `确认启用「${row.permName}」？`, false, async () => {
    await permissionApi.enable(row.id)
    message.success('权限资源已启用')
    await load()
  })
}

/* ==================== 引用角色 ==================== */
const referenceVisible = ref(false)
const referenceLoading = ref(false)
const referenceRoles = ref<SysPermissionRole[]>([])
const referencePerm = ref<SysPermissionVO | null>(null)

async function openReferences(row: SysPermissionVO) {
  referencePerm.value = row
  referenceRoles.value = []
  referenceVisible.value = true
  referenceLoading.value = true
  try {
    referenceRoles.value = await permissionApi.references(row.id)
  } finally {
    referenceLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <StandardListPage
    title="权限管理"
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
        <span class="yd-field__label">所属模块</span>
        <YdSelect v-model="query.moduleCode" :options="MODULE_OPTIONS" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">权限码</span>
        <input v-model="query.permCode" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">权限名称</span>
        <input v-model="query.permName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">权限类型</span>
        <YdSelect v-model="query.permType" :options="PERM_TYPE_OPTIONS" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>权限码</th>
            <th>权限名称</th>
            <th>权限类型</th>
            <th>所属模块</th>
            <th>所属页面</th>
            <th>权限分组</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.permCode }}</td>
            <td>{{ row.permName }}</td>
            <td>{{ permTypeText(row.permType) }}</td>
            <td>{{ moduleName(row.moduleCode) }}</td>
            <td>{{ row.menuName ?? '—' }}</td>
            <td>{{ row.groupName ?? '未分组' }}</td>
            <td>
              <YdTag :text="statusText(row.status)" :type="isEnabled(row.status) ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.updateTime) }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_PERM_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openEdit(row)"
              >
                编辑
              </button>
              <button
                v-permission="['CONFIG_PERM_ENABLE', 'CONFIG_PERM_DISABLE']"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="toggleStatus(row)"
              >
                {{ isEnabled(row.status) ? '停用' : '启用' }}
              </button>
              <button
                v-permission="'CONFIG_PERM_ROLE_REF'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openReferences(row)"
              >
                引用角色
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

  <YdDialog v-model:visible="dialogVisible" title="编辑权限资源" :width="560" :show-footer="false">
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
            <span class="yd-field__label">权限码</span>
            <input class="yd-control" :value="editingCode" disabled />
            <span class="yd-field__desc">权限码由代码定义，不可修改</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">权限名称<span class="yd-field__required">*</span></span>
            <input v-model="form.permName" class="yd-control" placeholder="请输入权限名称" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">权限分组</span>
            <input v-model="form.groupName" class="yd-control" placeholder="用于归并未分组权限" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="form.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdDialog v-model:visible="referenceVisible" title="引用角色" :width="620" :show-footer="false">
    <div v-if="referenceLoading" class="yd-perm__hint">加载中…</div>
    <div v-else>
      <p class="yd-perm__title">{{ referencePerm?.permName }}（{{ referencePerm?.permCode }}）</p>
      <table class="yd-table">
        <thead>
          <tr>
            <th>角色编码</th>
            <th>角色名称</th>
            <th>状态</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="role in referenceRoles" :key="role.roleId">
            <td>{{ role.roleCode }}</td>
            <td>{{ role.roleName }}</td>
            <td>
              <YdTag :text="statusText(role.status)" :type="isEnabled(role.status) ? 'success' : 'default'" />
            </td>
          </tr>
          <tr v-if="referenceRoles.length === 0">
            <td colspan="3" class="yd-perm__hint">暂无角色引用该权限资源</td>
          </tr>
        </tbody>
      </table>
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
</template>

<style scoped>
.yd-list-page__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
}

.yd-list-page__empty-cell,
.yd-perm__hint {
  padding: 20px 0;
  color: var(--yd-text-tertiary);
  text-align: center;
}

.yd-perm__title {
  margin-bottom: 8px;
  font-weight: 600;
}
</style>
