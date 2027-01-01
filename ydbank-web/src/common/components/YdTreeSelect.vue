<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import type { SelectValue, TreeNode, YdTreeSelectEmits, YdTreeSelectProps } from './types'

interface FlatRow {
  node: TreeNode
  depth: number
  expandable: boolean
}

const props = withDefaults(defineProps<YdTreeSelectProps>(), {
  modelValue: null,
  data: () => [],
  placeholder: '请选择',
  multiple: false,
  clearable: false,
  disabled: false,
  defaultExpandAll: false,
  size: 'default',
})

const emit = defineEmits<YdTreeSelectEmits>()

const open = ref(false)
const rootRef = ref<HTMLElement | null>(null)
const expanded = ref<SelectValue[]>([])

const selectedValues = computed<SelectValue[]>(() => {
  if (props.modelValue === null) return []
  return Array.isArray(props.modelValue) ? props.modelValue : [props.modelValue]
})

const rows = computed<FlatRow[]>(() => {
  const list: FlatRow[] = []

  const walk = (nodes: TreeNode[], depth: number) => {
    nodes.forEach((node) => {
      const expandable = Boolean(node.children && node.children.length > 0)
      list.push({ node, depth, expandable })
      if (expandable && expanded.value.includes(node.value)) {
        walk(node.children ?? [], depth + 1)
      }
    })
  }

  walk(props.data, 0)
  return list
})

const labelText = computed(() => {
  const labels = selectedValues.value
    .map((value) => findLabel(props.data, value))
    .filter((label): label is string => Boolean(label))
  return labels.length > 0 ? labels.join('、') : props.placeholder
})

function findLabel(nodes: TreeNode[], value: SelectValue): string | null {
  for (const node of nodes) {
    if (node.value === value) return node.label
    if (node.children) {
      const hit = findLabel(node.children, value)
      if (hit !== null) return hit
    }
  }
  return null
}

function collectValues(nodes: TreeNode[]): SelectValue[] {
  return nodes.flatMap((node) => [node.value, ...(node.children ? collectValues(node.children) : [])])
}

function onDocumentClick(event: MouseEvent) {
  if (rootRef.value && !rootRef.value.contains(event.target as Node)) {
    open.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', onDocumentClick, true)
  if (props.defaultExpandAll) expanded.value = collectValues(props.data)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', onDocumentClick, true)
})

function toggleExpand(node: TreeNode) {
  const index = expanded.value.indexOf(node.value)
  if (index >= 0) {
    expanded.value.splice(index, 1)
  } else {
    expanded.value.push(node.value)
  }
}

function select(node: TreeNode) {
  if (props.disabled || node.disabled) return

  if (props.multiple) {
    const current = [...selectedValues.value]
    const index = current.indexOf(node.value)
    if (index >= 0) {
      current.splice(index, 1)
    } else {
      current.push(node.value)
    }
    emit('update:modelValue', current)
    emit('change', current)
    return
  }

  emit('update:modelValue', node.value)
  emit('change', node.value)
  open.value = false
}

function clear() {
  emit('update:modelValue', props.multiple ? [] : null)
  emit('change', props.multiple ? [] : null)
  emit('clear')
}
</script>

<template>
  <div ref="rootRef" class="yd-tree-select" :class="{ 'is-disabled': disabled }">
    <div class="yd-control yd-tree-select__trigger" :class="`yd-control--${size}`" @click="open = !open">
      <span class="yd-tree-select__value" :class="{ 'is-placeholder': selectedValues.length === 0 }">{{ labelText }}</span>
      <button
        v-if="clearable && selectedValues.length > 0 && !disabled"
        type="button"
        class="yd-tree-select__clear"
        aria-label="清空"
        @click.stop="clear"
      >
        ×
      </button>
      <span class="yd-tree-select__arrow" aria-hidden="true">▾</span>
    </div>

    <div v-if="open" class="yd-tree-select__panel">
      <div
        v-for="row in rows"
        :key="String(row.node.value)"
        class="yd-tree-select__row"
        :class="{
          'is-selected': selectedValues.includes(row.node.value),
          'is-disabled': row.node.disabled,
        }"
        :style="{ paddingLeft: `${8 + row.depth * 16}px` }"
        @click="select(row.node)"
      >
        <button
          v-if="row.expandable"
          type="button"
          class="yd-tree-select__expander"
          :aria-label="expanded.includes(row.node.value) ? '收起' : '展开'"
          @click.stop="toggleExpand(row.node)"
        >
          {{ expanded.includes(row.node.value) ? '▾' : '▸' }}
        </button>
        <span v-else class="yd-tree-select__placeholder-icon" />
        <span class="yd-tree-select__label">{{ row.node.label }}</span>
      </div>
      <p v-if="rows.length === 0" class="yd-tree-select__empty">暂无数据</p>
    </div>
  </div>
</template>

<style scoped>
.yd-tree-select {
  position: relative;
  width: 100%;
}

.yd-tree-select__trigger {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
}

.yd-tree-select.is-disabled .yd-tree-select__trigger {
  background: var(--yd-bg-subtle);
  color: var(--yd-text-tertiary);
  cursor: not-allowed;
}

.yd-tree-select__value {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 未选择时输入框内为灰色占位文案，占位文案不进入展开列表 */
.yd-tree-select__value.is-placeholder {
  color: var(--yd-text-tertiary);
}

.yd-tree-select__clear {
  border: none;
  background: transparent;
  color: var(--yd-text-tertiary);
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
}

.yd-tree-select__clear:hover {
  color: var(--yd-danger);
}

.yd-tree-select__arrow {
  color: var(--yd-text-tertiary);
  font-size: 10px;
}

.yd-tree-select__panel {
  position: absolute;
  z-index: 30;
  top: calc(100% + 4px);
  left: 0;
  width: 100%;
  max-height: 260px;
  overflow-y: auto;
  padding: 6px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-panel);
  box-shadow: var(--yd-shadow-pop);
}

.yd-tree-select__row {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 8px;
  border-radius: var(--yd-radius);
  cursor: pointer;
}

.yd-tree-select__row:hover {
  background: var(--yd-bg-subtle);
}

.yd-tree-select__row.is-selected {
  background: rgba(31, 111, 235, 0.08);
  color: var(--yd-primary);
}

.yd-tree-select__row.is-disabled {
  color: var(--yd-text-tertiary);
  cursor: not-allowed;
}

.yd-tree-select__expander {
  width: 14px;
  border: none;
  background: transparent;
  color: var(--yd-text-tertiary);
  font-size: 10px;
  cursor: pointer;
}

.yd-tree-select__placeholder-icon {
  width: 14px;
}

.yd-tree-select__label {
  flex: 1;
}

.yd-tree-select__empty {
  padding: 8px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}
</style>
