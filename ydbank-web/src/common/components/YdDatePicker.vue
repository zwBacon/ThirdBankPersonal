<script setup lang="ts">
import type { YdDatePickerEmits, YdDatePickerProps } from './types'

withDefaults(defineProps<YdDatePickerProps>(), {
  modelValue: '',
  placeholder: '请选择日期',
  min: undefined,
  max: undefined,
  disabled: false,
  clearable: false,
  size: 'default',
})

const emit = defineEmits<YdDatePickerEmits>()

function handleChange(event: Event) {
  const value = (event.target as HTMLInputElement).value
  emit('update:modelValue', value)
  emit('change', value)
}

function clear() {
  emit('update:modelValue', '')
  emit('change', '')
  emit('clear')
}
</script>

<template>
  <span class="yd-date-picker" :class="{ 'is-disabled': disabled }">
    <input
      class="yd-control"
      :class="`yd-control--${size}`"
      type="date"
      :value="modelValue"
      :min="min"
      :max="max"
      :placeholder="placeholder"
      :disabled="disabled"
      @change="handleChange"
    />
    <button
      v-if="clearable && modelValue && !disabled"
      type="button"
      class="yd-date-picker__clear"
      aria-label="清空"
      @click="clear"
    >
      ×
    </button>
  </span>
</template>

<style scoped>
.yd-date-picker {
  position: relative;
  display: inline-flex;
  width: 100%;
}

.yd-date-picker__clear {
  position: absolute;
  top: 50%;
  right: 8px;
  transform: translateY(-50%);
  border: none;
  background: transparent;
  color: var(--yd-text-tertiary);
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
}

.yd-date-picker__clear:hover {
  color: var(--yd-danger);
}
</style>
