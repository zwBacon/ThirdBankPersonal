<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pagination from '@/components/Pagination.vue'
import { message } from '@/composables/useMessage'
import { configApi } from '../api'
import type { PermissionVO, RoleVO } from '../types'
import '../config.css'

const loading = ref(false)
const rows = ref<RoleVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const roleCategory = ref('')
const status = ref('')

const modalOpen = ref(false)
const editingId = ref<string | null>(null)
const saving = ref(false)
const form = reactive({
  roleCode: '',
  roleName: '',
  roleCategory: 'GENERAL',
  roleType: 'BUSINESS',
  appCode: 'PLATFORM',
  dataScope: 'SELF',
  approvalEnabled: 0,
  status: 'DRAFT',
  description: '',
  sortNo: 0,
})

const permissionOpen = ref(false)
const permissionTarget = ref<RoleVO | null>(null)
const permissions = ref<PermissionVO[]>([])
const selectedPermissions = ref<string[]>([])

async function load() {
  loading.value = true
  try {
    const res = await configApi.rolePage({
      pageNum: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      roleCategory: roleCategory.value || undefined,
      status: status.value || undefined,
    })
    rows.value = res.records
    total.value = Number(res.total)
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = null
  Object.assign(form, {
    roleCode: '', roleName: '', roleCategory: 'GENERAL', roleType: 'BUSINESS', appCode: 'PLATFORM',
    dataScope: 'SELF', approvalEnabled: 0, status: 'DRAFT', description: '', sortNo: 0,
  })
}

function openCreate() {
  resetForm()
  modalOpen.value = true
}

function openEdit(row: RoleVO) {
  editingId.value = row.id
  Object.assign(form, {
    roleCode: row.roleCode,
    roleName: row.roleName,
    roleCategory: row.roleCategory,
    roleType: row.roleType,
    appCode: row.appCode,
    dataScope: row.dataScope,
    approvalEnabled: row.approvalEnabled,
    status: row.status,
    description: row.description || '',
    sortNo: row.sortNo,
  })
  modalOpen.value = true
}

async function save() {
  saving.value = true
  try {
    const payload = { ...form }
    if (editingId.value) {
      await configApi.updateRole(editingId.value, payload)
      message.success('角色已更新')
    } else {
      await configApi.createRole(payload)
      message.success('角色已创建')
    }
    modalOpen.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: RoleVO) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  await configApi.updateRoleStatus(row.id, next)
  message.success(next === 'ACTIVE' ? '角色已启用' : '角色已停用')
  await load()
}

async function remove(row: RoleVO) {
  if (!window.confirm(`确认删除角色「${row.roleName}」？`)) return
  await configApi.deleteRole(row.id)
  message.success('角色已删除')
  await load()
}

async function openPermissions(row: RoleVO) {
  permissionTarget.value = row
  permissions.value = await configApi.permissions()
  selectedPermissions.value = await configApi.rolePermissions(row.id)
  permissionOpen.value = true
}

function togglePermission(id: string) {
  const index = selectedPermissions.value.indexOf(id)
  if (index >= 0) selectedPermissions.value.splice(index, 1)
  else selectedPermissions.value.push(id)
}

async function savePermissions() {
  if (!permissionTarget.value) return
  await configApi.saveRolePermissions(permissionTarget.value.id, selectedPermissions.value)
  message.success('角色权限已保存')
  permissionOpen.value = false
}

function onPageChange(p: number) {
  page.value = p
  load()
}

function onSizeChange(size: number) {
  pageSize.value = size
  page.value = 1
  load()
}

onMounted(load)
</script>

<template>
  <div class="cfg-page">
    <div class="cfg-head">
      <div>
        <h2 class="cfg-title">角色管理</h2>
        <div class="cfg-sub">配置类 / 审批类 / 通用类三类角色，仅审批类角色可授予审批资格</div>
      </div>
      <button class="cfg-btn primary" @click="openCreate">新增角色</button>
    </div>

    <div class="cfg-toolbar">
      <input v-model="keyword" class="cfg-input" placeholder="角色名称 / 编码" @keyup.enter="page = 1; load()" />
      <select v-model="roleCategory" class="cfg-select">
        <option value="">全部类别</option>
        <option value="CONFIG">配置类</option>
        <option value="APPROVAL">审批类</option>
        <option value="GENERAL">通用类</option>
      </select>
      <select v-model="status" class="cfg-select">
        <option value="">全部状态</option>
        <option value="DRAFT">草稿</option>
        <option value="ACTIVE">启用</option>
        <option value="DISABLED">停用</option>
      </select>
      <button class="cfg-btn" @click="page = 1; load()">查询</button>
    </div>

    <div class="cfg-card">
      <table class="cfg-table">
        <thead>
          <tr>
            <th>角色编码</th>
            <th>角色名称</th>
            <th>类型</th>
            <th>角色类别</th>
            <th>数据范围</th>
            <th>审批资格</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.roleCode }}</td>
            <td>{{ row.roleName }}</td>
            <td>{{ row.roleType === 'SYSTEM' ? '系统内置' : '业务角色' }}</td>
            <td>
              <span class="cfg-tag" :class="row.roleCategory === 'APPROVAL' ? 'green' : 'gray'">
                {{ row.roleCategory === 'CONFIG' ? '配置类' : row.roleCategory === 'APPROVAL' ? '审批类' : '通用类' }}
              </span>
            </td>
            <td>{{ row.dataScope }}</td>
            <td>
              <span class="cfg-tag" :class="row.approvalEnabled === 1 ? 'green' : 'gray'">
                {{ row.approvalEnabled === 1 ? '可授予' : '不可授予' }}
              </span>
            </td>
            <td>
              <span class="cfg-tag" :class="row.status === 'ACTIVE' ? 'green' : 'gray'">
                {{ row.status === 'ACTIVE' ? '启用' : row.status === 'DRAFT' ? '草稿' : '停用' }}
              </span>
            </td>
            <td class="actions">
              <button class="cfg-link" @click="openEdit(row)">编辑</button>
              <button class="cfg-link" @click="openPermissions(row)">权限</button>
              <button class="cfg-link" @click="toggleStatus(row)">
                {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
              </button>
              <button class="cfg-link danger" @click="remove(row)">删除</button>
            </td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="8" class="cfg-empty">暂无角色</td>
          </tr>
        </tbody>
      </table>
      <div class="cfg-pager">
        <span>共 {{ total }} 条</span>
        <Pagination :page="page" :page-size="pageSize" :total="total" @update:page="onPageChange"
          @update:page-size="onSizeChange" />
      </div>
    </div>

    <Modal v-model:open="modalOpen" :title="editingId ? '编辑角色' : '新增角色'" width="680px">
      <div class="cfg-form">
        <label>角色编码<input v-model="form.roleCode" class="cfg-input" /></label>
        <label>角色名称<input v-model="form.roleName" class="cfg-input" /></label>
        <label>
          角色类别
          <select v-model="form.roleCategory" class="cfg-select">
            <option value="CONFIG">配置类</option>
            <option value="APPROVAL">审批类</option>
            <option value="GENERAL">通用类</option>
          </select>
        </label>
        <label>
          角色类型
          <select v-model="form.roleType" class="cfg-select">
            <option value="BUSINESS">业务角色</option>
            <option value="SYSTEM">系统内置</option>
          </select>
        </label>
        <label>
          数据范围
          <select v-model="form.dataScope" class="cfg-select">
            <option value="ALL">全行</option>
            <option value="ORG_AND_SUB">本机构及下级</option>
            <option value="ORG">本机构</option>
            <option value="DEPT_AND_SUB">本部门及下级</option>
            <option value="DEPT">本部门</option>
            <option value="SELF">本人</option>
            <option value="CUSTOM">自定义</option>
          </select>
        </label>
        <label>
          是否可授予审批资格
          <select v-model.number="form.approvalEnabled" class="cfg-select" :disabled="form.roleCategory !== 'APPROVAL'">
            <option :value="1">是</option>
            <option :value="0">否</option>
          </select>
        </label>
        <label>
          状态
          <select v-model="form.status" class="cfg-select">
            <option value="DRAFT">草稿</option>
            <option value="ACTIVE">启用</option>
            <option value="DISABLED">停用</option>
          </select>
        </label>
        <label>排序<input v-model.number="form.sortNo" type="number" class="cfg-input" /></label>
        <label class="full">说明<input v-model="form.description" class="cfg-input" /></label>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="modalOpen = false">取消</button>
        <button class="cfg-btn primary" :disabled="saving" @click="save">保存</button>
      </div>
    </Modal>

    <Modal v-model:open="permissionOpen" :title="`角色权限 · ${permissionTarget?.roleName || ''}`" width="760px">
      <div class="cfg-check-grid">
        <label v-for="perm in permissions" :key="perm.id" class="cfg-check">
          <input type="checkbox" :checked="selectedPermissions.includes(perm.id)"
            @change="togglePermission(perm.id)" />
          {{ perm.permissionName }}
          <span class="cfg-muted">（{{ perm.permissionType }} · {{ perm.permissionCode }}）</span>
        </label>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="permissionOpen = false">取消</button>
        <button class="cfg-btn primary" @click="savePermissions">保存</button>
      </div>
    </Modal>
  </div>
</template>
