<script setup lang="ts">
interface Option {
  label: string
  value: string
}

interface Props {
  modelValue: string
  options: Option[]
  placeholder?: string
  disabled?: boolean
  clearable?: boolean
  width?: string
}

const props = withDefaults(defineProps<Props>(), {
  placeholder: '请选择',
  disabled: false,
  clearable: true,
  width: '220px',
})

const emit = defineEmits<{ (e: 'update:modelValue', v: string): void }>()

function onChange(e: Event) {
  emit('update:modelValue', (e.target as HTMLSelectElement).value)
}

function clear(e: Event) {
  e.stopPropagation()
  emit('update:modelValue', '')
}
</script>

<template>
  <div class="clearable-select" :style="{ width }">
    <select class="clearable-select__native" :value="modelValue" :disabled="disabled" @change="onChange">
      <option value="">{{ placeholder }}</option>
      <option v-for="opt in options" :key="opt.value" :value="opt.value">
        {{ opt.label }}
      </option>
    </select>

    <!-- 下拉箭头 -->
    <span class="clearable-select__arrow" aria-hidden="true">
      <svg viewBox="0 0 10 6" width="10" height="6">
        <path d="M0 0l5 6 5-6z" fill="currentColor" />
      </svg>
    </span>

    <!-- 清除叉号 -->
    <button v-if="clearable && modelValue && !disabled" class="clearable-select__clear" type="button" aria-label="清空"
      @click="clear">
      ×
    </button>
  </div>
</template>

<style scoped>
.clearable-select {
  position: relative;
  display: inline-flex;
  align-items: center;
}

.clearable-select__native {
  width: 100%;
  height: 34px;
  padding: 0 56px 0 12px;
  font-size: 13px;
  color: var(--text-primary, #23202e);
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  outline: none;
  font-family: inherit;
  cursor: pointer;
  appearance: none;
  -webkit-appearance: none;
  -moz-appearance: none;
  box-sizing: border-box;
}

.clearable-select__native:disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
  opacity: 0.75;
}

.clearable-select__native:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.clearable-select__arrow {
  position: absolute;
  right: 10px;
  top: 50%;
  transform: translateY(-50%);
  color: var(--text-tertiary, #8a8699);
  pointer-events: none;
  display: flex;
  align-items: center;
}

.clearable-select__clear {
  position: absolute;
  right: 28px;
  top: 50%;
  transform: translateY(-50%);
  width: 16px;
  height: 16px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: rgba(124, 92, 220, 0.16);
  color: var(--primary, #6c5ce7);
  font-size: 12px;
  line-height: 1;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: inherit;
}

.clearable-select__clear:hover {
  background: rgba(124, 92, 220, 0.3);
}
</style>
