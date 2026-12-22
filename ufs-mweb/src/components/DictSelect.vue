<script setup lang="ts">
// [修改] v2.0.0：
//   ① 补 parentCode（树形级联，FEATURE_CONFIG_CONTRACT §8：级联统一走 parentCode 字段）
//   ② 补 groupBy（分组渲染 <optgroup> 效果，FEATURE_CONFIG_CONTRACT §9 DEPOSIT_TERM_VARIETY 4 分组）
//   ③ 保持原有 API 兼容（props 只增不改）
import { computed, nextTick, onBeforeUnmount, ref, toRef, watch } from 'vue'
import { useDict } from '@/composables/useDict'
import type { DictItem } from '@/modules/product-center/types/dict'

interface Props {
  dictCode: string
  modelValue?: string
  placeholder?: string
  clearable?: boolean
  disabled?: boolean
  parentCode?: string
  groupBy?: boolean
  /** 字段规则接口下发的受限选项；有值时优先于字典（POST /v2/product-field-rules · options） */
  options?: Array<{ value: string; label: string }> | null
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  placeholder: '请选择',
  clearable: true,
  disabled: false,
  parentCode: undefined,
  groupBy: false,
  options: null,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
}>()

const { items: rawItems, loading, error } = useDict(toRef(props, 'dictCode'))

// parentCode 场景：前端过滤（useDict 拿全量，按 parentCode 筛选）
// options 场景：字段规则接口下发的受限集合优先，不再读字典
const items = computed<DictItem[]>(() => {
  if (props.options && props.options.length > 0) {
    return props.options.map((o) => ({ code: o.value, value: o.value, label: o.label, extra: null }))
  }
  if (!props.parentCode) return rawItems.value
  return rawItems.value.filter((i) => i.parentCode === props.parentCode)
})

// groupBy 场景：按 groupCode 分组渲染（分组标题由字典接口 groupLabel 下发，前端不写映射）
interface Grouped {
  key: string
  label: string
  items: DictItem[]
}
const grouped = computed<Grouped[]>(() => {
  if (!props.groupBy) return []
  const map = new Map<string, DictItem[]>()
  for (const it of items.value) {
    const g = it.groupCode || 'OTHER'
    if (!map.has(g)) map.set(g, [])
    map.get(g)!.push(it)
  }
  return Array.from(map.entries()).map(([key, arr]) => ({
    key,
    label: arr[0]?.groupLabel ?? key,
    items: arr,
  }))
})

const open = ref(false)
const activeIndex = ref(-1)
const triggerRef = ref<HTMLElement | null>(null)
const panelRef = ref<HTMLElement | null>(null)
const panelStyle = ref<Record<string, string>>({})

const selectedLabel = computed(() => {
  const hit = items.value.find((i) => i.value === props.modelValue || i.code === props.modelValue)
  return hit ? hit.label : props.modelValue || ''
})

/** 扁平化列表（用于键盘导航） */
const flatItems = computed<DictItem[]>(() => {
  if (!props.groupBy) return items.value
  return grouped.value.flatMap((g) => g.items)
})

function updatePosition() {
  const el = triggerRef.value
  if (!el) return
  const r = el.getBoundingClientRect()
  panelStyle.value = {
    left: `${r.left}px`,
    top: `${r.bottom + 6}px`,
    width: `${Math.max(r.width, 160)}px`,
  }
}

function openPanel() {
  if (props.disabled) return
  open.value = true
  const idx = flatItems.value.findIndex((i) => i.value === props.modelValue)
  activeIndex.value = idx >= 0 ? idx : 0
  nextTick(() => {
    updatePosition()
    scrollActiveIntoView()
  })
  document.addEventListener('mousedown', onDocMouseDown, true)
  window.addEventListener('scroll', updatePosition, true)
  window.addEventListener('resize', updatePosition)
}

function closePanel() {
  open.value = false
  activeIndex.value = -1
  document.removeEventListener('mousedown', onDocMouseDown, true)
  window.removeEventListener('scroll', updatePosition, true)
  window.removeEventListener('resize', updatePosition)
}

function toggle() {
  open.value ? closePanel() : openPanel()
}

function onDocMouseDown(e: MouseEvent) {
  const t = e.target as Node
  if (triggerRef.value?.contains(t)) return
  if (panelRef.value?.contains(t)) return
  closePanel()
}

function choose(item: DictItem) {
  emit('update:modelValue', item.value)
  emit('change', item.value)
  closePanel()
  triggerRef.value?.focus()
}

function clear() {
  emit('update:modelValue', '')
  emit('change', '')
}

function scrollActiveIntoView() {
  const el = panelRef.value?.querySelector<HTMLElement>('.dict-select__option.is-active')
  el?.scrollIntoView({ block: 'nearest' })
}

function onKeydown(e: KeyboardEvent) {
  if (props.disabled) return
  if (!open.value) {
    if (e.key === 'ArrowDown' || e.key === 'Enter' || e.key === ' ') {
      e.preventDefault()
      openPanel()
    }
    return
  }
  const max = flatItems.value.length - 1
  if (e.key === 'ArrowDown') {
    e.preventDefault()
    activeIndex.value = Math.min(activeIndex.value + 1, max)
    nextTick(scrollActiveIntoView)
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    activeIndex.value = Math.max(activeIndex.value - 1, 0)
    nextTick(scrollActiveIntoView)
  } else if (e.key === 'Enter') {
    e.preventDefault()
    const it = flatItems.value[activeIndex.value]
    if (it) choose(it)
  } else if (e.key === 'Escape') {
    e.preventDefault()
    closePanel()
  }
}

watch(
  () => [props.dictCode, props.parentCode],
  () => closePanel(),
)

