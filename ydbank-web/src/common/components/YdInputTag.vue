<script setup lang="ts">
import { ref } from 'vue'
import type { YdInputTagEmits, YdInputTagProps } from './types'

const props = withDefaults(defineProps<YdInputTagProps>(), {
  modelValue: () => [],
  placeholder: '输入后回车添加',
  maxCount: undefined,
  maxlength: undefined,
  disabled: false,
  allowDuplicate: false,
})

const emit = defineEmits<YdInputTagEmits>()

const draft = ref('')

function emitValue(next: string[]) {
  emit('update:modelValue', next)
  emit('change', next)
}

function add() {
  const value = draft.value.trim()
  if (value === '' || props.disabled) return
  if (!props.allowDuplicate && props.modelValue.includes(value)) {
    draft.value = ''
    return
  }
  if (props.maxCount !== undefined && props.modelValue.length >= props.maxCount) return

  draft.value = ''
  emitValue([...props.modelValue, value])
  emit('add', value)
}

function remove(value: string, index: number) {
  if (props.disabled) return
  const next = props.modelValue.filter((_, current) => current !== index)
  emitValue(next)
  emit('remove', value, index)
}

function handleKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' || event.key === ',') {
    event.preventDefault()
    add()
    return
  }
  if (event.key === 'Backspace' && draft.value === '' && props.modelValue.length > 0) {
    const index = props.modelValue.length - 1
    remove(props.modelValue[index], index)
  }
}
</script>

<template>
  <div class="yd-input-tag yd-control" :class="{ 'is-disabled': disabled }">
    <span v-for="(tag, index) in modelValue" :key="`${tag}-${index}`" class="yd-input-tag__item">
      <span>{{ tag }}</span>
      <button v-if="!disabled" type="button" class="yd-input-tag__close" aria-label="移除" @click="remove(tag, index)">
        ×
      </button>
    </span>
    <input
      v-model="draft"
      class="yd-input-tag__input"
      type="text"
      :placeholder="modelValue.length === 0 ? placeholder : ''"
      :maxlength="maxlength"
      :disabled="disabled"
      @keydown="handleKeydown"
      @blur="add"
    />
  </div>
</template>

<style scoped>
.yd-input-tag {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
  height: auto;
  min-height: var(--yd-control-height);
  padding: 4px 8px;
  cursor: text;
}

.yd-input-tag.is-disabled {
  background: var(--yd-bg-subtle);
  cursor: not-allowed;
}

.yd-input-tag__item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 20px;
  padding: 0 6px;
  border-radius: var(--yd-radius);
  background: rgba(31, 111, 235, 0.1);
  color: var(--yd-primary);
  font-size: 12px;
}

.yd-input-tag__close {
  border: none;
  background: transparent;
  color: inherit;
  font-size: 12px;
  line-height: 1;
  cursor: pointer;
  opacity: 0.7;
}

.yd-input-tag__close:hover {
  opacity: 1;
}

.yd-input-tag__input {
  flex: 1;
  min-width: 80px;
  height: 22px;
  border: none;
  background: transparent;
  color: var(--yd-text-primary);
  font-family: inherit;
  font-size: 13px;
  outline: none;
}
</style>
