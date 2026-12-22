<script setup lang="ts" generic="T extends { id: string }">
import { computed } from 'vue'
import Loading from '@/components/Loading.vue'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import type { AppError } from '@/types/api'

export interface Column {
  key: string
  title: string
  width?: string | number
  /** 是否使用 slot 渲染（slot 名称 `cell-${key}`） */
  slot?: boolean
}

const props = withDefaults(
  defineProps<{
    loading?: boolean
    error?: AppError | null
    columns: Column[]
    data: T[]
    /** 行键，默认取 row.id */
    rowKey?: (row: T) => string
    /** 选中 ids；不传表示不启用多选 */
    selection?: string[]
    /** 空态文案 */
    emptyText?: string
  }>(),
  {
    loading: false,
    error: null,
    selection: undefined,
    emptyText: '暂无数据',
  },
)

const emit = defineEmits<{
  (e: 'update:selection', v: string[]): void
  (e: 'retry'): void
}>()

function keyOf(row: T): string {
  return props.rowKey ? props.rowKey(row) : row.id
}

const allSelected = computed(() => {
  if (!props.selection || props.data.length === 0) return false
  return props.data.every((row) => props.selection!.includes(keyOf(row)))
})

const someSelected = computed(() => {
  if (!props.selection || props.data.length === 0) return false
  const selectedCount = props.data.filter((row) => props.selection!.includes(keyOf(row))).length
  return selectedCount > 0 && selectedCount < props.data.length
})

function toggleAll(e: Event) {
  if (!props.selection) return
  const checked = (e.target as HTMLInputElement).checked
  const current = new Set(props.selection)
  props.data.forEach((row) => {
    const k = keyOf(row)
    if (checked) current.add(k)
    else current.delete(k)
  })
  emit('update:selection', [...current])
}

function toggleRow(row: T) {
  if (!props.selection) return
  const k = keyOf(row)
  const next = props.selection.includes(k)
    ? props.selection.filter((x) => x !== k)
    : [...props.selection, k]
  emit('update:selection', next)
}
</script>

<template>
  <div class="au-table-wrap">
    <Loading v-if="loading && data.length === 0" text="加载中…" />
    <ErrorState v-else-if="error" :error="error" @retry="emit('retry')" />
    <EmptyState v-else-if="!data.length" :title="emptyText" />
    <table v-else class="au-table">
      <thead>
        <tr>
          <th v-if="selection !== undefined" style="width: 36px; padding-left: 4px">
            <input type="checkbox" class="au-checkbox" :checked="allSelected" :indeterminate.prop="someSelected"
              @change="toggleAll" />
          </th>
          <th v-for="c in columns" :key="c.key" :style="{
            width: typeof c.width === 'number' ? `${c.width}px` : c.width,
          }">
            {{ c.title }}
          </th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in data" :key="keyOf(row)" :class="{ 'is-selected': selection?.includes(keyOf(row)) }">
          <td v-if="selection !== undefined">
            <input type="checkbox" class="au-checkbox" :checked="selection.includes(keyOf(row))"
              @change="toggleRow(row)" />
          </td>
          <td v-for="c in columns" :key="c.key">
            <slot v-if="c.slot" :name="`cell-${c.key}`" :row="row" :value="(row as any)[c.key]">
              {{ (row as any)[c.key] ?? '-' }}
            </slot>
            <template v-else>
              {{ (row as any)[c.key] ?? '-' }}
            </template>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
