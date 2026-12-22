<script setup lang="ts">
// [新增] FieldType=text（FEATURE_CONFIG_CONTRACT v1.0.2 §1）
interface Props {
  modelValue?: string | null
  maxLength?: number
  placeholder?: string
  disabled?: boolean
  readonly?: boolean
  clearable?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  maxLength: undefined,
  placeholder: '',
  disabled: false,
  readonly: false,
  clearable: true,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
  (e: 'change', v: string): void
  (e: 'blur'): void
  (e: 'focus'): void
}>()

function onInput(e: Event) {
  const v = (e.target as HTMLInputElement).value
  emit('update:modelValue', v)
  emit('change', v)
}

function clear() {
  emit('update:modelValue', '')
  emit('change', '')
}
</script>

<template>
  <div class="au-text-input" :class="{ 'is-disabled': disabled, 'is-readonly': readonly }">
    <input class="au-text-input__inner" type="text" autocomplete="off" :value="modelValue ?? ''" :maxlength="maxLength"
      :placeholder="placeholder" :disabled="disabled" :readonly="readonly" @input="onInput" @blur="emit('blur')"
      @focus="emit('focus')" />
    <button v-if="clearable && !disabled && !readonly && (modelValue ?? '') !== ''" class="au-text-input__clear"
      type="button" tabindex="-1" aria-label="清空" @click="clear">
      ×
    </button>
  </div>
</template>

<style scoped>
.au-text-input {
  position: relative;
  display: flex;
  align-items: center;
  height: 36px;
  padding: 0 12px;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: var(--radius-input, 7px);
  transition: border-color 0.18s, box-shadow 0.18s;
}

.au-text-input:hover:not(.is-disabled):not(.is-readonly) {
  border-color: var(--border-strong, rgba(108, 92, 231, 0.45));
}

.au-text-input:focus-within {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.au-text-input.is-disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
}

.au-text-input.is-readonly {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
}

.au-text-input__inner {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 14px;
  color: var(--text-primary, #23202e);
}

.au-text-input__inner::placeholder {
  color: var(--text-tertiary, #a5a1b3);
}

.au-text-input__clear {
  width: 16px;
  height: 16px;
  margin-left: 6px;
  padding: 0;
  border: 0;
  border-radius: 50%;
  background: rgba(124, 92, 220, 0.16);
  color: var(--primary, #6c5ce7);
  font-size: 12px;
  line-height: 1;
  cursor: pointer;
}

.au-text-input__clear:hover {
  background: rgba(124, 92, 220, 0.28);
}
</style>
