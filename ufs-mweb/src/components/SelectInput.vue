<script setup lang="ts">
defineProps<{
  modelValue: string
  options: Array<{ label: string; value: string }>
  placeholder?: string
  disabled?: boolean
}>()
const emit = defineEmits<{ (e: 'update:modelValue', v: string): void }>()
</script>

<template>
  <select class="au-select" :value="modelValue" :disabled="disabled"
    @change="emit('update:modelValue', ($event.target as HTMLSelectElement).value)">
    <option value="" disabled>{{ placeholder || '请选择' }}</option>
    <option v-for="opt in options" :key="opt.value" :value="opt.value">{{ opt.label }}</option>
  </select>
</template>

<style scoped>
.au-select {
  width: 100%;
  height: 36px;
  padding: 0 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-input);
  background: var(--bg-panel);
  color: var(--text-primary);
  font-size: 13px;
  outline: none;
  transition: all var(--transition);
  appearance: none;
  cursor: pointer;
  box-sizing: border-box;
}

.au-select:focus {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px var(--primary-ring);
}

.au-select:disabled {
  background: var(--bg-subtle);
  color: var(--text-tertiary);
  cursor: not-allowed;
}
</style>
