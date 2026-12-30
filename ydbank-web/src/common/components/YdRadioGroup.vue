<script setup lang="ts">
import type { SelectValue, YdRadioGroupEmits, YdRadioGroupProps } from './types'
import { uuid } from '@/common/utils/trace'

const props = withDefaults(defineProps<YdRadioGroupProps>(), {
  modelValue: null,
  options: () => [],
  disabled: false,
  direction: 'horizontal',
  name: undefined,
})

const emit = defineEmits<YdRadioGroupEmits>()

const groupName = props.name ?? `yd-radio-${uuid()}`

function handleChange(value: SelectValue) {
  emit('update:modelValue', value)
  emit('change', value)
}
</script>

<template>
  <span class="yd-radio-group" :class="`yd-radio-group--${direction}`">
    <label
      v-for="option in options"
      :key="String(option.value)"
      class="yd-radio"
      :class="{ 'is-disabled': disabled || option.disabled }"
    >
      <input
        type="radio"
        :name="groupName"
        :value="String(option.value)"
        :checked="modelValue === option.value"
        :disabled="disabled || option.disabled"
        @change="handleChange(option.value)"
      />
      <span>{{ option.label }}</span>
    </label>
  </span>
</template>

<style scoped>
.yd-radio-group {
  display: flex;
  gap: 16px;
}

.yd-radio-group--vertical {
  flex-direction: column;
  gap: 8px;
}

.yd-radio {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
}

.yd-radio input {
  accent-color: var(--yd-primary);
  cursor: inherit;
}

.yd-radio.is-disabled {
  color: var(--yd-text-tertiary);
  cursor: not-allowed;
}
</style>
