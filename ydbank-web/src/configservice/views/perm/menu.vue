<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { menuApi, type SysMenuVO } from '@/configservice/api/menu'
import { MODULE_OPTIONS } from '@/configservice/constant/modules'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdAddButton,
  YdConfirmDialog,
  YdDialog,
  YdNumberInput,
  YdRadioGroup,
  YdSelect,
  YdTag,
  YdTextarea,
  YdTreeSelect,
  type SelectOption,
  type SelectValue,
  type TreeNode,
} from '@/common/components'
import { formatDateTime, statusText } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 菜单管理（《菜单与权限》9.1）。
 * 按模块查看菜单树，支持新增、修改、排序、显示隐藏与删除；归属模块不可修改（R-011）。
 */
interface MenuRow extends SysMenuVO {
  depth: number
}

const STATUS_OPTIONS: SelectOption[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '停用', value: 'DISABLED' },
]

const MENU_TYPE_OPTIONS: SelectOption[] = [
  { label: '目录', value: 'CATALOG' },
  { label: '页面', value: 'PAGE' },
  { label: '按钮', value: 'BUTTON' },
]

const VISIBLE_OPTIONS: SelectOption[] = [
  { label: '显示', value: 1 },
  { label: '隐藏', value: 0 },
]

const BUILD_STATUS_OPTIONS: SelectOption[] = [
  { label: '已建成', value: 'ENABLED' },
  { label: '建设中', value: 'BUILDING' },
]

const query = reactive({
  moduleCode: 'CONFIG' as SelectValue,
  menuName: '',
  status: null as SelectValue | null,
  visible: null as SelectValue | null,
})

const loading = ref(false)
const tree = ref<SysMenuVO[]>([])

const rows = computed<MenuRow[]>(() => {
  const list: MenuRow[] = []
  const walk = (nodes: SysMenuVO[], depth: number) => {
    nodes.forEach((node) => {
      list.push({ ...node, depth })
      walk(node.children ?? [], depth + 1)
    })
  }
  walk(tree.value, 0)
  return list
})

