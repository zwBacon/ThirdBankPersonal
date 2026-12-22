<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pagination from '@/components/Pagination.vue'
import { message } from '@/composables/useMessage'
import { configApi } from '../api'
import type { DeptVO, OrgVO } from '../types'
import '../config.css'

const loading = ref(false)
const rows = ref<DeptVO[]>([])
const orgs = ref<OrgVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const orgId = ref('')
const status = ref('')
const approvalEnabled = ref('')

const modalOpen = ref(false)
const editingId = ref<string | null>(null)
const saving = ref(false)
const form = reactive({
  deptCode: '',
  deptName: '',
  orgId: '',
  parentId: '',
  deptType: 'BUSINESS',
  leaderUserId: '',
  approvalEnabled: 0,
  status: 'DRAFT',
  sortNo: 0,
  remark: '',
})

const currentOrg = computed(() => orgs.value.find((o) => o.id === form.orgId))
const parentOptions = computed(() =>
  rows.value.filter((d) => d.id !== editingId.value && d.orgId === form.orgId && d.status === 'ACTIVE'),
)

async function load() {
  loading.value = true
  try {
    const res = await configApi.deptPage({
      pageNum: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      orgId: orgId.value || undefined,
      status: status.value || undefined,
      approvalEnabled: approvalEnabled.value || undefined,
    })
    rows.value = res.records
    total.value = Number(res.total)
    orgs.value = await configApi.orgs()
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = null
  Object.assign(form, {
    deptCode: '', deptName: '', orgId: orgId.value || '', parentId: '', deptType: 'BUSINESS',
    leaderUserId: '', approvalEnabled: 0, status: 'DRAFT', sortNo: 0, remark: '',
  })
}

function openCreate() {
  resetForm()
  modalOpen.value = true
}

function openEdit(row: DeptVO) {
  editingId.value = row.id
  Object.assign(form, {
    deptCode: row.deptCode,
    deptName: row.deptName,
    orgId: row.orgId,
    parentId: row.parentId && row.parentId !== '0' ? row.parentId : '',
    deptType: row.deptType,
    leaderUserId: row.leaderUserId || '',
    approvalEnabled: row.approvalEnabled,
    status: row.status,
    sortNo: row.sortNo,
    remark: row.remark || '',
  })
  modalOpen.value = true
}

async function save() {
  saving.value = true
  try {
    const payload = { ...form, parentId: form.parentId || null, leaderUserId: form.leaderUserId || null }
    if (editingId.value) {
      await configApi.updateDept(editingId.value, payload)
      message.success('部门已更新')
    } else {
      await configApi.createDept(payload)
      message.success('部门已创建')
    }
    modalOpen.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: DeptVO) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  await configApi.updateDeptStatus(row.id, next)
  message.success(next === 'ACTIVE' ? '部门已启用' : '部门已停用')
  await load()
}

async function remove(row: DeptVO) {
  if (!window.confirm(`确认删除部门「${row.deptName}」？`)) return
  await configApi.deleteDept(row.id)
  message.success('部门已删除')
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
        <h2 class="cfg-title">部门管理</h2>
        <div class="cfg-sub">部门归属机构，最多两级；机构开放审批资格后部门才可开放</div>
      </div>
      <button class="cfg-btn primary" @click="openCreate">新增部门</button>
    </div>

    <div class="cfg-toolbar">
      <input v-model="keyword" class="cfg-input" placeholder="部门名称 / 编码" @keyup.enter="page = 1; load()" />
      <select v-model="orgId" class="cfg-select">
        <option value="">全部机构</option>
        <option v-for="o in orgs" :key="o.id" :value="o.id">{{ o.orgName }}</option>
      </select>
      <select v-model="status" class="cfg-select">
        <option value="">全部状态</option>
        <option value="DRAFT">草稿</option>
        <option value="ACTIVE">启用</option>
        <option value="DISABLED">停用</option>
      </select>
      <select v-model="approvalEnabled" class="cfg-select">
        <option value="">审批资格不限</option>
        <option value="1">可参与审批</option>
        <option value="0">不参与审批</option>
      </select>
      <button class="cfg-btn" @click="page = 1; load()">查询</button>
    </div>

    <div class="cfg-card">
      <table class="cfg-table">
        <thead>
          <tr>
            <th>部门编码</th>
            <th>部门名称</th>
            <th>所属机构</th>
            <th>类型</th>
            <th>负责人</th>
            <th>审批资格</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.deptCode }}</td>
            <td>{{ row.deptName }}</td>
            <td>{{ orgs.find((o) => o.id === row.orgId)?.orgName || '—' }}</td>
            <td>{{ row.deptType }}</td>
            <td>{{ row.leaderName || '—' }}</td>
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
            <td class="actions">
              <button class="cfg-link" @click="openEdit(row)">编辑</button>
              <button class="cfg-link" @click="toggleStatus(row)">
                {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
              </button>
              <button class="cfg-link danger" @click="remove(row)">删除</button>
            </td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="8" class="cfg-empty">暂无部门</td>
          </tr>
        </tbody>
      </table>
      <div class="cfg-pager">
        <span>共 {{ total }} 条</span>
        <Pagination :page="page" :page-size="pageSize" :total="total" @update:page="onPageChange"
          @update:page-size="onSizeChange" />
      </div>
    </div>

    <Modal v-model:open="modalOpen" :title="editingId ? '编辑部门' : '新增部门'" width="680px">
      <div class="cfg-form">
        <label>部门编码<input v-model="form.deptCode" class="cfg-input" /></label>
        <label>部门名称<input v-model="form.deptName" class="cfg-input" /></label>
        <label>
          所属机构
          <select v-model="form.orgId" class="cfg-select">
            <option value="">请选择机构</option>
            <option v-for="o in orgs.filter((x) => x.status === 'ACTIVE')" :key="o.id" :value="o.id">
              {{ o.orgName }}
            </option>
          </select>
        </label>
        <label>
          上级部门
          <select v-model="form.parentId" class="cfg-select">
            <option value="">无（一级部门）</option>
            <option v-for="d in parentOptions" :key="d.id" :value="d.id">{{ d.deptName }}</option>
          </select>
        </label>
        <label>
          部门类型
          <select v-model="form.deptType" class="cfg-select">
            <option value="BUSINESS">业务部门</option>
            <option value="FUNCTION">职能部门</option>
            <option value="SPECIALIZED">专营部门</option>
          </select>
        </label>
        <label>负责人用户ID<input v-model="form.leaderUserId" class="cfg-input" placeholder="选填" /></label>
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
        <label class="full">说明<input v-model="form.remark" class="cfg-input" /></label>
        <p v-if="currentOrg && currentOrg.approvalEnabled !== 1" class="full cfg-hint">
          所属机构未开放审批资格，部门暂不可开放审批资格
        </p>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="modalOpen = false">取消</button>
        <button class="cfg-btn primary" :disabled="saving" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>
