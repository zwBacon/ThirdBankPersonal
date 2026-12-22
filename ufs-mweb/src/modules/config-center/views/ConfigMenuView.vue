<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import Pagination from '@/components/Pagination.vue'
import { message } from '@/composables/useMessage'
import { configApi } from '../api'
import type { AppVO, MenuVO } from '../types'
import '../config.css'

const loading = ref(false)
const apps = ref<AppVO[]>([])
const rows = ref<MenuVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(20)
const appCode = ref('')
const keyword = ref('')

const modalOpen = ref(false)
const editing = ref<MenuVO | null>(null)
const form = reactive({
  menuName: '',
  sortNo: 0,
  visible: 1,
  status: 'ENABLED',
  icon: '',
})

const appNameMap = computed(() =>
  Object.fromEntries(apps.value.map((app) => [app.appCode, app.appName])),
)
const parentNameMap = computed(() =>
  Object.fromEntries(rows.value.map((row) => [row.menuCode, row.menuName])),
)

async function load() {
  loading.value = true
  try {
    const res = await configApi.menuPage({
      pageNum: page.value,
      pageSize: pageSize.value,
      appCode: appCode.value || undefined,
      keyword: keyword.value || undefined,
    })
    rows.value = res.records
    total.value = Number(res.total)
  } finally {
    loading.value = false
  }
}

function openEdit(row: MenuVO) {
  editing.value = row
  form.menuName = row.menuName
  form.sortNo = row.sortNo
  form.visible = row.visible
  form.status = row.status
  form.icon = row.icon || ''
  modalOpen.value = true
}

async function save() {
  if (!editing.value) return
  await configApi.updateMenu(editing.value.id, { ...form })
  message.success('菜单已更新')
  modalOpen.value = false
  await load()
}

async function toggleVisible(row: MenuVO) {
  await configApi.updateMenu(row.id, { visible: row.visible === 1 ? 0 : 1 })
  message.success(row.visible === 1 ? '菜单已隐藏' : '菜单已显示')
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
        <h2 class="cfg-title">菜单管理</h2>
        <div class="cfg-sub">
          菜单由服务启动时扫描 menu-manifest.json 自动生成，这里只调整名称、排序与显隐
        </div>
      </div>
      <button class="cfg-btn" :disabled="loading" @click="load">刷新</button>
    </div>

    <div class="cfg-toolbar">
      <select v-model="appCode" class="cfg-select" @change="page = 1; load()">
        <option value="">全部业务中心</option>
        <option v-for="app in apps" :key="app.appCode" :value="app.appCode">{{ app.appName }}</option>
      </select>
      <input v-model="keyword" class="cfg-input" placeholder="菜单名称 / 编码 / 路由" @keyup.enter="page = 1; load()" />
      <button class="cfg-btn" @click="page = 1; load()">查询</button>
    </div>

    <div class="cfg-card">
      <table class="cfg-table">
        <thead>
          <tr>
            <th>菜单编码</th>
            <th>名称</th>
            <th>类型</th>
            <th>业务中心</th>
            <th>上级</th>
            <th>路由</th>
            <th>权限码</th>
            <th>排序</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>{{ row.menuCode }}</td>
            <td>{{ row.menuName }}</td>
            <td><span class="cfg-tag" :class="row.menuType === 'DIRECTORY' ? 'gray' : ''">{{ row.menuType }}</span></td>
            <td>{{ appNameMap[row.appCode] || row.appCode }}</td>
            <td>{{ row.parentCode ? parentNameMap[row.parentCode] || row.parentCode : '—' }}</td>
            <td>{{ row.routeName || '—' }}</td>
            <td>{{ row.permissionCode || '—' }}</td>
            <td>{{ row.sortNo }}</td>
            <td>
              <span class="cfg-tag" :class="row.status === 'ENABLED' ? 'green' : 'gray'">
                {{ row.status === 'ENABLED' ? '启用' : '停用' }}
              </span>
              <span class="cfg-tag gray">{{ row.visible === 1 ? '显示' : '隐藏' }}</span>
            </td>
            <td class="actions">
              <button class="cfg-link" @click="openEdit(row)">编辑</button>
              <button class="cfg-link" @click="toggleVisible(row)">{{ row.visible === 1 ? '隐藏' : '显示' }}</button>
            </td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="10" class="cfg-empty">暂无菜单，请先启动服务完成扫描</td>
          </tr>
        </tbody>
      </table>
      <div class="cfg-pager">
        <span>共 {{ total }} 条</span>
        <Pagination :page="page" :page-size="pageSize" :total="total" @update:page="page = $event; load()"
          @update:page-size="pageSize = $event; page = 1; load()" />
      </div>
    </div>

    <Modal v-model:open="modalOpen" title="编辑菜单" width="560px">
      <div class="cfg-form">
        <label>菜单名称<input v-model="form.menuName" class="cfg-input" /></label>
        <label>排序<input v-model.number="form.sortNo" type="number" class="cfg-input" /></label>
        <label>
          显示
          <select v-model.number="form.visible" class="cfg-select">
            <option :value="1">显示</option>
            <option :value="0">隐藏</option>
          </select>
        </label>
        <label>
          状态
          <select v-model="form.status" class="cfg-select">
            <option value="ENABLED">启用</option>
            <option value="DISABLED">停用</option>
          </select>
        </label>
        <label class="full">图标 SVG Path<input v-model="form.icon" class="cfg-input" /></label>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="modalOpen = false">取消</button>
        <button class="cfg-btn primary" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>
