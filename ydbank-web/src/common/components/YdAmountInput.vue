<script setup lang="ts">
import { ref, watch } from 'vue'
import type { YdAmountInputEmits, YdAmountInputProps } from './types'

/**
 * 金额输入框。
 * 金额全程以字符串承载，比较与限幅通过 BigInt 换算最小单位完成，
 * 禁止使用 number / float 参与金额运算（《技术选型》3.3）。
 */
const props = withDefaults(defineProps<YdAmountInputProps>(), {
  modelValue: '',
  placeholder: '请输入金额',
  precision: 2,
  min: undefined,
  max: undefined,
  disabled: false,
  readonly: false,
  groupSeparator: true,
  size: 'default',
})

const emit = defineEmits<YdAmountInputEmits>()

const text = ref(props.modelValue)
const focused = ref(false)

watch(
  () => props.modelValue,
  (value) => {
    if (!focused.value) text.value = value
  },
)

function group(value: string): string {
  if (!value) return ''
  const [intPart, decPart] = value.split('.')
  const grouped = intPart.replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return decPart === undefined ? grouped : `${grouped}.${decPart}`
}

function normalize(value: string): string {
  if (value === '' || value === '.') return ''
  const [intPart = '0', decPart = ''] = value.split('.')
  const int = intPart.replace(/^0+(?=\d)/, '') || '0'
  const dec = decPart.slice(0, props.precision)
  return dec ? `${int}.${dec}` : int
}

function toScaled(value: string): bigint {
  const [intPart = '0', decPart = ''] = value.split('.')
  const digits = decPart.padEnd(props.precision, '0').slice(0, props.precision)
  return BigInt(`${intPart || '0'}${digits}`)
}

function clamp(value: string): string {
  if (value === '') return value
  const scaled = toScaled(value)
  if (props.min !== undefined && scaled < toScaled(props.min)) return props.min
  if (props.max !== undefined && scaled > toScaled(props.max)) return props.max
  return value
}

function handleFocus() {
  focused.value = true
  text.value = props.modelValue
}

function handleInput(event: Event) {
  const input = event.target as HTMLInputElement
  const raw = input.value.replace(/,/g, '')
  const pattern = props.precision > 0 ? new RegExp(`^\\d*(\\.\\d{0,${props.precision}})?$`) : /^\d*$/
  if (!pattern.test(raw)) {
    input.value = text.value
    return
  }
  text.value = raw
  emit('update:modelValue', raw)
  emit('change', raw)
}

function handleBlur() {
  focused.value = false
  const normalized = clamp(normalize(text.value.replace(/,/g, '')))
  text.value = props.groupSeparator ? group(normalized) : normalized
  emit('update:modelValue', normalized)
  emit('blur', normalized)
}
</script>

<template>
  <input
    class="yd-control yd-amount"
    :class="`yd-control--${size}`"
    type="text"
    inputmode="decimal"
    :value="text"
    :placeholder="placeholder"
    :disabled="disabled"
    :readonly="readonly"
    @focus="handleFocus"
    @input="handleInput"
    @blur="handleBlur"
  />
</template>

<style scoped>
.yd-amount {
  font-variant-numeric: tabular-nums;
  text-align: right;
}
</style>
