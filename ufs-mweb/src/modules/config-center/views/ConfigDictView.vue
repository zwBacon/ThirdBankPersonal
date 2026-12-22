<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Modal from '@/components/Modal.vue'
import { message } from '@/composables/useMessage'
import { configApi } from '../api'
import type { AppVO, DictItemVO, DictTypeVO } from '../types'
import '../config.css'

const apps = ref<AppVO[]>([])
const types = ref<DictTypeVO[]>([])
const items = ref<DictItemVO[]>([])
const selected = ref<DictTypeVO | null>(null)
const loadingItems = ref(false)

const typeModalOpen = ref(false)
const editingTypeId = ref<string | null>(null)
const typeForm = reactive({
  dictTypeCode: '',
  dictTypeName: '',
  appCode: 'CONFIG',
  storageType: 'LOCAL',
  status: 'ENABLED',
  remark: '',
})

const itemModalOpen = ref(false)
const editingItemId = ref<string | null>(null)
const itemForm = reactive({
  itemCode: '',
  itemLabel: '',
  itemValue: '',
  sortNo: 0,
  status: 'ENABLED',
  remark: '',
})

const appNameMap = computed(() =>
  Object.fromEntries(apps.value.map((app) => [app.appCode, app.appName])),
)
const isRemote = computed(() => selected.value?.storageType === 'REMOTE')

async function loadTypes() {
  types.value = await configApi.dictTypes()
  if (selected.value) {
    selected.value = types.value.find((t) => t.id === selected.value?.id) || null
  }
}

async function selectType(type: DictTypeVO) {
  selected.value = type
  if (type.storageType === 'REMOTE') {
    items.value = []
    return
  }
  loadingItems.value = true
  try {
    items.value = await configApi.dictItems(type.dictTypeCode)
  } finally {
    loadingItems.value = false
  }
}

function openCreateType() {
  editingTypeId.value = null
  Object.assign(typeForm, {
    dictTypeCode: '',
    dictTypeName: '',
    appCode: 'CONFIG',
    storageType: 'LOCAL',
    status: 'ENABLED',
    remark: '',
  })
  typeModalOpen.value = true
}

function openEditType(type: DictTypeVO) {
  editingTypeId.value = type.id
  Object.assign(typeForm, {
    dictTypeCode: type.dictTypeCode,
    dictTypeName: type.dictTypeName,
    appCode: type.appCode,
    storageType: type.storageType,
    status: type.status,
    remark: type.remark || '',
  })
  typeModalOpen.value = true
}

async function saveType() {
  if (editingTypeId.value) {
    await configApi.updateDictType(editingTypeId.value, { ...typeForm })
    message.success('字典类型已更新')
  } else {
    await configApi.createDictType({ ...typeForm })
    message.success('字典类型已创建')
  }
  typeModalOpen.value = false
  await loadTypes()
}

async function removeType(type: DictTypeVO) {
  if (!window.confirm(`确认删除字典类型「${type.dictTypeName}」？`)) return
  await configApi.deleteDictType(type.id)
  message.success('字典类型已删除')
  if (selected.value?.id === type.id) {
    selected.value = null
    items.value = []
  }
  await loadTypes()
}

function openCreateItem() {
  if (!selected.value) return
  editingItemId.value = null
  Object.assign(itemForm, {
    itemCode: '',
    itemLabel: '',
    itemValue: '',
    sortNo: 0,
    status: 'ENABLED',
    remark: '',
  })
  itemModalOpen.value = true
}

function openEditItem(item: DictItemVO) {
  editingItemId.value = item.id
  Object.assign(itemForm, {
    itemCode: item.itemCode,
    itemLabel: item.itemLabel,
    itemValue: item.itemValue,
    sortNo: item.sortNo,
    status: item.status,
    remark: item.remark || '',
  })
  itemModalOpen.value = true
}

async function saveItem() {
  if (!selected.value) return
  if (editingItemId.value) {
    await configApi.updateDictItem(editingItemId.value, { ...itemForm })
    message.success('字典项已更新')
  } else {
    await configApi.createDictItem(selected.value.dictTypeCode, { ...itemForm })
    message.success('字典项已创建')
  }
  itemModalOpen.value = false
  await selectType(selected.value)
}

async function removeItem(item: DictItemVO) {
  if (!window.confirm(`确认删除字典项「${item.itemLabel}」？`)) return
  await configApi.deleteDictItem(item.id)
  message.success('字典项已删除')
  if (selected.value) await selectType(selected.value)
}

onMounted(async () => {
  apps.value = await configApi.apps()
  await loadTypes()
})
</script>

