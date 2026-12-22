<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pagination from '@/components/Pagination.vue'
import { message } from '@/composables/useMessage'
import { configApi } from '../api'
import type { AppVO, PermissionVO } from '../types'
import '../config.css'

const loading = ref(false)
const apps = ref<AppVO[]>([])
const rows = ref<PermissionVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const appCode = ref('')
const permissionType = ref('')
const keyword = ref('')

const modalOpen = ref(false)
const editing = ref<PermissionVO | null>(null)
const form = reactive({
  permissionName: '',
  status: 'ENABLED',
  sortNo: 0,
  description: '',
})

const appNameMap = computed(() =>
  Object.fromEntries(apps.value.map((app) => [app.appCode, app.appName])),
)
const typeLabelMap: Record<string, string> = {
  DIRECTORY: '目录',
  MENU: '菜单',
  PAGE: '页面',
  BUTTON: '按钮',
  API: '接口',
}

async function load() {
  loading.value = true
  try {
    const res = await configApi.permissionPage({
      pageNum: page.value,
      pageSize: pageSize.value,
      appCode: appCode.value || undefined,
      permissionType: permissionType.value || undefined,
      keyword: keyword.value || undefined,
    })
    rows.value = res.records
    total.value = Number(res.total)
  } finally {
    loading.value = false
  }
}

function openEdit(row: PermissionVO) {
  editing.value = row
  form.permissionName = row.permissionName
  form.status = row.status
  form.sortNo = row.sortNo
  form.description = row.description || ''
  modalOpen.value = true
}

async function save() {
  if (!editing.value) return
  await configApi.updatePermission(editing.value.id, { ...form })
  message.success('权限已更新')
  modalOpen.value = false
  await load()
}

async function toggleStatus(row: PermissionVO) {
  const next = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  await configApi.updatePermission(row.id, { status: next })
  message.success(next === 'ENABLED' ? '权限已启用' : '权限已停用')
  await load()
}

onMounted(async () => {
  apps.value = await configApi.apps()
  await load()
})
</script>

<template>
  <div class="cfg-page">
    <div class="cfg-head">
      <div>
        <h2 class="cfg-title">权限管理</h2>
        <div class="cfg-sub">
          页面组件与后端 API 权限均由服务启动扫描写入，不支持人工新增；可调整名称、排序与启停
        </div>
      </div>
      <button class="cfg-btn" :disabled="loading" @click="load">刷新</button>
    </div>

    <div class="cfg-toolbar">
      <select v-model="appCode" class="cfg-select" @change="page = 1; load()">
        <option value="">全部业务中心</option>
        <option v-for="app in apps" :key="app.appCode" :value="app.appCode">{{ app.appName }}</option>
      </select>
      <select v-model="permissionType" class="cfg-select" @change="page = 1; load()">
        <option value="">全部类型</option>
        <option value="PAGE">页面</option>
        <option value="BUTTON">按钮</option>
        <option value="API">接口</option>
      </select>
      <input v-model="keyword" class="cfg-input" placeholder="权限名称 / 权限码 / 接口路径"
        @keyup.enter="page = 1; load()" />
      <button class="cfg-btn" @click="page = 1; load()">查询</button>
    </div>

    <div class="cfg-card">
      <table class="cfg-table">
        <thead>
          <tr>
            <th>权限码</th>
            <th>名称</th>
            <th>类型</th>
            <th>业务中心</th>
            <th>模块</th>
            <th>页面 / 接口</th>
            <th>来源</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td style="font-family: monospace">{{ row.permissionCode }}</td>
            <td>{{ row.permissionName }}</td>
            <td><span class="cfg-tag">{{ typeLabelMap[row.permissionType] || row.permissionType }}</span></td>
            <td>{{ appNameMap[row.appCode] || row.appCode }}</td>
            <td>{{ row.moduleCode || '—' }}</td>
            <td>{{ row.apiPath || row.componentPath || row.routePath || '—' }}</td>
            <td>{{ row.source }}</td>
            <td>
              <span class="cfg-tag" :class="row.status === 'ENABLED' ? 'green' : 'gray'">
                {{ row.status === 'ENABLED' ? '启用' : '停用' }}
              </span>
            </td>
            <td class="actions">
              <button class="cfg-link" @click="openEdit(row)">编辑</button>
              <button class="cfg-link" @click="toggleStatus(row)">{{ row.status === 'ENABLED' ? '停用' : '启用' }}</button>
            </td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="9" class="cfg-empty">暂无权限，请先启动服务完成扫描</td>
          </tr>
        </tbody>
      </table>
      <div class="cfg-pager">
        <span>共 {{ total }} 条</span>
        <Pagination :page="page" :page-size="pageSize" :total="total" @update:page="page = $event; load()"
          @update:page-size="pageSize = $event; page = 1; load()" />
      </div>
    </div>

    <Modal v-model:open="modalOpen" title="编辑权限" width="560px">
      <div class="cfg-form">
        <label>权限名称<input v-model="form.permissionName" class="cfg-input" /></label>
        <label>排序<input v-model.number="form.sortNo" type="number" class="cfg-input" /></label>
        <label>
          状态
          <select v-model="form.status" class="cfg-select">
            <option value="ENABLED">启用</option>
            <option value="DISABLED">停用</option>
          </select>
        </label>
        <label class="full">描述<input v-model="form.description" class="cfg-input" /></label>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="modalOpen = false">取消</button>
        <button class="cfg-btn primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>
