<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  dictApi,
  type DictItemVO,
  type DictTypeVO,
} from '@/configservice/api/dict'
import { MODULE_OPTIONS, moduleName } from '@/configservice/constant/modules'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdAddButton,
  YdConfirmDialog,
  YdDialog,
  YdNumberInput,
  YdSelect,
  YdTag,
  YdTextarea,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { statusText } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 字典管理（《平台能力》9.3、R-020、R-021）。
 * 模块字典仅本模块可见可改，全局字典由平台维护、业务模块只读；字典项不可删除，仅可停用。
 * 页面被业务模块（如产品中心公共底座）复用时通过 moduleCode 指定模块并隐藏模块切换。
 */
const props = withDefaults(
  defineProps<{
    /** 所属模块编码，缺省配置中心 */
    moduleCode?: string
    /** 是否展示模块切换下拉 */
    showModuleSelect?: boolean
  }>(),
  { moduleCode: 'CONFIG', showModuleSelect: true },
)

const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const query = reactive({
  moduleCode: props.moduleCode as SelectValue,
  dictTypeCode: '',
  dictTypeName: '',
  status: null as SelectValue | null,
})

const loading = ref(false)
const types = ref<DictTypeVO[]>([])

async function load() {
  loading.value = true
  try {
    types.value = await dictApi.listTypes({
      moduleCode: query.moduleCode === null ? undefined : String(query.moduleCode),
      dictTypeCode: query.dictTypeCode || undefined,
      dictTypeName: query.dictTypeName || undefined,
      status: query.status === null ? undefined : String(query.status),
    })
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  load()
}

function handleReset() {
  query.dictTypeCode = ''
  query.dictTypeName = ''
  query.status = null
  load()
}

/* ==================== 字典类型新增 / 修改 ==================== */
const typeDialogVisible = ref(false)
const editingTypeId = ref<number | null>(null)
const typeSubmitting = ref(false)
const typeFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const typeForm = reactive({
  dictTypeCode: '',
  dictTypeName: '',
  remark: '',
  version: undefined as number | undefined,
})

const typeGroups = [{ key: 'base', title: '字典类型' }]

const typeRules: FormRules = {
  dictTypeCode: [{ required: true, message: '请输入字典类型编码' }],
  dictTypeName: [{ required: true, message: '请输入字典类型名称' }],
}

function openTypeCreate() {
  editingTypeId.value = null
  typeForm.dictTypeCode = ''
  typeForm.dictTypeName = ''
  typeForm.remark = ''
  typeForm.version = undefined
  typeDialogVisible.value = true
}

function openTypeEdit(row: DictTypeVO) {
  editingTypeId.value = row.id
  typeForm.dictTypeCode = row.dictTypeCode
  typeForm.dictTypeName = row.dictTypeName
  typeForm.remark = row.remark ?? ''
  typeForm.version = row.version
  typeDialogVisible.value = true
}

async function handleTypeSubmit() {
  const result = typeFormRef.value?.validate({
    dictTypeCode: typeForm.dictTypeCode,
    dictTypeName: typeForm.dictTypeName,
  })
  if (!result?.valid) return

  typeSubmitting.value = true
  try {
    if (editingTypeId.value === null) {
      await dictApi.addType({
        dictTypeCode: typeForm.dictTypeCode,
        dictTypeName: typeForm.dictTypeName,
        remark: typeForm.remark || undefined,
      })
      message.success('字典类型新增成功')
    } else {
      await dictApi.updateType(editingTypeId.value, {
        dictTypeName: typeForm.dictTypeName,
        remark: typeForm.remark || undefined,
        version: typeForm.version,
      })
      message.success('字典类型修改成功')
    }
    typeDialogVisible.value = false
    await load()
  } finally {
    typeSubmitting.value = false
  }
}

/* ==================== 字典项管理 ==================== */
const itemDialogVisible = ref(false)
const itemLoading = ref(false)
const currentType = ref<DictTypeVO | null>(null)
const items = ref<DictItemVO[]>([])

async function loadItems() {
  if (!currentType.value) return
  itemLoading.value = true
  try {
    items.value = await dictApi.listItems(currentType.value.dictTypeCode, currentType.value.moduleCode)
  } finally {
    itemLoading.value = false
  }
}

async function openItems(row: DictTypeVO) {
  currentType.value = row
  items.value = []
  itemDialogVisible.value = true
  await loadItems()
}

const itemFormVisible = ref(false)
const editingItemId = ref<number | null>(null)
const itemSubmitting = ref(false)
const itemFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const itemForm = reactive({
  itemCode: '',
  itemValue: '',
  itemLabel: '',
  sortNo: null as number | null,
  remark: '',
  version: undefined as number | undefined,
})

const itemGroups = [{ key: 'base', title: '字典项' }]

const itemRules: FormRules = {
  itemCode: [{ required: true, message: '请输入字典项编码' }],
  itemValue: [{ required: true, message: '请输入字典值' }],
  itemLabel: [{ required: true, message: '请输入字典项显示名' }],
}

function openItemCreate() {
  editingItemId.value = null
  itemForm.itemCode = ''
  itemForm.itemValue = ''
  itemForm.itemLabel = ''
  itemForm.sortNo = null
  itemForm.remark = ''
  itemForm.version = undefined
  itemFormVisible.value = true
}

function openItemEdit(row: DictItemVO) {
  editingItemId.value = row.id
  itemForm.itemCode = row.itemCode
  itemForm.itemValue = row.itemValue
  itemForm.itemLabel = row.itemLabel
  itemForm.sortNo = row.sortNo
  itemForm.remark = row.remark ?? ''
  itemForm.version = row.version
  itemFormVisible.value = true
}

async function handleItemSubmit() {
  const result = itemFormRef.value?.validate({
    itemCode: itemForm.itemCode,
    itemValue: itemForm.itemValue,
    itemLabel: itemForm.itemLabel,
  })
  if (!result?.valid || !currentType.value) return

  itemSubmitting.value = true
  try {
    if (editingItemId.value === null) {
      await dictApi.addItem({
        dictTypeId: currentType.value.id,
        itemCode: itemForm.itemCode,
        itemValue: itemForm.itemValue,
        itemLabel: itemForm.itemLabel,
        sortNo: itemForm.sortNo,
        remark: itemForm.remark || undefined,
      })
      message.success('字典项新增成功')
    } else {
      await dictApi.updateItem(editingItemId.value, {
        itemLabel: itemForm.itemLabel,
        sortNo: itemForm.sortNo,
        remark: itemForm.remark || undefined,
        version: itemForm.version,
      })
      message.success('字典项修改成功')
    }
    itemFormVisible.value = false
    await loadItems()
  } finally {
    itemSubmitting.value = false
  }
}

function toggleItem(row: DictItemVO) {
  const target = row.enabledFlag === 1 ? 0 : 1
  askConfirm(
    '字典项启停',
    `确认${target === 1 ? '启用' : '停用'}字典项「${row.itemLabel}」？`,
    target === 0,
    async () => {
      await dictApi.changeItemEnabled(row.id, target)
      message.success(target === 1 ? '字典项已启用' : '字典项已停用')
      await loadItems()
    },
  )
}

/* ==================== 确认弹窗 ==================== */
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

onMounted(load)
</script>

<template>
  <StandardListPage
    title="字典管理"
    :total="types.length"
    :loading="loading"
    :show-pagination="false"
    @search="handleSearch"
    @reset="handleReset"
  >
    <template #query>
      <label v-if="showModuleSelect" class="yd-field">
        <span class="yd-field__label">所属模块</span>
        <YdSelect v-model="query.moduleCode" :options="MODULE_OPTIONS" @change="handleSearch" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">字典类型编码</span>
        <input v-model="query.dictTypeCode" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">字典类型名称</span>
        <input v-model="query.dictTypeName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdAddButton v-permission="'CONFIG_PLATFORM_DICT_TYPE_CREATE'" text="新增字典类型" @click="openTypeCreate" />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>字典类型编码</th>
            <th>字典类型名称</th>
            <th>所属模块</th>
            <th>全局字典</th>
            <th>状态</th>
            <th>备注</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in types" :key="row.id">
            <td>{{ row.dictTypeCode }}</td>
            <td>{{ row.dictTypeName }}</td>
            <td>{{ moduleName(row.moduleCode) }}</td>
            <td>{{ row.globalFlag === 1 ? '是' : '否' }}</td>
            <td>
              <YdTag :text="statusText(row.status)" :type="row.status === 'ENABLED' ? 'success' : 'default'" />
            </td>
            <td>{{ row.remark ?? '—' }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_PLATFORM_DICT_ITEM_QUERY'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openItems(row)"
              >
                字典项
              </button>
              <button
                v-permission="'CONFIG_PLATFORM_DICT_TYPE_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                :disabled="row.readonly"
                @click="openTypeEdit(row)"
              >
                修改
              </button>
            </td>
          </tr>
          <tr v-if="types.length === 0">
            <td colspan="7" class="yd-list-page__empty-cell">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog
    v-model:visible="typeDialogVisible"
    :title="editingTypeId === null ? '新增字典类型' : '修改字典类型'"
    :width="560"
    :show-footer="false"
  >
    <StandardFormPage
      ref="typeFormRef"
      :groups="typeGroups"
      :rules="typeRules"
      :submitting="typeSubmitting"
      :show-draft="false"
      :show-cancel="true"
      @submit="handleTypeSubmit"
      @cancel="typeDialogVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">字典类型编码<span class="yd-field__required">*</span></span>
            <input v-model="typeForm.dictTypeCode" class="yd-control" :disabled="editingTypeId !== null" placeholder="模块内唯一" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">字典类型名称<span class="yd-field__required">*</span></span>
            <input v-model="typeForm.dictTypeName" class="yd-control" placeholder="请输入名称" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="typeForm.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdDialog
    v-model:visible="itemDialogVisible"
    :title="`字典项管理 · ${currentType?.dictTypeName ?? ''}`"
    :width="860"
    :show-footer="false"
  >
    <div class="yd-dict__toolbar">
      <YdAddButton
        v-permission="'CONFIG_PLATFORM_DICT_ITEM_CREATE'"
        text="新增字典项"
        :disabled="Boolean(currentType?.readonly)"
        @click="openItemCreate"
      />
      <span class="yd-dict__hint">字典项不可删除，仅可停用；字典值创建后不可修改</span>
    </div>
    <div v-if="itemLoading" class="yd-dict__hint">加载中…</div>
    <table v-else class="yd-table">
      <thead>
        <tr>
          <th>字典项编码</th>
          <th>字典值</th>
          <th>显示名</th>
          <th>排序</th>
          <th>状态</th>
          <th>备注</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in items" :key="row.id">
          <td>{{ row.itemCode }}</td>
          <td>{{ row.itemValue }}</td>
          <td>{{ row.itemLabel }}</td>
          <td>{{ row.sortNo }}</td>
          <td>
            <YdTag :text="row.enabledFlag === 1 ? '启用' : '停用'" :type="row.enabledFlag === 1 ? 'success' : 'default'" />
          </td>
          <td>{{ row.remark ?? '—' }}</td>
          <td class="yd-list-page__row-actions">
            <button
              v-permission="'CONFIG_PLATFORM_DICT_ITEM_UPDATE'"
              type="button"
              class="yd-btn yd-btn--text yd-btn--sm"
              :disabled="Boolean(currentType?.readonly)"
              @click="openItemEdit(row)"
            >
              修改
            </button>
            <button
              v-permission="'CONFIG_PLATFORM_DICT_ITEM_ENABLED'"
              type="button"
              class="yd-btn yd-btn--text yd-btn--sm"
              :disabled="Boolean(currentType?.readonly)"
              @click="toggleItem(row)"
            >
              {{ row.enabledFlag === 1 ? '停用' : '启用' }}
            </button>
          </td>
        </tr>
        <tr v-if="items.length === 0">
          <td colspan="7" class="yd-list-page__empty-cell">暂无数据</td>
        </tr>
      </tbody>
    </table>
  </YdDialog>

  <YdDialog
    v-model:visible="itemFormVisible"
    :title="editingItemId === null ? '新增字典项' : '修改字典项'"
    :width="600"
    :show-footer="false"
  >
    <StandardFormPage
      ref="itemFormRef"
      :groups="itemGroups"
      :rules="itemRules"
      :submitting="itemSubmitting"
      :show-draft="false"
      :show-cancel="true"
      @submit="handleItemSubmit"
      @cancel="itemFormVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">字典项编码<span class="yd-field__required">*</span></span>
            <input v-model="itemForm.itemCode" class="yd-control" :disabled="editingItemId !== null" placeholder="请输入编码" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">字典值<span class="yd-field__required">*</span></span>
            <input v-model="itemForm.itemValue" class="yd-control" :disabled="editingItemId !== null" placeholder="创建后不可修改" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">显示名<span class="yd-field__required">*</span></span>
            <input v-model="itemForm.itemLabel" class="yd-control" placeholder="请输入显示名" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">排序号</span>
            <YdNumberInput v-model="itemForm.sortNo" :min="0" placeholder="数值越小越靠前" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="itemForm.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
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
.yd-dict__hint {
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-dict__toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}
</style>
