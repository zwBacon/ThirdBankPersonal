<script setup lang="ts">
import { ref, watch } from 'vue'
import type { YdNumberInputEmits, YdNumberInputProps } from './types'

const props = withDefaults(defineProps<YdNumberInputProps>(), {
  modelValue: null,
  min: undefined,
  max: undefined,
  step: 1,
  precision: 0,
  placeholder: '请输入数字',
  disabled: false,
  size: 'default',
})

const emit = defineEmits<YdNumberInputEmits>()

const text = ref(props.modelValue === null ? '' : String(props.modelValue))

watch(
  () => props.modelValue,
  (value) => {
    text.value = value === null ? '' : String(value)
  },
)

function round(value: number): number {
  if (props.precision <= 0) return Math.round(value)
  return Number(value.toFixed(props.precision))
}

function commit(value: number | null) {
  let next = value
  if (next !== null) {
    next = round(next)
    if (props.min !== undefined && next < props.min) next = props.min
    if (props.max !== undefined && next > props.max) next = props.max
  }
  text.value = next === null ? '' : String(next)
  emit('update:modelValue', next)
  emit('change', next)
}

function handleInput(event: Event) {
  const raw = (event.target as HTMLInputElement).value
  text.value = raw
  if (raw === '') {
    emit('update:modelValue', null)
    emit('change', null)
    return
  }
  const parsed = Number(raw)
  if (Number.isNaN(parsed)) return
  emit('update:modelValue', parsed)
  emit('change', parsed)
}

function handleBlur() {
  const parsed = text.value === '' ? null : Number(text.value)
  commit(parsed !== null && Number.isNaN(parsed) ? null : parsed)
}

function stepBy(delta: number) {
  if (props.disabled) return
  commit((props.modelValue ?? 0) + delta)
}
</script>

<template>
  <span class="yd-number" :class="{ 'is-disabled': disabled }">
    <input
      class="yd-control yd-number__input"
      :class="`yd-control--${size}`"
      type="number"
      :value="text"
      :min="min"
      :max="max"
      :step="step"
      :placeholder="placeholder"
      :disabled="disabled"
      @input="handleInput"
      @blur="handleBlur"
    />
    <span class="yd-number__actions">
      <button type="button" class="yd-number__step" :disabled="disabled" aria-label="增加" @click="stepBy(step)">+</button>
      <button type="button" class="yd-number__step" :disabled="disabled" aria-label="减少" @click="stepBy(-step)">−</button>
    </span>
  </span>
</template>

<style scoped>
.yd-number {
  position: relative;
  display: inline-flex;
  width: 100%;
}

.yd-number__input {
  padding-right: 28px;
  appearance: textfield;
}

.yd-number__input::-webkit-outer-spin-button,
.yd-number__input::-webkit-inner-spin-button {
  appearance: none;
  margin: 0;
}

.yd-number__actions {
  position: absolute;
  top: 1px;
  right: 1px;
  bottom: 1px;
  display: flex;
  flex-direction: column;
  width: 22px;
  border-left: 1px solid var(--yd-border-light);
}

.yd-number__step {
  flex: 1;
  border: none;
  background: transparent;
  color: var(--yd-text-secondary);
  font-size: 11px;
  line-height: 1;
  cursor: pointer;
}

.yd-number__step:hover:not(:disabled) {
  background: var(--yd-bg-subtle);
  color: var(--yd-primary);
}

.yd-number__step:disabled {
  color: var(--yd-text-tertiary);
  cursor: not-allowed;
}
</style>
