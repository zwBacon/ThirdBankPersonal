<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pagination from '@/components/Pagination.vue'
import { message } from '@/composables/useMessage'
import { configApi } from '../api'
import type { DeptVO, OrgVO, PositionVO, RoleVO } from '../types'
import '../config.css'

const loading = ref(false)
const rows = ref<PositionVO[]>([])
const orgs = ref<OrgVO[]>([])
const depts = ref<DeptVO[]>([])
const roles = ref<RoleVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const orgId = ref('')
const deptId = ref('')
const status = ref('')

const modalOpen = ref(false)
const editingId = ref<string | null>(null)
const saving = ref(false)
const form = reactive({
  positionCode: '',
  positionName: '',
  orgId: '',
  deptId: '',
  positionLevel: 'P5',
  approvalEnabled: 0,
  status: 'DRAFT',
  sortNo: 0,
  description: '',
  roleIds: [] as string[],
})

const modalDepts = computed(() =>
  depts.value.filter((d) => (!form.orgId || d.orgId === form.orgId) && d.status === 'ACTIVE'),
)
const filterDepts = computed(() =>
  depts.value.filter((d) => !orgId.value || d.orgId === orgId.value),
)

async function load() {
  loading.value = true
  try {
    const res = await configApi.positionPage({
      pageNum: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      orgId: orgId.value || undefined,
      deptId: deptId.value || undefined,
      status: status.value || undefined,
    })
    rows.value = res.records
    total.value = Number(res.total)
    orgs.value = await configApi.orgs()
    depts.value = await configApi.depts()
    roles.value = await configApi.roles()
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = null
  Object.assign(form, {
    positionCode: '', positionName: '', orgId: orgId.value || '', deptId: deptId.value || '',
    positionLevel: 'P5', approvalEnabled: 0, status: 'DRAFT', sortNo: 0, description: '',
    roleIds: [] as string[],
  })
}

function openCreate() {
  resetForm()
  modalOpen.value = true
}

function openEdit(row: PositionVO) {
  editingId.value = row.id
  Object.assign(form, {
    positionCode: row.positionCode,
    positionName: row.positionName,
    orgId: row.orgId || '',
    deptId: row.deptId,
    positionLevel: row.positionLevel || '',
    approvalEnabled: row.approvalEnabled,
    status: row.status,
    sortNo: row.sortNo,
    description: row.description || '',
    roleIds: [...row.roleIds],
  })
  modalOpen.value = true
}

function toggleRole(roleId: string) {
  const index = form.roleIds.indexOf(roleId)
  if (index >= 0) form.roleIds.splice(index, 1)
  else form.roleIds.push(roleId)
}

async function save() {
  saving.value = true
  try {
    const payload = { ...form, roleIds: form.roleIds }
    if (editingId.value) {
      await configApi.updatePosition(editingId.value, payload)
      message.success('岗位已更新')
    } else {
      await configApi.createPosition(payload)
      message.success('岗位已创建')
    }
    modalOpen.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: PositionVO) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  await configApi.updatePositionStatus(row.id, next)
  message.success(next === 'ACTIVE' ? '岗位已启用' : '岗位已停用')
  await load()
}

async function remove(row: PositionVO) {
  if (!window.confirm(`确认删除岗位「${row.positionName}」？`)) return
  await configApi.deletePosition(row.id)
  message.success('岗位已删除')
  await load()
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
        <h2 class="cfg-title">岗位管理</h2>
        <div class="cfg-sub">岗位归属唯一部门，岗位与角色多对多；启用前需至少绑定一个启用中的角色</div>
      </div>
      <button class="cfg-btn primary" @click="openCreate">新增岗位</button>
    </div>

    <div class="cfg-toolbar">
      <input v-model="keyword" class="cfg-input" placeholder="岗位名称 / 编码" @keyup.enter="page = 1; load()" />
      <select v-model="orgId" class="cfg-select" @change="deptId = ''; page = 1; load()">
        <option value="">全部机构</option>
        <option v-for="o in orgs" :key="o.id" :value="o.id">{{ o.orgName }}</option>
      </select>
      <select v-model="deptId" class="cfg-select" @change="page = 1; load()">
        <option value="">全部部门</option>
        <option v-for="d in filterDepts" :key="d.id" :value="d.id">{{ d.deptName }}</option>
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
            <th>岗位编码</th>
            <th>岗位名称</th>
            <th>所属机构</th>
            <th>所属部门</th>
            <th>级别</th>
            <th>审批资格</th>
            <th>状态</th>
            <th>用户数</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.positionCode }}</td>
            <td>{{ row.positionName }}</td>
            <td>{{ row.orgName || '—' }}</td>
            <td>{{ row.deptName || '—' }}</td>
            <td>{{ row.positionLevel || '—' }}</td>
            <td>
              <span class="cfg-tag" :class="row.approvalEnabled === 1 ? 'green' : 'gray'">
                {{ row.approvalEnabled === 1 ? '可审批' : '不参与' }}
              </span>
            </td>
            <td>
              <span class="cfg-tag" :class="row.status === 'ACTIVE' ? 'green' : 'gray'">
                {{ row.status === 'ACTIVE' ? '启用' : row.status === 'DRAFT' ? '草稿' : '停用' }}
              </span>
            </td>
            <td>{{ row.userCount ?? 0 }}</td>
            <td class="actions">
              <button class="cfg-link" @click="openEdit(row)">编辑</button>
              <button class="cfg-link" @click="toggleStatus(row)">
                {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
              </button>
              <button class="cfg-link danger" @click="remove(row)">删除</button>
            </td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="9" class="cfg-empty">暂无岗位</td>
          </tr>
        </tbody>
      </table>
      <div class="cfg-pager">
        <span>共 {{ total }} 条</span>
        <Pagination :page="page" :page-size="pageSize" :total="total" @update:page="onPageChange"
          @update:page-size="onSizeChange" />
      </div>
    </div>

    <Modal v-model:open="modalOpen" :title="editingId ? '编辑岗位' : '新增岗位'" width="720px">
      <div class="cfg-form">
        <label>岗位编码<input v-model="form.positionCode" class="cfg-input" /></label>
        <label>岗位名称<input v-model="form.positionName" class="cfg-input" /></label>
        <label>
          所属机构
          <select v-model="form.orgId" class="cfg-select" @change="form.deptId = ''">
            <option value="">请选择机构</option>
            <option v-for="o in orgs" :key="o.id" :value="o.id">{{ o.orgName }}</option>
          </select>
        </label>
        <label>
          所属部门
          <select v-model="form.deptId" class="cfg-select">
            <option value="">请选择部门</option>
            <option v-for="d in modalDepts" :key="d.id" :value="d.id">{{ d.deptName }}</option>
          </select>
        </label>
        <label>岗位级别<input v-model="form.positionLevel" class="cfg-input" placeholder="如 P5" /></label>
        <label>
          是否参与审批
          <select v-model.number="form.approvalEnabled" class="cfg-select">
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
        <div class="full">
          <div class="cfg-label">关联角色</div>
          <div class="cfg-check-grid">
            <label v-for="role in roles" :key="role.id" class="cfg-check">
              <input type="checkbox" :checked="form.roleIds.includes(role.id)" @change="toggleRole(role.id)" />
              {{ role.roleName }}（{{ role.roleCategory }}）
            </label>
          </div>
        </div>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="modalOpen = false">取消</button>
        <button class="cfg-btn primary" :disabled="saving" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>
