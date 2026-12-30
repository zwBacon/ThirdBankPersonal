<script setup lang="ts">
import type { YdTimePickerEmits, YdTimePickerProps } from './types'

withDefaults(defineProps<YdTimePickerProps>(), {
  modelValue: '',
  placeholder: '请选择时间',
  min: undefined,
  max: undefined,
  step: 1,
  disabled: false,
  clearable: false,
  size: 'default',
})

const emit = defineEmits<YdTimePickerEmits>()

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
  <span class="yd-time-picker">
    <input
      class="yd-control"
      :class="`yd-control--${size}`"
      type="time"
      :value="modelValue"
      :min="min"
      :max="max"
      :step="step"
      :placeholder="placeholder"
      :disabled="disabled"
      @change="handleChange"
    />
    <button
      v-if="clearable && modelValue && !disabled"
      type="button"
      class="yd-time-picker__clear"
      aria-label="清空"
      @click="clear"
    >
      ×
    </button>
  </span>
</template>

<style scoped>
.yd-time-picker {
  position: relative;
  display: inline-flex;
  width: 100%;
}

.yd-time-picker__clear {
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

.yd-time-picker__clear:hover {
  color: var(--yd-danger);
}
</style>
