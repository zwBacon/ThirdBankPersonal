<script setup lang="ts">
import { computed } from 'vue'
import type { SelectOption, SelectValue, YdMultiSelectEmits, YdMultiSelectProps } from './types'

const props = withDefaults(defineProps<YdMultiSelectProps>(), {
  modelValue: () => [],
  options: () => [],
  placeholder: '请选择',
  disabled: false,
  clearable: false,
  max: undefined,
  size: 'default',
})

const emit = defineEmits<YdMultiSelectEmits>()

const selectedLabels = computed(() => {
  const labels = props.modelValue
    .map((value) => props.options.find((option) => option.value === value)?.label)
    .filter((label): label is string => Boolean(label))
  return labels.length > 0 ? labels.join('、') : props.placeholder
})

function isChecked(value: SelectValue): boolean {
  return props.modelValue.includes(value)
}

function handleChange(option: SelectOption, event: Event) {
  const input = event.target as HTMLInputElement
  const current = [...props.modelValue]

  if (input.checked) {
    if (props.max !== undefined && current.length >= props.max) {
      input.checked = false
      return
    }
    current.push(option.value)
  } else {
    const index = current.indexOf(option.value)
    if (index >= 0) current.splice(index, 1)
  }

  emit('update:modelValue', current)
  emit('change', current)
}

function clear() {
  emit('update:modelValue', [])
  emit('change', [])
  emit('clear')
}
</script>

<template>
  <details class="yd-multi" :class="{ 'is-disabled': disabled }">
    <summary class="yd-control yd-multi__summary" :class="`yd-control--${size}`">
      <span class="yd-multi__text" :class="{ 'is-placeholder': modelValue.length === 0 }">{{ selectedLabels }}</span>
      <button
        v-if="clearable && modelValue.length > 0 && !disabled"
        type="button"
        class="yd-multi__clear"
        aria-label="清空"
        @click.prevent.stop="clear"
      >
        ×
      </button>
      <span class="yd-multi__arrow" aria-hidden="true">▾</span>
    </summary>
    <div class="yd-multi__panel">
      <label
        v-for="option in options"
        :key="String(option.value)"
        class="yd-multi__option"
        :class="{ 'is-disabled': disabled || option.disabled }"
      >
        <input
          type="checkbox"
          :checked="isChecked(option.value)"
          :disabled="disabled || option.disabled"
          @change="handleChange(option, $event)"
        />
        <span>{{ option.label }}</span>
      </label>
      <p v-if="options.length === 0" class="yd-multi__empty">暂无可选项</p>
    </div>
  </details>
</template>

<style scoped>
.yd-multi {
  position: relative;
  width: 100%;
}

.yd-multi__summary {
  display: flex;
  align-items: center;
  gap: 6px;
  list-style: none;
  cursor: pointer;
  user-select: none;
}

.yd-multi__summary::-webkit-details-marker {
  display: none;
}

.yd-multi__text {
  flex: 1;
  overflow: hidden;
  color: var(--yd-text-primary);
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 未选择时输入框内为灰色占位文案，占位文案不进入展开列表 */
.yd-multi__text.is-placeholder {
  color: var(--yd-text-tertiary);
}

.yd-multi__clear {
  border: none;
  background: transparent;
  color: var(--yd-text-tertiary);
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
}

.yd-multi__clear:hover {
  color: var(--yd-danger);
}

.yd-multi__arrow {
  color: var(--yd-text-tertiary);
  font-size: 10px;
}

.yd-multi__panel {
  position: absolute;
  z-index: 20;
  top: calc(100% + 4px);
  left: 0;
  width: 100%;
  max-height: 240px;
  overflow-y: auto;
  padding: 6px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-panel);
  box-shadow: var(--yd-shadow-pop);
}

.yd-multi__option {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: var(--yd-radius);
  cursor: pointer;
}

.yd-multi__option:hover {
  background: var(--yd-bg-subtle);
}

.yd-multi__option.is-disabled {
  color: var(--yd-text-tertiary);
  cursor: not-allowed;
}

.yd-multi__empty {
  padding: 8px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.is-disabled .yd-multi__summary {
  background: var(--yd-bg-subtle);
  color: var(--yd-text-tertiary);
  cursor: not-allowed;
}
</style>
