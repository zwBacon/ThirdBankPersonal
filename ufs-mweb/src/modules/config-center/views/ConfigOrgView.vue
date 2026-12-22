<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pagination from '@/components/Pagination.vue'
import { message } from '@/composables/useMessage'
import { configApi } from '../api'
import type { OrgVO } from '../types'
import '../config.css'

const loading = ref(false)
const rows = ref<OrgVO[]>([])
const allOrgs = ref<OrgVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const orgType = ref('')
const status = ref('')
const approvalEnabled = ref('')

const modalOpen = ref(false)
const editingId = ref<string | null>(null)
const saving = ref(false)
const form = reactive({
  orgCode: '',
  orgName: '',
  shortName: '',
  appCode: 'PLATFORM',
  orgType: 'BRANCH',
  parentOrgId: '',
  approvalEnabled: 0,
  leaderName: '',
  contactPhone: '',
  address: '',
  status: 'DRAFT',
  sortNo: 0,
  remark: '',
})

const isHeadOffice = computed(() => form.orgType === 'HEAD_OFFICE')
const parentOptions = computed(() =>
  allOrgs.value.filter((o) => o.id !== editingId.value && o.status === 'ACTIVE'),
)

async function load() {
  loading.value = true
  try {
    const res = await configApi.orgPage({
      pageNum: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      orgType: orgType.value || undefined,
      status: status.value || undefined,
      approvalEnabled: approvalEnabled.value || undefined,
    })
    rows.value = res.records
    total.value = Number(res.total)
    allOrgs.value = await configApi.orgs()
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = null
  Object.assign(form, {
    orgCode: '', orgName: '', shortName: '', appCode: 'PLATFORM', orgType: 'BRANCH',
    parentOrgId: '', approvalEnabled: 0, leaderName: '', contactPhone: '', address: '',
    status: 'DRAFT', sortNo: 0, remark: '',
  })
}

function openCreate() {
  resetForm()
  modalOpen.value = true
}

function openEdit(row: OrgVO) {
  editingId.value = row.id
  Object.assign(form, {
    orgCode: row.orgCode,
    orgName: row.orgName,
    shortName: row.shortName || '',
    appCode: row.appCode,
    orgType: row.orgType,
    parentOrgId: row.parentOrgId || '',
    approvalEnabled: row.approvalEnabled,
    leaderName: row.leaderName || '',
    contactPhone: row.contactPhone || '',
    address: row.address || '',
    status: row.status,
    sortNo: row.sortNo,
    remark: row.remark || '',
  })
  modalOpen.value = true
}

async function save() {
  saving.value = true
  try {
    const payload = {
      ...form,
      parentOrgId: isHeadOffice.value ? null : form.parentOrgId || null,
      parentId: isHeadOffice.value ? 0 : form.parentOrgId || null,
    }
    if (editingId.value) {
      await configApi.updateOrg(editingId.value, payload)
      message.success('机构已更新')
    } else {
      await configApi.createOrg(payload)
      message.success('机构已创建')
    }
    modalOpen.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: OrgVO) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  await configApi.updateOrgStatus(row.id, next)
  message.success(next === 'ACTIVE' ? '机构已启用' : '机构已停用')
  await load()
}

async function remove(row: OrgVO) {
  if (!window.confirm(`确认删除机构「${row.orgName}」？`)) return
  await configApi.deleteOrg(row.id)
  message.success('机构已删除')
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
        <h2 class="cfg-title">机构管理</h2>
        <div class="cfg-sub">总行 / 分行 / 支行 / 专营机构四级，机构可设置是否参与审批</div>
      </div>
      <button class="cfg-btn primary" @click="openCreate">新增机构</button>
    </div>

    <div class="cfg-toolbar">
      <input v-model="keyword" class="cfg-input" placeholder="机构名称 / 编码" @keyup.enter="page = 1; load()" />
      <select v-model="orgType" class="cfg-select">
        <option value="">全部类型</option>
        <option value="HEAD_OFFICE">总行</option>
        <option value="BRANCH">分行</option>
        <option value="SUB_BRANCH">支行</option>
        <option value="SPECIALIZED">专营机构</option>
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
            <th>机构编码</th>
            <th>机构名称</th>
            <th>类型</th>
            <th>层级</th>
            <th>上级机构</th>
            <th>审批资格</th>
            <th>状态</th>
            <th>排序</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.orgCode }}</td>
            <td>{{ row.orgName }}</td>
            <td>{{ row.orgType }}</td>
            <td>{{ row.orgLevel }}</td>
            <td>{{ allOrgs.find((o) => o.id === row.parentOrgId)?.orgName || '—' }}</td>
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
            <td>{{ row.sortNo }}</td>
            <td class="actions">
              <button class="cfg-link" @click="openEdit(row)">编辑</button>
              <button class="cfg-link" @click="toggleStatus(row)">
                {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
              </button>
              <button class="cfg-link danger" @click="remove(row)">删除</button>
            </td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="9" class="cfg-empty">暂无机构</td>
          </tr>
        </tbody>
      </table>
      <div class="cfg-pager">
        <span>共 {{ total }} 条</span>
        <Pagination :page="page" :page-size="pageSize" :total="total" @update:page="onPageChange"
          @update:page-size="onSizeChange" />
      </div>
    </div>

    <Modal v-model:open="modalOpen" :title="editingId ? '编辑机构' : '新增机构'" width="720px">
      <div class="cfg-form">
        <label>机构编码<input v-model="form.orgCode" class="cfg-input" /></label>
        <label>机构名称<input v-model="form.orgName" class="cfg-input" /></label>
        <label>机构简称<input v-model="form.shortName" class="cfg-input" /></label>
        <label>
          机构类型
          <select v-model="form.orgType" class="cfg-select" :disabled="!!editingId">
            <option value="HEAD_OFFICE">总行</option>
            <option value="BRANCH">分行</option>
            <option value="SUB_BRANCH">支行</option>
            <option value="SPECIALIZED">专营机构</option>
          </select>
        </label>
        <label>
          上级机构
          <select v-model="form.parentOrgId" class="cfg-select" :disabled="isHeadOffice">
            <option value="">请选择上级机构</option>
            <option v-for="o in parentOptions" :key="o.id" :value="o.id">{{ o.orgName }}（{{ o.orgType }}）</option>
          </select>
        </label>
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
        <label>负责人<input v-model="form.leaderName" class="cfg-input" /></label>
        <label>联系电话<input v-model="form.contactPhone" class="cfg-input" /></label>
        <label>排序<input v-model.number="form.sortNo" type="number" class="cfg-input" /></label>
        <label class="full">地址<input v-model="form.address" class="cfg-input" /></label>
        <label class="full">说明<input v-model="form.remark" class="cfg-input" /></label>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="modalOpen = false">取消</button>
        <button class="cfg-btn primary" :disabled="saving" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>