async function load() {
  if (query.moduleCode === null) return
  loading.value = true
  try {
    tree.value = await menuApi.tree({
      moduleCode: String(query.moduleCode),
      menuName: query.menuName || undefined,
      status: query.status === null ? undefined : String(query.status),
      visible: query.visible === null ? undefined : Number(query.visible),
    })
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  load()
}

function handleReset() {
  query.menuName = ''
  query.status = null
  query.visible = null
  load()
}

/* ==================== 新增 / 修改 ==================== */
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const form = reactive({
  menuName: '',
  menuCode: '',
  parentId: null as SelectValue | null,
  menuType: 'PAGE' as SelectValue,
  routePath: '',
  component: '',
  icon: '',
  visible: 1 as SelectValue,
  buildStatus: 'ENABLED' as SelectValue,
  sortNo: null as number | null,
  remark: '',
  version: undefined as number | undefined,
})

const formGroups = [{ key: 'base', title: '菜单信息' }]

const formRules: FormRules = {
  menuName: [{ required: true, message: '请输入菜单名称' }],
  menuCode: [{ required: true, message: '请输入菜单编码' }],
  menuType: [{ required: true, message: '请选择菜单类型' }],
}

/** 上级菜单选项：排除自身及其子树，避免形成环 */
function toTreeNodes(nodes: SysMenuVO[], excludeId: number | null): TreeNode[] {
  return nodes
    .filter((node) => node.id !== excludeId)
    .map((node) => ({
      label: node.menuName,
      value: node.id,
      children: toTreeNodes(node.children ?? [], excludeId),
    }))
}

const parentOptions = computed<TreeNode[]>(() => toTreeNodes(tree.value, editingId.value))

function openCreate(parentId: number | null) {
  editingId.value = null
  form.menuName = ''
  form.menuCode = ''
  form.parentId = parentId
  form.menuType = parentId === null ? 'CATALOG' : 'PAGE'
  form.routePath = ''
  form.component = ''
  form.icon = ''
  form.visible = 1
  form.buildStatus = 'ENABLED'
  form.sortNo = null
  form.remark = ''
  form.version = undefined
  dialogVisible.value = true
}

function openEdit(row: MenuRow) {
  editingId.value = row.id
  form.menuName = row.menuName
  form.menuCode = row.menuCode
  form.parentId = row.parentId
  form.menuType = row.menuType
  form.routePath = row.routePath ?? ''
  form.component = row.component ?? ''
  form.icon = row.icon ?? ''
  form.visible = row.visible
  form.buildStatus = row.buildStatus
  form.sortNo = row.sortNo
  form.remark = row.remark ?? ''
  form.version = row.version
  dialogVisible.value = true
}

async function handleSubmit() {
  const result = formRef.value?.validate({
    menuName: form.menuName,
    menuCode: form.menuCode,
    menuType: form.menuType,
  })
  if (!result?.valid) return

  submitting.value = true
  try {
    const payload = {
      menuName: form.menuName,
      menuCode: form.menuCode,
      moduleCode: String(query.moduleCode),
      parentId: form.parentId === null ? null : Number(form.parentId),
      menuType: String(form.menuType),
      routePath: form.routePath || undefined,
      component: form.component || undefined,
      icon: form.icon || undefined,
      visible: Number(form.visible),
      buildStatus: String(form.buildStatus),
      sortNo: form.sortNo,
      remark: form.remark || undefined,
      version: form.version,
    }
    if (editingId.value === null) {
      await menuApi.add(payload)
      message.success('菜单新增成功')
    } else {
      await menuApi.update(editingId.value, payload)
      message.success('菜单修改成功')
    }
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

/* ==================== 显示隐藏 / 排序 / 删除 ==================== */
async function toggleVisible(row: MenuRow) {
  await menuApi.changeVisible(row.id, row.visible === 1 ? 0 : 1)
  message.success(row.visible === 1 ? '菜单已隐藏' : '菜单已显示')
  await load()
}

async function move(row: MenuRow, offset: number) {
  const siblings = rows.value
    .filter((item) => item.parentId === row.parentId)
    .sort((left, right) => left.sortNo - right.sortNo)
  const index = siblings.findIndex((item) => item.id === row.id)
  const target = index + offset
  if (index < 0 || target < 0 || target >= siblings.length) return

  const reordered = [...siblings]
  const [item] = reordered.splice(index, 1)
  reordered.splice(target, 0, item)

  await menuApi.sort(reordered.map((entry, position) => ({ id: entry.id, sortNo: (position + 1) * 10 })))
  message.success('菜单顺序已调整')
  await load()
}

const confirmVisible = ref(false)
const confirmContent = ref('')
const confirming = ref(false)
let confirmAction: (() => Promise<void>) | null = null

function askConfirm(content: string, action: () => Promise<void>) {
  confirmContent.value = content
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

function removeMenu(row: MenuRow) {
  askConfirm(`确认删除菜单「${row.menuName}」？存在下级菜单、角色引用或权限资源引用时不可删除。`, async () => {
    await menuApi.remove(row.id)
    message.success('菜单已删除')
    await load()
  })
}

onMounted(load)
</script>

<template>
  <StandardListPage
    title="菜单管理"
    :total="rows.length"
    :loading="loading"
    :show-pagination="false"
    @search="handleSearch"
    @reset="handleReset"
  >
    <template #query>
      <label class="yd-field">
        <span class="yd-field__label">所属模块<span class="yd-field__required">*</span></span>
        <YdSelect v-model="query.moduleCode" :options="MODULE_OPTIONS" @change="handleSearch" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">菜单名称</span>
        <input v-model="query.menuName" class="yd-control" placeholder="模糊匹配" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">状态</span>
        <YdSelect v-model="query.status" :options="STATUS_OPTIONS" clearable placeholder="全部" />
      </label>
      <label class="yd-field">
        <span class="yd-field__label">是否显示</span>
        <YdSelect v-model="query.visible" :options="VISIBLE_OPTIONS" clearable placeholder="全部" />
      </label>
    </template>

    <template #actions>
      <YdAddButton v-permission="'CONFIG_MENU_CREATE'" text="新增顶级菜单" @click="openCreate(null)" />
    </template>

    <template #table>
      <table class="yd-table">
        <thead>
          <tr>
            <th>菜单名称</th>
            <th>菜单编码</th>
            <th>类型</th>
            <th>路由路径</th>
            <th>组件路径</th>
            <th>显示</th>
            <th>建设状态</th>
            <th>排序</th>
            <th>状态</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.id">
            <td>
              <span :style="{ paddingLeft: `${row.depth * 16}px` }">{{ row.menuName }}</span>
            </td>
            <td>{{ row.menuCode }}</td>
            <td>{{ row.menuType === 'CATALOG' ? '目录' : row.menuType === 'PAGE' ? '页面' : '按钮' }}</td>
            <td>{{ row.routePath ?? '—' }}</td>
            <td>{{ row.component ?? '—' }}</td>
            <td>{{ row.visible === 1 ? '显示' : '隐藏' }}</td>
            <td>{{ row.buildStatus === 'ENABLED' ? '已建成' : '建设中' }}</td>
            <td class="yd-list-page__sort">
              <button
                v-permission="'CONFIG_MENU_SORT'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                aria-label="上移"
                @click="move(row, -1)"
              >
                ↑
              </button>
              <button
                v-permission="'CONFIG_MENU_SORT'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                aria-label="下移"
                @click="move(row, 1)"
              >
                ↓
              </button>
            </td>
            <td>
              <YdTag :text="statusText(row.status)" :type="row.status === 'ENABLED' ? 'success' : 'default'" />
            </td>
            <td>{{ formatDateTime(row.updateTime) }}</td>
            <td class="yd-list-page__row-actions">
              <button
                v-permission="'CONFIG_MENU_CREATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openCreate(row.id)"
              >
                新增下级
              </button>
              <button
                v-permission="'CONFIG_MENU_UPDATE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="openEdit(row)"
              >
                修改
              </button>
              <button
                v-permission="'CONFIG_MENU_VISIBLE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="toggleVisible(row)"
              >
                {{ row.visible === 1 ? '隐藏' : '显示' }}
              </button>
              <button
                v-permission="'CONFIG_MENU_DELETE'"
                type="button"
                class="yd-btn yd-btn--text yd-btn--sm"
                @click="removeMenu(row)"
              >
                删除
              </button>
            </td>
          </tr>
          <tr v-if="rows.length === 0">
            <td colspan="11" class="yd-list-page__empty-cell">暂无数据</td>
          </tr>
        </tbody>
      </table>
    </template>
  </StandardListPage>

  <YdDialog
    v-model:visible="dialogVisible"
    :title="editingId === null ? '新增菜单' : '修改菜单'"
    :width="720"
    :show-footer="false"
  >
    <StandardFormPage
      ref="formRef"
      :groups="formGroups"
      :rules="formRules"
      :submitting="submitting"
      :show-draft="false"
      :show-cancel="true"
      @submit="handleSubmit"
      @cancel="dialogVisible = false"
    >
      <template #group-base>
        <div class="yd-form-grid">
          <label class="yd-field">
            <span class="yd-field__label">菜单名称<span class="yd-field__required">*</span></span>
            <input v-model="form.menuName" class="yd-control" placeholder="请输入菜单名称" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">菜单编码<span class="yd-field__required">*</span></span>
            <input v-model="form.menuCode" class="yd-control" placeholder="全局唯一" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">上级菜单</span>
            <YdTreeSelect v-model="form.parentId" :data="parentOptions" clearable placeholder="为空表示顶级菜单" />
            <span class="yd-field__desc">子菜单归属模块由上级菜单确定，禁止跨模块迁移</span>
          </label>
          <label class="yd-field">
            <span class="yd-field__label">菜单类型<span class="yd-field__required">*</span></span>
            <YdRadioGroup v-model="form.menuType" :options="MENU_TYPE_OPTIONS" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">路由路径</span>
            <input v-model="form.routePath" class="yd-control" placeholder="如 /config/org/org" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">组件路径</span>
            <input v-model="form.component" class="yd-control" placeholder="如 configservice/views/org/org.vue" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">图标</span>
            <input v-model="form.icon" class="yd-control" placeholder="图标标识" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">是否显示</span>
            <YdRadioGroup v-model="form.visible" :options="VISIBLE_OPTIONS" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">建设状态</span>
            <YdRadioGroup v-model="form.buildStatus" :options="BUILD_STATUS_OPTIONS" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">排序号</span>
            <YdNumberInput v-model="form.sortNo" :min="0" placeholder="数值越小越靠前" />
          </label>
          <label class="yd-field">
            <span class="yd-field__label">备注</span>
            <YdTextarea v-model="form.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
          </label>
        </div>
      </template>
    </StandardFormPage>
  </YdDialog>

  <YdConfirmDialog
    v-model:visible="confirmVisible"
    :content="confirmContent"
    type="danger"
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

.yd-list-page__sort {
  white-space: nowrap;
}

.yd-list-page__empty-cell {
  padding: 28px 0;
  color: var(--yd-text-tertiary);
  text-align: center;
}
</style>
