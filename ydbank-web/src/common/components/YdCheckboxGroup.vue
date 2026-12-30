<script setup lang="ts">
import type { SelectOption, SelectValue, YdCheckboxGroupEmits, YdCheckboxGroupProps } from './types'

const props = withDefaults(defineProps<YdCheckboxGroupProps>(), {
  modelValue: () => [],
  options: () => [],
  disabled: false,
  direction: 'horizontal',
  min: undefined,
  max: undefined,
})

const emit = defineEmits<YdCheckboxGroupEmits>()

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
    if (props.min !== undefined && current.length <= props.min) {
      input.checked = true
      return
    }
    const index = current.indexOf(option.value)
    if (index >= 0) current.splice(index, 1)
  }

  emit('update:modelValue', current)
  emit('change', current)
}

function isChecked(value: SelectValue): boolean {
  return props.modelValue.includes(value)
}
</script>

<template>
  <span class="yd-checkbox-group" :class="`yd-checkbox-group--${direction}`">
    <label
      v-for="option in options"
      :key="String(option.value)"
      class="yd-checkbox"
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
  </span>
</template>

<style scoped>
.yd-checkbox-group {
  display: flex;
  gap: 16px;
}

.yd-checkbox-group--vertical {
  flex-direction: column;
  gap: 8px;
}

.yd-checkbox {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
}

.yd-checkbox input {
  accent-color: var(--yd-primary);
  cursor: inherit;
}

.yd-checkbox.is-disabled {
  color: var(--yd-text-tertiary);
  cursor: not-allowed;
}
</style>
