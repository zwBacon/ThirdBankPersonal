<script setup lang="ts">
// [新增] FieldType=multiSelect（FEATURE_CONFIG_CONTRACT v1.0.2 §1）
import { computed, nextTick, onBeforeUnmount, ref, toRef, watch } from 'vue'
import { useDict } from '@/composables/useDict'
import type { DictItem } from '@/modules/product-center/types/dict'

interface Props {
  modelValue?: string[]
  dictCode: string
  max?: number
  placeholder?: string
  disabled?: boolean
  clearable?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: () => [],
  max: undefined,
  placeholder: '请选择',
  disabled: false,
  clearable: true,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string[]): void
  (e: 'change', v: string[]): void
}>()

const { items, loading, error, labelOf } = useDict(toRef(props, 'dictCode'))

const open = ref(false)
const triggerRef = ref<HTMLElement | null>(null)
const panelRef = ref<HTMLElement | null>(null)
const panelStyle = ref<Record<string, string>>({})

const selectedSet = computed(() => new Set(props.modelValue))

const displayText = computed(() => {
  if (!props.modelValue.length) return props.placeholder
  return props.modelValue.map((v) => labelOf(v)).join('、')
})

function updatePosition() {
  const el = triggerRef.value
  if (!el) return
  const r = el.getBoundingClientRect()
  panelStyle.value = {
    left: `${r.left}px`,
    top: `${r.bottom + 6}px`,
    width: `${Math.max(r.width, 200)}px`,
  }
}

function openPanel() {
  if (props.disabled) return
  open.value = true
  nextTick(() => {
    updatePosition()
  })
  document.addEventListener('mousedown', onDocMouseDown, true)
  window.addEventListener('scroll', updatePosition, true)
  window.addEventListener('resize', updatePosition)
}

function closePanel() {
  open.value = false
  document.removeEventListener('mousedown', onDocMouseDown, true)
  window.removeEventListener('scroll', updatePosition, true)
  window.removeEventListener('resize', updatePosition)
}

function onDocMouseDown(e: MouseEvent) {
  const t = e.target as Node
  if (triggerRef.value?.contains(t)) return
  if (panelRef.value?.contains(t)) return
  closePanel()
}

function toggle() {
  open.value ? closePanel() : openPanel()
}

function isSelected(item: DictItem): boolean {
  return selectedSet.value.has(item.value) || selectedSet.value.has(item.code)
}

function toggleItem(item: DictItem) {
  const key = item.value || item.code
  const next = selectedSet.value.has(key)
    ? props.modelValue.filter((v) => v !== key)
    : [...props.modelValue, key]
  if (props.max != null && next.length > props.max) return
  emit('update:modelValue', next)
  emit('change', next)
}

function clear() {
  emit('update:modelValue', [])
  emit('change', [])
}

watch(
  () => props.dictCode,
  () => {
    if (open.value) closePanel()
  },
)

onBeforeUnmount(() => {
  document.removeEventListener('mousedown', onDocMouseDown, true)
  window.removeEventListener('scroll', updatePosition, true)
  window.removeEventListener('resize', updatePosition)
})
</script>

<template>
  <div ref="triggerRef" class="au-multiselect" :class="{ 'is-open': open, 'is-disabled': disabled }" tabindex="0"
    @click="toggle">
    <span class="au-multiselect__value" :class="{ 'is-placeholder': !modelValue.length }">
      {{ displayText }}
    </span>
    <button v-if="clearable && modelValue.length && !disabled" class="au-multiselect__clear" type="button" tabindex="-1"
      @click.stop="clear">
      ×
    </button>
    <span class="au-multiselect__arrow" aria-hidden="true"><i /></span>

    <Teleport to="body">
      <Transition name="pop">
        <div v-if="open" ref="panelRef" class="au-multiselect__panel" :style="panelStyle" @mousedown.prevent>
          <div v-if="loading" class="au-multiselect__hint">加载中…</div>
          <div v-else-if="error" class="au-multiselect__hint is-error">{{ error.message || '字典加载失败' }}</div>
          <div v-else-if="items.length === 0" class="au-multiselect__hint">暂无选项</div>
          <ul v-else class="au-multiselect__list">
            <li v-for="item in items" :key="item.value || item.code" class="au-multiselect__option"
              :class="{ 'is-selected': isSelected(item) }" @click="toggleItem(item)">
              <input type="checkbox" :checked="isSelected(item)" tabindex="-1" @click.stop />
              <span>{{ item.label }}</span>
            </li>
          </ul>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<style scoped>
.au-multiselect {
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

.au-multiselect:hover:not(.is-disabled) {
  border-color: var(--border-strong, rgba(108, 92, 231, 0.45));
}

.au-multiselect.is-open,
.au-multiselect:focus-visible {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.au-multiselect.is-disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
  opacity: 0.7;
}

.au-multiselect__value {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 14px;
  color: var(--text-primary, #23202e);
}

.au-multiselect__value.is-placeholder {
  color: var(--text-tertiary, #a5a1b3);
}

.au-multiselect__clear {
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

.au-multiselect__arrow {
  position: absolute;
  right: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 10px;
  height: 10px;
  pointer-events: none;
}

.au-multiselect__arrow i {
  display: block;
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 5px solid var(--text-tertiary, #8a8699);
  transition: transform 0.18s;
}

.au-multiselect.is-open .au-multiselect__arrow i {
  transform: rotate(180deg);
}

.au-multiselect__panel {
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

.au-multiselect__list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.au-multiselect__option {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  padding: 0 10px;
  border-radius: 5px;
  font-size: 13.5px;
  color: var(--text-primary, #23202e);
  cursor: pointer;
  transition: background-color 0.14s;
}

.au-multiselect__option:hover {
  background: rgba(108, 92, 231, 0.08);
}

.au-multiselect__option.is-selected {
  color: var(--primary, #6c5ce7);
  font-weight: 600;
}

.au-multiselect__option input {
  accent-color: var(--primary, #6c5ce7);
}

.au-multiselect__hint {
  padding: 14px 10px;
  font-size: 13px;
  color: var(--text-tertiary, #8a8699);
  text-align: center;
}

.au-multiselect__hint.is-error {
  color: #dc2626;
}

.pop-enter-active,
.pop-leave-active {
  transition: opacity 0.16s, transform 0.16s;
  transform-origin: top center;
}

.pop-enter-from,
.pop-leave-to {
  opacity: 0;
  transform: translateY(-4px) scale(0.98);
}
</style>
