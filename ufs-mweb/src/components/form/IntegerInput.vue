<script setup lang="ts">
interface Props {
  modelValue?: string | number | null
  min?: string | number | null
  max?: string | number | null
  placeholder?: string
  suffix?: string
  disabled?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  min: null,
  max: null,
  placeholder: '请输入整数',
  suffix: '',
  disabled: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
}>()

function onInput(e: Event) {
  const el = e.target as HTMLInputElement
  const cleaned = el.value.replace(/[^\d-]/g, '').replace(/(?!^)-/g, '')
  if (el.value !== cleaned) el.value = cleaned
  emit('update:modelValue', cleaned)
  emit('change', cleaned)
}
</script>

<template>
  <div class="au-int-input" :class="{ 'is-disabled': disabled, 'has-suffix': !!suffix }">
    <span class="au-int-input__icon" aria-hidden="true">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
        stroke-linejoin="round">
        <line x1="4" y1="9" x2="20" y2="9" />
        <line x1="4" y1="15" x2="20" y2="15" />
        <line x1="10" y1="3" x2="8" y2="21" />
        <line x1="16" y1="3" x2="14" y2="21" />
      </svg>
    </span>
    <input class="au-int-input__inner" type="text" inputmode="numeric" autocomplete="off" :value="modelValue ?? ''"
      :placeholder="placeholder" :disabled="disabled" @input="onInput" />
    <span v-if="suffix" class="au-int-input__suffix">{{ suffix }}</span>
  </div>
</template>

<style scoped>
.au-int-input {
  display: flex;
  align-items: center;
  height: 36px;
  padding: 0 12px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  transition: border-color 0.18s, box-shadow 0.18s;
}

.au-int-input:focus-within {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.au-int-input.is-disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
}

/* 新增：左侧图标 */
.au-int-input__icon {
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

.au-int-input__icon svg {
  width: 100%;
  height: 100%;
}

.au-int-input:focus-within .au-int-input__icon {
  color: var(--primary, #6c5ce7);
}

.au-int-input__inner {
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

.au-int-input__inner::placeholder {
  color: var(--text-tertiary, #a5a1b3);
  text-align: left;
}

.au-int-input__suffix {
  margin-left: 8px;
  padding-left: 10px;
  border-left: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}
</style>
