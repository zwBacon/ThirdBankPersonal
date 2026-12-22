<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pagination from '@/components/Pagination.vue'
import { message } from '@/composables/useMessage'
import { configApi } from '../api'
import type { DeptVO, OrgVO, PositionVO, RoleVO, UserVO } from '../types'
import '../config.css'

const loading = ref(false)
const rows = ref<UserVO[]>([])
const orgs = ref<OrgVO[]>([])
const depts = ref<DeptVO[]>([])
const roles = ref<RoleVO[]>([])
const positions = ref<PositionVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const orgId = ref('')
const deptId = ref('')
const status = ref('')
const approvalEnabled = ref('')

const modalOpen = ref(false)
const editingId = ref<string | null>(null)
const saving = ref(false)
const form = reactive({
  username: '',
  realName: '',
  employeeNo: '',
  mobile: '',
  email: '',
  userType: 'EMPLOYEE',
  status: 'DRAFT',
  orgId: '',
  deptId: '',
  positionId: '',
  approvalEnabled: 0,
  password: '',
  effectiveStart: '',
  effectiveEnd: '',
  mfaFlag: 0,
  exceptionScope: '',
  remark: '',
  roleIds: [] as string[],
})

const filterDepts = computed(() => depts.value.filter((d) => !orgId.value || d.orgId === orgId.value))
const modalDepts = computed(() => depts.value.filter((d) => !form.orgId || d.orgId === form.orgId))
const modalPositions = computed(() =>
  positions.value.filter((p) => !form.deptId || p.deptId === form.deptId),
)