<template>
  <div class="cfg-page">
    <div class="cfg-head">
      <div>
        <h2 class="cfg-title">字典管理</h2>
        <div class="cfg-sub">字典类型统一在配置中心维护；值按存储方式分库，业务库字典由各中心自行维护</div>
      </div>
      <button class="cfg-btn primary" @click="openCreateType">新增字典类型</button>
    </div>

    <div class="cfg-split">
      <div class="cfg-card">
        <table class="cfg-table">
          <thead>
            <tr>
              <th>类型编码</th>
              <th>名称</th>
              <th>中心</th>
              <th>存储</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="type in types" :key="type.id" :style="selected?.id === type.id ? 'background: rgba(124,92,255,.08)' : ''">
              <td>
                <button class="cfg-link" @click="selectType(type)">{{ type.dictTypeCode }}</button>
              </td>
              <td>{{ type.dictTypeName }}</td>
              <td>{{ appNameMap[type.appCode] || type.appCode }}</td>
              <td>
                <span class="cfg-tag" :class="type.storageType === 'LOCAL' ? 'green' : 'gray'">
                  {{ type.storageType === 'LOCAL' ? '本库' : '业务库' }}
                </span>
              </td>
              <td class="actions">
                <button class="cfg-link" @click="openEditType(type)">编辑</button>
                <button class="cfg-link danger" @click="removeType(type)">删除</button>
              </td>
            </tr>
            <tr v-if="!types.length">
              <td colspan="5" class="cfg-empty">暂无字典类型</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="cfg-card">
        <div class="cfg-toolbar" style="padding: 12px 14px">
          <strong style="font-size: 13px">{{ selected ? selected.dictTypeName : '请选择字典类型' }}</strong>
          <button v-if="selected && !isRemote" class="cfg-btn primary" @click="openCreateItem">新增字典项</button>
        </div>
        <div v-if="isRemote" class="cfg-notice" style="margin: 0 14px 14px">
          「{{ selected?.dictTypeName }}」的字典值存储在 {{ appNameMap[selected!.appCode] || selected!.appCode }} 业务库，
          请在对应业务中心维护，配置中心仅登记类型元数据。
        </div>
        <table v-if="selected && !isRemote" class="cfg-table">
          <thead>
            <tr>
              <th>字典项编码</th>
              <th>名称</th>
              <th>值</th>
              <th>排序</th>
              <th>状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in items" :key="item.id">
              <td>{{ item.itemCode }}</td>
              <td>{{ item.itemLabel }}</td>
              <td>{{ item.itemValue }}</td>
              <td>{{ item.sortNo }}</td>
              <td>
                <span class="cfg-tag" :class="item.status === 'ENABLED' ? 'green' : 'gray'">
                  {{ item.status === 'ENABLED' ? '启用' : '停用' }}
                </span>
              </td>
              <td class="actions">
                <button class="cfg-link" @click="openEditItem(item)">编辑</button>
                <button class="cfg-link danger" @click="removeItem(item)">删除</button>
              </td>
            </tr>
            <tr v-if="!items.length && !loadingItems">
              <td colspan="6" class="cfg-empty">暂无字典项</td>
            </tr>
          </tbody>
        </table>
        <div v-else-if="!selected" class="cfg-empty">从左侧选择字典类型查看字典项</div>
      </div>
    </div>

    <Modal v-model:open="typeModalOpen" :title="editingTypeId ? '编辑字典类型' : '新增字典类型'" width="620px">
      <div class="cfg-form">
        <label>类型编码<input v-model="typeForm.dictTypeCode" class="cfg-input" :disabled="!!editingTypeId" /></label>
        <label>类型名称<input v-model="typeForm.dictTypeName" class="cfg-input" /></label>
        <label>
          业务中心
          <select v-model="typeForm.appCode" class="cfg-select">
            <option v-for="app in apps" :key="app.appCode" :value="app.appCode">{{ app.appName }}</option>
          </select>
        </label>
        <label>
          存储方式
          <select v-model="typeForm.storageType" class="cfg-select">
            <option value="LOCAL">本库存储</option>
            <option value="REMOTE">业务库存储</option>
          </select>
        </label>
        <label>
          状态
          <select v-model="typeForm.status" class="cfg-select">
            <option value="ENABLED">启用</option>
            <option value="DISABLED">停用</option>
          </select>
        </label>
        <label class="full">备注<input v-model="typeForm.remark" class="cfg-input" /></label>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="typeModalOpen = false">取消</button>
        <button class="cfg-btn primary" @click="saveType">保存</button>
      </div>
    </Modal>

    <Modal v-model:open="itemModalOpen" :title="editingItemId ? '编辑字典项' : '新增字典项'" width="620px">
      <div class="cfg-form">
        <label>字典项编码<input v-model="itemForm.itemCode" class="cfg-input" /></label>
        <label>字典项名称<input v-model="itemForm.itemLabel" class="cfg-input" /></label>
        <label>字典项值<input v-model="itemForm.itemValue" class="cfg-input" placeholder="默认与编码一致" /></label>
        <label>排序<input v-model.number="itemForm.sortNo" type="number" class="cfg-input" /></label>
        <label>
          状态
          <select v-model="itemForm.status" class="cfg-select">
            <option value="ENABLED">启用</option>
            <option value="DISABLED">停用</option>
          </select>
        </label>
        <label class="full">备注<input v-model="itemForm.remark" class="cfg-input" /></label>
      </div>
      <div class="cfg-footer">
        <button class="cfg-btn" @click="itemModalOpen = false">取消</button>
        <button class="cfg-btn primary" @click="saveItem">保存</button>
      </div>
    </Modal>
  </div>
</template>