onBeforeUnmount(() => {
  document.removeEventListener('mousedown', onDocMouseDown, true)
  window.removeEventListener('scroll', updatePosition, true)
  window.removeEventListener('resize', updatePosition)
})
</script>

<template>
  <div ref="triggerRef" class="dict-select" :class="{ 'is-open': open, 'is-disabled': disabled }" tabindex="0"
    @click="toggle" @keydown="onKeydown">
    <span class="dict-select__value" :class="{ 'is-placeholder': !selectedLabel }">
      {{ selectedLabel || placeholder }}
    </span>
    <button v-if="clearable && modelValue && !disabled" class="dict-select__clear" type="button" tabindex="-1"
      aria-label="清空" @click.stop="clear">
      ×
    </button>
    <span class="dict-select__arrow" aria-hidden="true"><i /></span>

    <Teleport to="body">
      <Transition name="dict-pop">
        <div v-if="open" ref="panelRef" class="dict-select__panel" :style="panelStyle" @mousedown.prevent>
          <div v-if="loading" class="dict-select__hint">加载中…</div>
          <div v-else-if="error" class="dict-select__hint is-error">{{ error.message || '字典加载失败' }}</div>
          <div v-else-if="flatItems.length === 0" class="dict-select__hint">暂无选项</div>

          <!-- groupBy 模式：分组渲染 -->
          <div v-else-if="groupBy" class="dict-select__groups">
            <div v-for="g in grouped" :key="g.key" class="dict-select__group">
              <div class="dict-select__group-title">{{ g.label }}</div>
              <ul class="dict-select__list">
                <li v-for="item in g.items" :key="item.value || item.code" class="dict-select__option" :class="{
                  'is-active': flatItems[activeIndex]?.value === (item.value || item.code),
                  'is-selected': item.value === modelValue || item.code === modelValue,
                }" @click="choose(item)">
                  <span>{{ item.label }}</span>
                  <span v-if="item.value === modelValue || item.code === modelValue" class="dict-select__check">✓</span>
                </li>
              </ul>
            </div>
          </div>

          <!-- 普通模式 -->
          <ul v-else class="dict-select__list">
            <li v-for="(item, idx) in items" :key="item.value || item.code" class="dict-select__option" :class="{
              'is-active': idx === activeIndex,
              'is-selected': item.value === modelValue || item.code === modelValue,
            }" @mouseenter="activeIndex = idx" @click="choose(item)">
              <span>{{ item.label }}</span>
              <span v-if="item.value === modelValue || item.code === modelValue" class="dict-select__check">✓</span>
            </li>
          </ul>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<style scoped>
.dict-select {
  position: relative;
  display: flex;
  align-items: center;
  min-width: 160px;
  height: 36px;
  padding: 0 34px 0 12px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  cursor: pointer;
  outline: none;
  transition: border-color 0.18s, box-shadow 0.18s;
  user-select: none;
}

.dict-select:hover:not(.is-disabled) {
  border-color: var(--border-strong, rgba(108, 92, 231, 0.45));
}

.dict-select:focus-visible,
.dict-select.is-open {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.dict-select.is-disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
  opacity: 0.7;
}

.dict-select__value {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 14px;
  color: var(--text-primary, #23202e);
}

.dict-select__value.is-placeholder {
  color: var(--text-tertiary, #a5a1b3);
}

.dict-select__clear {
  width: 16px;
  height: 16px;
  margin-right: 6px;
  padding: 0;
  border: 0;
  border-radius: 50%;
  background: rgba(124, 92, 220, 0.16);
  color: var(--primary, #6c5ce7);
  font-size: 12px;
  line-height: 1;
  cursor: pointer;
}

.dict-select__clear:hover {
  background: rgba(124, 92, 220, 0.3);
}

.dict-select__arrow {
  position: absolute;
  right: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 10px;
  height: 10px;
  pointer-events: none;
}

.dict-select__arrow i {
  display: block;
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 5px solid var(--text-tertiary, #8a8699);
  transition: transform 0.18s;
}

.dict-select.is-open .dict-select__arrow i {
  transform: rotate(180deg);
}

.dict-select__panel {
  position: fixed;
  z-index: 3000;
  max-height: 260px;
  padding: 6px;
  overflow-y: auto;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.14));
  border-radius: 8px;
  box-shadow: 0 12px 32px rgba(35, 32, 46, 0.12), 0 2px 6px rgba(35, 32, 46, 0.06);
}

.dict-select__list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.dict-select__option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 34px;
  padding: 0 10px;
  border-radius: 5px;
  font-size: 13.5px;
  color: var(--text-primary, #23202e);
  cursor: pointer;
  transition: background-color 0.14s, color 0.14s;
}

.dict-select__option.is-active {
  background: rgba(108, 92, 231, 0.08);
}

.dict-select__option.is-selected {
  color: var(--primary, #6c5ce7);
  font-weight: 600;
}

.dict-select__check {
  font-size: 12px;
}

.dict-select__hint {
  padding: 14px 10px;
  font-size: 13px;
  color: var(--text-tertiary, #8a8699);
  text-align: center;
}

.dict-select__hint.is-error {
  color: #dc2626;
}

.dict-select__group+.dict-select__group {
  margin-top: 4px;
  padding-top: 4px;
  border-top: 1px dashed var(--border, rgba(124, 92, 220, 0.12));
}

.dict-select__group-title {
  padding: 4px 10px;
  font-size: 11px;
  font-weight: 700;
  color: var(--text-tertiary, #8a8699);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.dict-pop-enter-active,
.dict-pop-leave-active {
  transition: opacity 0.16s, transform 0.16s;
  transform-origin: top center;
}

.dict-pop-enter-from,
.dict-pop-leave-to {
  opacity: 0;
  transform: translateY(-4px) scale(0.98);
}
</style>
