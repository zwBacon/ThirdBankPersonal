<script setup lang="ts">
// [新增] 契约要求 · 通用 Tab 容器
// 仅渲染 Tab 按钮；内容由外部控制（v-if/v-show）
interface Tab {
  key: string
  label: string
  badge?: string | number
}

interface Props {
  modelValue: string
  tabs: Tab[]
}

const props = defineProps<Props>()

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
}>()

function choose(key: string) {
  if (key === props.modelValue) return
  emit('update:modelValue', key)
  emit('change', key)
}
</script>

<template>
  <nav class="au-tabs" role="tablist">
    <button v-for="tab in tabs" :key="tab.key" class="au-tab" :class="{ active: modelValue === tab.key }" type="button"
      role="tab" :aria-selected="modelValue === tab.key" @click="choose(tab.key)">
      {{ tab.label }}
      <span v-if="tab.badge !== undefined && tab.badge !== ''" class="au-tab-count">{{ tab.badge }}</span>
    </button>
  </nav>
</template>

<style scoped>
.au-tabs {
  display: flex;
  gap: 2px;
  padding: 3px;
  background: rgba(107, 63, 191, 0.04);
  border-radius: 9px;
  flex-wrap: wrap;
}

.au-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 14px;
  border-radius: 7px;
  font-size: 11.5px;
  font-weight: 500;
  color: var(--text-secondary, #5a5a7a);
  background: none;
  border: 1px solid transparent;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
  font-family: inherit;
}

.au-tab:hover {
  color: var(--primary, #6c5ce7);
}

.au-tab.active {
  background: var(--bg-panel, #fff);
  color: var(--primary, #6c5ce7);
  font-weight: 600;
  border-color: var(--border-strong, #d5cfe3);
}

.au-tab-count {
  font-size: 10px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--bg-subtle, #f0ecf8);
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.au-tab.active .au-tab-count {
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
  color: var(--primary, #6c5ce7);
}
</style>
