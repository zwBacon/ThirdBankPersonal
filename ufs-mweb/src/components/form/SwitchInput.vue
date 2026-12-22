<script setup lang="ts">
// [新增] FieldType=switch（FEATURE_CONFIG_CONTRACT v1.0.2 §1）
// 值域：'TRUE' | 'FALSE'（后端布尔以字符串存储）
interface Props {
  modelValue?: 'TRUE' | 'FALSE'
  activeText?: string
  inactiveText?: string
  disabled?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: 'FALSE',
  activeText: '是',
  inactiveText: '否',
  disabled: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: 'TRUE' | 'FALSE'): void
  (e: 'change', v: 'TRUE' | 'FALSE'): void
}>()

function toggle() {
  if (props.disabled) return
  const next: 'TRUE' | 'FALSE' = props.modelValue === 'TRUE' ? 'FALSE' : 'TRUE'
  emit('update:modelValue', next)
  emit('change', next)
}
</script>

<template>
  <div class="au-switch-row" :class="{ 'is-disabled': disabled }">
    <button type="button" class="au-switch" :class="{ on: modelValue === 'TRUE' }" :disabled="disabled"
      :aria-pressed="modelValue === 'TRUE'" @click="toggle">
      <span class="au-switch__thumb"></span>
    </button>
    <span class="au-switch__text">
      {{ modelValue === 'TRUE' ? activeText : inactiveText }}
    </span>
  </div>
</template>

<style scoped>
.au-switch-row {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 36px;
}

.au-switch {
  width: 40px;
  height: 22px;
  border-radius: 999px;
  background: var(--border-strong, #d5cfe3);
  position: relative;
  padding: 0;
  border: none;
  cursor: pointer;
  transition: background 0.2s;
  flex-shrink: 0;
}

.au-switch.on {
  background: var(--primary, #6c5ce7);
}

.au-switch__thumb {
  position: absolute;
  top: 3px;
  left: 3px;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: #fff;
  transition: transform 0.2s;
  box-shadow: 0 1px 3px rgba(28, 18, 48, 0.2);
}

.au-switch.on .au-switch__thumb {
  transform: translateX(18px);
}

.au-switch__text {
  font-size: 12px;
  color: var(--text-secondary, #5a5a7a);
}

.au-switch-row.is-disabled {
  opacity: 0.6;
}
</style>
