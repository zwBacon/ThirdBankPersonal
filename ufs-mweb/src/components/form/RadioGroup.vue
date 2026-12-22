<script setup lang="ts">
// [新增] FieldType=radio（FEATURE_CONFIG_CONTRACT v1.0.2 §1）
import { useDict } from '@/composables/useDict'

interface Props {
  modelValue?: string
  dictCode: string
  direction?: 'horizontal' | 'vertical'
  disabled?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  direction: 'horizontal',
  disabled: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
}>()

const { items, loading, error } = useDict(props.dictCode)

function choose(v: string) {
  if (props.disabled) return
  emit('update:modelValue', v)
  emit('change', v)
}
</script>

<template>
  <div class="au-radio-group" :class="[`is-${direction}`, { 'is-disabled': disabled }]">
    <div v-if="loading" class="au-radio-group__hint">加载中…</div>
    <div v-else-if="error" class="au-radio-group__hint is-error">{{ error.message || '字典加载失败' }}</div>
    <div v-else-if="items.length === 0" class="au-radio-group__hint">暂无选项</div>
    <template v-else>
      <label v-for="item in items" :key="item.value || item.code" class="au-radio-group__item"
        :class="{ 'is-checked': modelValue === (item.value || item.code) }">
        <input type="radio" :value="item.value || item.code" :checked="modelValue === (item.value || item.code)"
          :disabled="disabled" @change="choose(item.value || item.code)" />
        <span class="au-radio-group__dot" aria-hidden="true"></span>
        <span class="au-radio-group__label">{{ item.label }}</span>
      </label>
    </template>
  </div>
</template>

<style scoped>
.au-radio-group {
  display: flex;
  gap: 16px;
  min-height: 36px;
  align-items: center;
}

.au-radio-group.is-vertical {
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
}

.au-radio-group.is-disabled {
  opacity: 0.6;
  pointer-events: none;
}

.au-radio-group__item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: 13px;
  color: var(--text-secondary, #5a5a7a);
  user-select: none;
}

.au-radio-group__item input {
  display: none;
}

.au-radio-group__dot {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  border: 1.5px solid var(--border-strong, rgba(124, 92, 220, 0.3));
  background: var(--bg-panel, #fff);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  transition: border-color 0.15s, background-color 0.15s;
}

.au-radio-group__item.is-checked .au-radio-group__dot {
  border-color: var(--primary, #6c5ce7);
}

.au-radio-group__item.is-checked .au-radio-group__dot::after {
  content: '';
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--primary, #6c5ce7);
}

.au-radio-group__item.is-checked {
  color: var(--text-primary, #23202e);
  font-weight: 500;
}

.au-radio-group__hint {
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.au-radio-group__hint.is-error {
  color: #dc2626;
}
</style>
