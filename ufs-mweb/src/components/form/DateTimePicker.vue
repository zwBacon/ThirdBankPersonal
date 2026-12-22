<script setup lang="ts">
import { computed } from 'vue'

interface Props {
  modelValue?: string | null
  disabled?: boolean
  placeholder?: string
}
const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  disabled: false,
  placeholder: '',
})
const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
}>()

const inputValue = computed(() => {
  const v = props.modelValue
  if (!v) return ''
  const m = /^(\d{4}-\d{2}-\d{2})[ T](\d{2}:\d{2})(?::(\d{2}))?/.exec(String(v))
  if (!m) return ''
  return `${m[1]}T${m[2]}:${m[3] ?? '00'}`
})

function onInput(e: Event) {
  const raw = (e.target as HTMLInputElement).value
  if (!raw) {
    emit('update:modelValue', '')
    emit('change', '')
    return
  }
  const s = raw.replace('T', ' ')
  const withSec = s.length === 16 ? `${s}:00` : s
  emit('update:modelValue', withSec)
  emit('change', withSec)
}
</script>

<template>
  <div class="au-datetime-wrap" :class="{ 'is-disabled': disabled }">
    <span class="au-datetime-wrap__icon" aria-hidden="true">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
        stroke-linejoin="round">
        <circle cx="12" cy="12" r="9" />
        <polyline points="12 7 12 12 15 14" />
      </svg>
    </span>
    <input class="au-datetime" type="datetime-local" step="1" :value="inputValue" :disabled="disabled"
      :placeholder="placeholder" @input="onInput" />
  </div>
</template>

<style scoped>
.au-datetime-wrap {
  display: flex;
  align-items: center;
  width: 100%;
  height: 36px;
  padding: 0 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  background: var(--bg-panel, #fff);
  box-sizing: border-box;
  transition: border-color 0.18s, box-shadow 0.18s;
}

.au-datetime-wrap:focus-within {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.au-datetime-wrap.is-disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
}

/* 新增：左侧图标 */
.au-datetime-wrap__icon {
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

.au-datetime-wrap__icon svg {
  width: 100%;
  height: 100%;
}

.au-datetime-wrap:focus-within .au-datetime-wrap__icon {
  color: var(--primary, #6c5ce7);
}

.au-datetime {
  flex: 1;
  min-width: 0;
  height: 100%;
  padding: 0;
  border: none;
  outline: none;
  background: transparent;
  color: var(--text-primary, #23202e);
  font-size: 13px;
  font-family: inherit;
  box-sizing: border-box;
}

.au-datetime::-webkit-calendar-picker-indicator {
  opacity: 0.55;
  cursor: pointer;
}

.au-datetime:disabled {
  cursor: not-allowed;
}
</style>
