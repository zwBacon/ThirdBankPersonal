<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import { message } from '@/composables/useMessage'
import { configApi } from '../api'
import type { AppVO } from '../types'
import '../config.css'

const loading = ref(false)
const apps = ref<AppVO[]>([])
const modalOpen = ref(false)
const editing = ref<AppVO | null>(null)
const saving = ref(false)
const form = reactive({
  appName: '',
  icon: '',
  sortNo: 0,
  visible: 1,
  status: 'ENABLED',
  remark: '',
})

async function load() {
  loading.value = true
  try {
    apps.value = await configApi.apps()
  } finally {
    loading.value = false
  }
}

function openEdit(app: AppVO) {
  editing.value = app
  form.appName = app.appName
  form.icon = app.icon || ''
  form.sortNo = app.sortNo
  form.visible = app.visible ?? 1
  form.status = app.status
  form.remark = app.remark || ''
  modalOpen.value = true
}

async function save() {
  if (!editing.value) return
  saving.value = true
  try {
    await configApi.updateApp(editing.value.id, { ...form })
    message.success('业务中心已更新')
    modalOpen.value = false
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="cfg-page">
    <div class="cfg-head">
      <div>
        <h2 class="cfg-title">业务中心</h2>
        <div class="cfg-sub">仅系统管理员可维护；业务中心不提供路由配置，只维护名称、图标、排序与是否展示</div>
      </div>
      <button class="cfg-btn" :disabled="loading" @click="load">刷新</button>
    </div>

    <div class="cfg-card">
      <table class="cfg-table">
        <thead>
          <tr>
            <th>编码</th>
            <th>名称</th>
            <th>图标</th>
            <th>类型</th>
            <th>排序</th>
            <th>是否展示</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="app in apps" :key="app.id">
            <td>{{ app.appCode }}</td>
            <td>{{ app.appName }}</td>
            <td>{{ app.icon || '—' }}</td>
            <td>{{ app.appType }}</td>
            <td>{{ app.sortNo }}</td>
            <td>
              <span class="cfg-tag" :class="app.visible === 1 ? 'green' : 'gray'">
                {{ app.visible === 1 ? '展示' : '隐藏' }}
              </span>
            </td>
            <td>
              <span class="cfg-tag" :class="app.status === 'ENABLED' ? 'green' : 'gray'">
                {{ app.status === 'ENABLED' ? '启用' : '停用' }}
              </span>
            </td>
            <td>
              <button class="cfg-link" @click="openEdit(app)">编辑</button>
            </td>
          </tr>
          <tr v-if="!apps.length && !loading">
            <td colspan="8" class="cfg-empty">暂无业务中心</td>
          </tr>
        </tbody>
      </table>
    </div>

    <Modal v-model:open="modalOpen" title="编辑业务中心" width="560px">
      <div class="cfg-form">
        <label>中心名称<input v-model="form.appName" class="cfg-input" /></label>
        <label>图标<input v-model="form.icon" class="cfg-input" placeholder="图标名称或地址" /></label>
        <label>排序<input v-model.number="form.sortNo" type="number" class="cfg-input" /></label>
        <label>
          是否展示
          <select v-model.number="form.visible" class="cfg-select">
            <option :value="1">展示</option>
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
        <label class="full">备注<input v-model="form.remark" class="cfg-input" /></label>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="modalOpen = false">取消</button>
        <button class="cfg-btn primary" :disabled="saving" @click="save">保存</button>
      </div>
    </Modal>
  </div>
</template>
