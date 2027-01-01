<script setup lang="ts">
import { ref, watch } from 'vue'
import { menuApi, type SysMenuVO } from '@/configservice/api/menu'
import { roleApi, type SysPermissionGroup } from '@/configservice/api/role'
import { MODULE_CODES, MODULE_OPTIONS, moduleName } from '@/configservice/constant/modules'
import { YdCheckboxGroup, YdDialog, type SelectOption, type SelectValue } from '@/common/components'
import { message } from '@/common/utils/message'

/**
 * 角色授权面板：页面可见（模块 → 菜单 → 页面多级树勾选）、接口权限（按页面分组）、模块范围。
 * 三部分整体提交（《配置中心 · 组织结构》8.4）。
 */
const props = withDefaults(
  defineProps<{
    visible: boolean
    roleId: string | null
    roleName?: string
  }>(),
  { roleName: '' },
)

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
  (e: 'saved'): void
}>()

/** 菜单树行公共字段 */
interface MenuRowBase {
  key: string
  label: string
  menuType: string
  depth: number
}

/** 模块分组标题行：仅用于分组展示，不是真实菜单，无 ID */
interface ModuleRow extends MenuRowBase {
  isModule: true
  id: null
}

/** 真实菜单行 */
interface MenuNodeRow extends MenuRowBase {
  isModule: false
  id: string
}

type MenuRow = ModuleRow | MenuNodeRow

const loading = ref(false)
const saving = ref(false)
const menuRows = ref<MenuRow[]>([])
const parentOf = ref<Map<string, string | null>>(new Map())
const permissionGroups = ref<SysPermissionGroup[]>([])
const selectedMenuIds = ref<string[]>([])
const permissionCodes = ref<SelectValue[]>([])
const moduleCodes = ref<SelectValue[]>([])

const moduleOptions: SelectOption[] = MODULE_OPTIONS.map((option) => ({ ...option }))

function reset() {
  menuRows.value = []
  parentOf.value = new Map()
  permissionGroups.value = []
  selectedMenuIds.value = []
  permissionCodes.value = []
  moduleCodes.value = []
}

async function loadMenus() {
  const trees = await Promise.all(MODULE_CODES.map((code) => menuApi.tree({ moduleCode: code })))
  const rows: MenuRow[] = []
  const parents = new Map<string, string | null>()

  trees.forEach((tree, index) => {
    if (tree.length === 0) return
    const moduleCode = MODULE_CODES[index]
    rows.push({
      key: `module-${moduleCode}`,
      id: null,
      isModule: true,
      label: moduleName(moduleCode),
      menuType: 'MODULE',
      depth: 0,
    })
    const walk = (nodes: SysMenuVO[], depth: number, parentId: string | null) => {
      nodes
        .filter((node) => node.menuType !== 'BUTTON')
        .forEach((node) => {
          rows.push({
            key: `menu-${node.id}`,
            id: node.id,
            isModule: false,
            label: node.menuName,
            menuType: node.menuType,
            depth,
          })
          parents.set(node.id, parentId)
          walk(node.children ?? [], depth + 1, node.id)
        })
    }
    walk(tree, 1, null)
  })

  menuRows.value = rows
  parentOf.value = parents
}

async function load() {
  if (props.roleId === null) return
  loading.value = true
  reset()
  try {
    const [detail, groups] = await Promise.all([
      roleApi.detail(props.roleId),
      roleApi.permissionOptions(),
      loadMenus(),
    ])
    selectedMenuIds.value = detail.menuIds
    permissionCodes.value = detail.permissionCodes
    moduleCodes.value = detail.moduleCodes
    permissionGroups.value = groups
  } finally {
    loading.value = false
  }
}

/** 勾选页面：子页面自动补齐上级菜单，保证菜单树可渲染 */
function toggleMenu(id: string) {
  const current = new Set(selectedMenuIds.value)
  if (current.has(id)) {
    current.delete(id)
  } else {
    current.add(id)
    let parent = parentOf.value.get(id) ?? null
    while (parent !== null) {
      current.add(parent)
      parent = parentOf.value.get(parent) ?? null
    }
  }
  selectedMenuIds.value = [...current]
}

