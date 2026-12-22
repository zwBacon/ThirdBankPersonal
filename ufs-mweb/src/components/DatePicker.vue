<script setup lang="ts">
defineProps<{ modelValue: string; disabled?: boolean }>()
const emit = defineEmits<{ (e: 'update:modelValue', v: string): void }>()
</script>

<template>
  <div class="au-date-wrap" :class="{ 'is-disabled': disabled }">
    <span class="au-date-wrap__icon" aria-hidden="true">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
        stroke-linejoin="round">
        <rect x="3" y="5" width="18" height="16" rx="2" />
        <line x1="3" y1="10" x2="21" y2="10" />
        <line x1="8" y1="3" x2="8" y2="7" />
        <line x1="16" y1="3" x2="16" y2="7" />
      </svg>
    </span>
    <input type="date" class="au-date" :value="modelValue" :disabled="disabled"
      @input="emit('update:modelValue', ($event.target as HTMLInputElement).value)" />
  </div>
</template>

<style scoped>
.au-date-wrap {
  position: relative;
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

.au-date-wrap:focus-within {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.au-date-wrap.is-disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
}

/* 新增：左侧图标 */
.au-date-wrap__icon {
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

.au-date-wrap__icon svg {
  width: 100%;
  height: 100%;
}

.au-date-wrap:focus-within .au-date-wrap__icon {
  color: var(--primary, #6c5ce7);
}

/* 原生 input 去边框，撑满剩余空间 */
.au-date {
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

/* 隐藏原生的小日历图标（右侧），避免和左侧图标重复 */
.au-date::-webkit-calendar-picker-indicator {
  opacity: 0.55;
  cursor: pointer;
}

.au-date:disabled {
  cursor: not-allowed;
}
</style>
