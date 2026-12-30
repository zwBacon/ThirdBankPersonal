<script setup lang="ts">
import type { SelectValue, YdSelectEmits, YdSelectProps } from './types'

const props = withDefaults(defineProps<YdSelectProps>(), {
  modelValue: null,
  options: () => [],
  placeholder: '请选择',
  disabled: false,
  clearable: false,
  size: 'default',
})

const emit = defineEmits<YdSelectEmits>()

function handleChange(event: Event) {
  const raw = (event.target as HTMLSelectElement).value
  if (raw === '') {
    clear()
    return
  }
  const option = props.options.find((item) => String(item.value) === raw) ?? null
  const value: SelectValue | null = option === null ? null : option.value
  emit('update:modelValue', value)
  emit('change', value, option)
}

function clear() {
  emit('update:modelValue', null)
  emit('change', null, null)
  emit('clear')
}
</script>

<template>
  <span class="yd-select" :class="{ 'is-disabled': disabled }">
    <select
      class="yd-control yd-select__native"
      :class="`yd-control--${size}`"
      :value="modelValue === null ? '' : String(modelValue)"
      :disabled="disabled"
      @change="handleChange"
    >
      <option value="">{{ placeholder }}</option>
      <option
        v-for="option in options"
        :key="String(option.value)"
        :value="String(option.value)"
        :disabled="option.disabled"
      >
        {{ option.label }}
      </option>
    </select>
    <button
      v-if="clearable && modelValue !== null && !disabled"
      type="button"
      class="yd-select__clear"
      aria-label="清空"
      @click="clear"
    >
      ×
    </button>
  </span>
</template>

<style scoped>
.yd-select {
  position: relative;
  display: inline-flex;
  width: 100%;
}

.yd-select__native {
  appearance: none;
  padding-right: 26px;
  cursor: pointer;
}

.yd-select__clear {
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

.yd-select__clear:hover {
  color: var(--yd-danger);
}
</style>