async function load() {
  loading.value = true
  try {
    const res = await configApi.userPage({
      pageNum: page.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
      orgId: orgId.value || undefined,
      deptId: deptId.value || undefined,
      status: status.value || undefined,
      approvalEnabled: approvalEnabled.value || undefined,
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

async function loadPositions(deptIdValue: string) {
  if (!deptIdValue) {
    positions.value = []
    return
  }
  positions.value = await configApi.positions({ deptId: deptIdValue })
}

function resetForm() {
  editingId.value = null
  Object.assign(form, {
    username: '', realName: '', employeeNo: '', mobile: '', email: '', userType: 'EMPLOYEE',
    status: 'DRAFT', orgId: '', deptId: '', positionId: '', approvalEnabled: 0, password: '',
    effectiveStart: '', effectiveEnd: '', mfaFlag: 0, exceptionScope: '', remark: '',
    roleIds: [] as string[],
  })
}

function openCreate() {
  resetForm()
  modalOpen.value = true
}

async function openEdit(row: UserVO) {
  editingId.value = row.id
  Object.assign(form, {
    username: row.username,
    realName: row.realName,
    employeeNo: row.employeeNo || '',
    mobile: row.mobile || '',
    email: row.email || '',
    userType: row.userType || 'EMPLOYEE',
    status: row.status,
    orgId: row.mainOrgId || '',
    deptId: row.mainDeptId || '',
    positionId: row.mainPositionId || '',
    approvalEnabled: row.approvalEnabled,
    password: '',
    effectiveStart: row.effectiveStart ? row.effectiveStart.replace(' ', 'T').slice(0, 16) : '',
    effectiveEnd: row.effectiveEnd ? row.effectiveEnd.replace(' ', 'T').slice(0, 16) : '',
    mfaFlag: row.mfaFlag || 0,
    exceptionScope: row.exceptionScope || '',
    remark: '',
    roleIds: [...row.roleIds],
  })
  await loadPositions(form.deptId)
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
    const payload = {
      username: form.username,
      realName: form.realName,
      employeeNo: form.employeeNo || null,
      mobile: form.mobile || null,
      email: form.email || null,
      userType: form.userType,
      status: form.status,
      mainOrgId: form.orgId || null,
      mainDeptId: form.deptId || null,
      mainPositionId: form.positionId || null,
      approvalEnabled: form.approvalEnabled,
      password: form.password || undefined,
      effectiveStart: form.effectiveStart ? form.effectiveStart.replace('T', ' ') : null,
      effectiveEnd: form.effectiveEnd ? form.effectiveEnd.replace('T', ' ') : null,
      mfaFlag: form.mfaFlag,
      exceptionScope: form.exceptionScope || null,
      remark: form.remark || null,
      roleIds: form.roleIds,
    }
    if (editingId.value) {
      await configApi.updateUser(editingId.value, payload)
      message.success('用户已更新')
    } else {
      await configApi.createUser(payload)
      message.success('用户已创建')
    }
    modalOpen.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: UserVO) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  const reason = next === 'DISABLED' ? window.prompt('请输入停用原因') || '' : undefined
  await configApi.updateUserStatus(row.id, next, reason)
  message.success(next === 'ACTIVE' ? '用户已启用' : '用户已停用')
  await load()
}

async function resetPassword(row: UserVO) {
  const password = window.prompt(`重置用户「${row.realName}」密码`)
  if (!password) return
  await configApi.resetUserPassword(row.id, password)
  message.success('密码已重置')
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
        <h2 class="cfg-title">用户管理</h2>
        <div class="cfg-sub">用户主机构 / 主部门 / 主岗位须逐级一致；审批资格需审批类角色与四段审批条件同时满足</div>
      </div>
      <button class="cfg-btn primary" @click="openCreate">新增用户</button>
    </div>

    <div class="cfg-toolbar">
      <input v-model="keyword" class="cfg-input" placeholder="登录名 / 姓名 / 员工编号" @keyup.enter="page = 1; load()" />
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
        <option value="LOCKED">锁定</option>
        <option value="EXPIRED">过期</option>
      </select>
      <select v-model="approvalEnabled" class="cfg-select">
        <option value="">审批资格不限</option>
        <option value="1">可被选为审批人</option>
        <option value="0">不可审批</option>
      </select>
      <button class="cfg-btn" @click="page = 1; load()">查询</button>
    </div>

    <div class="cfg-card">
      <table class="cfg-table">
        <thead>
          <tr>
            <th>登录名</th>
            <th>姓名</th>
            <th>员工编号</th>
            <th>主机构</th>
            <th>主部门</th>
            <th>主岗位</th>
            <th>角色</th>
            <th>审批资格</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.username }}</td>
            <td>{{ row.realName }}</td>
            <td>{{ row.employeeNo || '—' }}</td>
            <td>{{ row.orgName || '—' }}</td>
            <td>{{ row.deptName || '—' }}</td>
            <td>{{ row.positionName || '—' }}</td>
            <td>{{ row.roleNames.join('、') || '—' }}</td>
            <td>
              <span class="cfg-tag" :class="row.approvalEnabled === 1 ? 'green' : 'gray'">
                {{ row.approvalEnabled === 1 ? '可审批' : '不参与' }}
              </span>
            </td>
            <td>
              <span class="cfg-tag" :class="row.status === 'ACTIVE' ? 'green' : 'gray'">
                {{ row.status === 'ACTIVE' ? '启用' : row.status === 'DRAFT' ? '草稿' : row.status }}
              </span>
            </td>
            <td class="actions">
              <button class="cfg-link" @click="openEdit(row)">编辑</button>
              <button class="cfg-link" @click="toggleStatus(row)">
                {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
              </button>
              <button class="cfg-link" @click="resetPassword(row)">重置密码</button>
            </td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="10" class="cfg-empty">暂无用户</td>
          </tr>
        </tbody>
      </table>
      <div class="cfg-pager">
        <span>共 {{ total }} 条</span>
        <Pagination :page="page" :page-size="pageSize" :total="total" @update:page="onPageChange"
          @update:page-size="onSizeChange" />
      </div>
    </div>

    <Modal v-model:open="modalOpen" :title="editingId ? '编辑用户' : '新增用户'" width="820px">
      <div class="cfg-form">
        <label>登录名<input v-model="form.username" class="cfg-input" /></label>
        <label>姓名<input v-model="form.realName" class="cfg-input" /></label>
        <label>员工编号<input v-model="form.employeeNo" class="cfg-input" /></label>
        <label>手机号<input v-model="form.mobile" class="cfg-input" /></label>
        <label>邮箱<input v-model="form.email" class="cfg-input" /></label>
        <label>
          用户类型
          <select v-model="form.userType" class="cfg-select">
            <option value="EMPLOYEE">员工</option>
            <option value="OUTSOURCE">外包</option>
            <option value="SYSTEM">系统</option>
          </select>
        </label>
        <label>
          状态
          <select v-model="form.status" class="cfg-select">
            <option value="DRAFT">草稿</option>
            <option value="ACTIVE">启用</option>
            <option value="DISABLED">停用</option>
            <option value="LOCKED">锁定</option>
          </select>
        </label>
        <label>
          主机构
          <select v-model="form.orgId" class="cfg-select" @change="form.deptId = ''; form.positionId = ''; positions = []">
            <option value="">请选择机构</option>
            <option v-for="o in orgs.filter((x) => x.status === 'ACTIVE')" :key="o.id" :value="o.id">
              {{ o.orgName }}
            </option>
          </select>
        </label>
        <label>
          主部门
          <select v-model="form.deptId" class="cfg-select" @change="form.positionId = ''; loadPositions(form.deptId)">
            <option value="">请选择部门</option>
            <option v-for="d in modalDepts" :key="d.id" :value="d.id">{{ d.deptName }}</option>
          </select>
        </label>
        <label>
          主岗位
          <select v-model="form.positionId" class="cfg-select">
            <option value="">请选择岗位</option>
            <option v-for="p in modalPositions" :key="p.id" :value="p.id">{{ p.positionName }}</option>
          </select>
        </label>
        <label>
          是否可被选为审批人
          <select v-model.number="form.approvalEnabled" class="cfg-select">
            <option :value="1">是</option>
            <option :value="0">否</option>
          </select>
        </label>
        <label>生效开始<input v-model="form.effectiveStart" type="datetime-local" class="cfg-input" /></label>
        <label>生效结束<input v-model="form.effectiveEnd" type="datetime-local" class="cfg-input" /></label>
        <label>
          多因素认证
          <select v-model.number="form.mfaFlag" class="cfg-select">
            <option :value="1">启用</option>
            <option :value="0">关闭</option>
          </select>
        </label>
        <label>例外数据范围<input v-model="form.exceptionScope" class="cfg-input" placeholder="选填" /></label>
        <label v-if="!editingId">初始密码<input v-model="form.password" class="cfg-input" placeholder="默认 Aurum@123456" /></label>
        <label class="full">说明<input v-model="form.remark" class="cfg-input" /></label>
        <div class="full">
          <div class="cfg-label">关联角色（配置类与审批类互斥）</div>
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
