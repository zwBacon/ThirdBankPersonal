<script setup lang="ts">
// [新增] FieldType=textarea（FEATURE_CONFIG_CONTRACT v1.0.2 §1）
interface Props {
  modelValue?: string | null
  maxLength?: number
  rows?: number
  placeholder?: string
  disabled?: boolean
  readonly?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  maxLength: undefined,
  rows: 3,
  placeholder: '',
  disabled: false,
  readonly: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
}>()

function onInput(e: Event) {
  const v = (e.target as HTMLTextAreaElement).value
  emit('update:modelValue', v)
  emit('change', v)
}
</script>

<template>
  <div class="au-textarea" :class="{ 'is-disabled': disabled, 'is-readonly': readonly }">
    <textarea class="au-textarea__inner" :value="modelValue ?? ''" :maxlength="maxLength" :rows="rows"
      :placeholder="placeholder" :disabled="disabled" :readonly="readonly" @input="onInput"></textarea>
    <span v-if="maxLength" class="au-textarea__count">
      {{ (modelValue ?? '').length }} / {{ maxLength }}
    </span>
  </div>
</template>

<style scoped>
.au-textarea {
  position: relative;
  display: flex;
  flex-direction: column;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  transition: border-color 0.18s, box-shadow 0.18s;
}

.au-textarea:focus-within {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.au-textarea.is-disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
}

.au-textarea.is-readonly {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
}

.au-textarea__inner {
  width: 100%;
  padding: 10px 12px;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 14px;
  line-height: 1.55;
  color: var(--text-primary, #23202e);
  resize: vertical;
  font-family: inherit;
  box-sizing: border-box;
}

.au-textarea__inner::placeholder {
  color: var(--text-tertiary, #a5a1b3);
}

.au-textarea__count {
  position: absolute;
  right: 10px;
  bottom: 6px;
  font-size: 11px;
  color: var(--text-tertiary, #a5a1b3);
  pointer-events: none;
}
</style>
