<script setup lang="ts">
import { computed } from 'vue'

interface Props {
  modelValue?: string | number | null
  precision?: number
  suffix?: string
  placeholder?: string
  disabled?: boolean
  min?: string | number | null
  max?: string | number | null
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  precision: 4,
  suffix: '%',
  placeholder: '请输入利率',
  disabled: false,
  min: null,
  max: null,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
}>()

const step = computed(() => String(Math.pow(10, -props.precision)))

function onInput(e: Event) {
  const v = (e.target as HTMLInputElement).value
  emit('update:modelValue', v)
  emit('change', v)
}
</script>

<template>
  <div class="au-rate-input" :class="{ 'is-disabled': disabled }">
    <span class="au-rate-input__icon" aria-hidden="true">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
        stroke-linejoin="round">
        <path d="M3 17l6-6 4 4 8-8" />
        <path d="M15 7h6v6" />
      </svg>
    </span>
    <input class="au-rate-input__inner" type="number" autocomplete="off" :value="modelValue ?? ''" :step="step"
      :min="min ?? undefined" :max="max ?? undefined" :placeholder="placeholder" :disabled="disabled"
      @input="onInput" />
    <span v-if="suffix" class="au-rate-input__suffix">{{ suffix }}</span>
  </div>
</template>

<style scoped>
.au-rate-input {
  display: flex;
  align-items: center;
  height: 36px;
  padding: 0 12px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  transition: border-color 0.18s, box-shadow 0.18s;
}

.au-rate-input:focus-within {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.au-rate-input.is-disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
}

/* 新增：左侧图标 */
.au-rate-input__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  margin-right: 8px;
  color: var(--text-tertiary, #8a8699);
  flex-shrink: 0;
  transition: color 0.18s;
}

.au-rate-input__icon svg {
  width: 100%;
  height: 100%;
}

.au-rate-input:focus-within .au-rate-input__icon {
  color: var(--primary, #6c5ce7);
}

.au-rate-input__inner {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 14px;
  text-align: right;
  font-variant-numeric: tabular-nums;
  color: var(--text-primary, #23202e);
}

.au-rate-input__inner::placeholder {
  color: var(--text-tertiary, #a5a1b3);
  text-align: left;
}

.au-rate-input__suffix {
  margin-left: 8px;
  padding-left: 10px;
  border-left: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}
</style>