function optionsOf(group: SysPermissionGroup): SelectOption[] {
  return group.permissions.map((item) => ({
    label: `${item.permName}（${item.permCode}）`,
    value: item.permCode,
    disabled: item.status !== 'ENABLED',
  }))
}

async function handleSave() {
  if (props.roleId === null) return
  saving.value = true
  try {
    await roleApi.grant(props.roleId, {
      menuIds: selectedMenuIds.value,
      permissionCodes: permissionCodes.value.map((item) => String(item)),
      moduleCodes: moduleCodes.value.map((item) => String(item)),
    })
    message.success('角色授权已保存')
    emit('update:visible', false)
    emit('saved')
  } finally {
    saving.value = false
  }
}

watch(
  () => props.visible,
  (visible) => {
    if (visible) load()
  },
)
</script>

<template>
  <YdDialog
    :visible="visible"
    :title="`角色授权 · ${roleName}`"
    :width="960"
    :loading="saving"
    confirm-text="保存授权"
    @update:visible="emit('update:visible', $event)"
    @confirm="handleSave"
  >
    <div v-if="loading" class="yd-grant__loading">加载中…</div>
    <div v-else class="yd-grant">
      <section class="yd-grant__section">
        <h4 class="yd-grant__title">页面可见</h4>
        <p class="yd-grant__desc">按「模块 → 菜单 → 页面」多级树勾选，勾选页面自动包含其上级菜单。</p>
        <div class="yd-grant__tree">
          <template v-for="row in menuRows" :key="row.key">
            <p v-if="row.isModule" class="yd-grant__module">{{ row.label }}</p>
            <label
              v-else
              class="yd-grant__node"
              :style="{ paddingLeft: `${8 + row.depth * 18}px` }"
              :class="{ 'is-page': row.menuType === 'PAGE' }"
            >
              <input
                type="checkbox"
                :checked="selectedMenuIds.includes(row.id)"
                @change="toggleMenu(row.id)"
              />
              <span>{{ row.label }}</span>
            </label>
          </template>
          <p v-if="menuRows.length === 0" class="yd-grant__empty">该模块暂未配置菜单</p>
        </div>
      </section>

      <section class="yd-grant__section">
        <h4 class="yd-grant__title">接口权限</h4>
        <p class="yd-grant__desc">按页面分组展示权限码，勾选即授予；权限码为授权原子单位，跨页面同码去重。</p>
        <div class="yd-grant__groups">
          <div v-for="group in permissionGroups" :key="group.menuId ?? 'ungrouped'" class="yd-grant__group">
            <p class="yd-grant__group-title">{{ group.menuName }}</p>
            <YdCheckboxGroup v-model="permissionCodes" :options="optionsOf(group)" direction="vertical" />
          </div>
          <p v-if="permissionGroups.length === 0" class="yd-grant__empty">暂无可授权的权限码</p>
        </div>
      </section>

      <section class="yd-grant__section">
        <h4 class="yd-grant__title">模块范围</h4>
        <p class="yd-grant__desc">勾选该角色可管理的模块。</p>
        <YdCheckboxGroup v-model="moduleCodes" :options="moduleOptions" />
      </section>
    </div>
  </YdDialog>
</template>

<style scoped>
.yd-grant {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.yd-grant__loading,
.yd-grant__empty {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-grant__section {
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  padding: 12px 14px;
}

.yd-grant__title {
  font-size: 13px;
  font-weight: 600;
}

.yd-grant__desc {
  margin-top: 4px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-grant__tree {
  max-height: 260px;
  margin-top: 10px;
  overflow-y: auto;
  padding: 6px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
}

.yd-grant__module {
  margin: 6px 0 2px;
  color: var(--yd-text-secondary);
  font-size: 12px;
  font-weight: 600;
}

.yd-grant__node {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 3px 0;
  cursor: pointer;
}

.yd-grant__node.is-page {
  color: var(--yd-text-primary);
}

.yd-grant__groups {
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: 300px;
  margin-top: 10px;
  overflow-y: auto;
}

.yd-grant__group {
  border: 1px dashed var(--yd-border-light);
  border-radius: var(--yd-radius);
  padding: 8px 10px;
}

.yd-grant__group-title {
  margin-bottom: 6px;
  color: var(--yd-text-secondary);
  font-size: 12px;
  font-weight: 600;
}
</style>
