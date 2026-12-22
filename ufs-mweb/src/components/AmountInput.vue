<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import CurrencyIcon from '@/components/form/icons/CurrencyIcon.vue'

interface Props {
  modelValue?: string | number | null
  precision?: number
  min?: string | number | null
  max?: string | number | null
  placeholder?: string
  suffix?: string
  /** 币种代码；有值时显示币种徽章（前置） */
  currency?: string | null
  /** 是否显示币种徽章，默认 true */
  showCurrencyIcon?: boolean
  /** 徽章形态：combined（¥ CNY）/ code（CNY）/ symbol（¥） */
  currencyVariant?: 'symbol' | 'code' | 'combined'
  disabled?: boolean
  readonly?: boolean
  clearable?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  precision: 2,
  min: null,
  max: null,
  placeholder: '请输入金额',
  suffix: '',
  currency: null,
  showCurrencyIcon: true,
  currencyVariant: 'combined',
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

const focused = ref(false)
const hovered = ref(false)
const inputEl = ref<HTMLInputElement | null>(null)
const text = ref<string>(normalize(props.modelValue))

function normalize(v: string | number | null | undefined): string {
  if (v === null || v === undefined) return ''
  return sanitize(String(v), props.precision)
}

function sanitize(raw: string, precision: number): string {
  let s = raw.replace(/[^\d.-]/g, '')
  const neg = s.startsWith('-')
  s = s.replace(/-/g, '')
  if (neg) s = '-' + s
  const firstDot = s.indexOf('.')
  if (firstDot !== -1) {
    s = s.slice(0, firstDot + 1) + s.slice(firstDot + 1).replace(/\./g, '')
  }
  if (precision <= 0) {
    s = s.replace(/\./g, '')
  } else {
    const dot = s.indexOf('.')
    if (dot !== -1) s = s.slice(0, dot) + '.' + s.slice(dot + 1, dot + 1 + precision)
  }
  if (s === '-') return s
  s = s.replace(/^-\./, '-0.').replace(/^\./, '0.')
  return s
}

function formatThousands(v: string): string {
  if (!v || v === '-') return v
  const neg = v.startsWith('-')
  const body = neg ? v.slice(1) : v
  const [int, dec] = body.split('.')
  const intFmt = (int || '0').replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return (neg ? '-' : '') + intFmt + (dec !== undefined ? '.' + dec : '')
}

const display = computed(() => (focused.value ? text.value : formatThousands(text.value)))
const showClear = computed(
  () =>
    props.clearable &&
    !props.disabled &&
    !props.readonly &&
    text.value !== '' &&
    (hovered.value || focused.value),
)

/** 是否显示币种徽章：有币种 + 开关开启 */
const showCurrency = computed(() => props.showCurrencyIcon && !!props.currency)

/** suffix 是否显示：有币种徽章且 suffix === '元' 时省略（避免重复） */
const showSuffix = computed(() => {
  if (!props.suffix) return false
  if (showCurrency.value && props.suffix === '元') return false
  return true
})

watch(
  () => props.modelValue,
  (v) => {
    const next = normalize(v)
    if (next !== text.value) text.value = next
  },
)

function onInput(e: Event) {
  const el = e.target as HTMLInputElement
  const next = sanitize(el.value, props.precision)
  text.value = next
  if (focused.value && el.value !== next) el.value = next
  emit('update:modelValue', next)
  emit('change', next)
}

function onFocus() {
  focused.value = true
  emit('focus')
}

function onBlur() {
  focused.value = false
  let v = text.value
  if (v !== '' && v !== '-') {
    let n = Number(v)
    if (!Number.isNaN(n)) {
      if (props.min !== null && props.min !== undefined && n < Number(props.min))
        n = Number(props.min)
      if (props.max !== null && props.max !== undefined && n > Number(props.max))
        n = Number(props.max)
      v = n.toFixed(Math.max(0, props.precision))
    }
  }
  text.value = v
  emit('update:modelValue', v)
  emit('change', v)
  emit('blur')
}

function clear() {
  text.value = ''
  emit('update:modelValue', '')
  emit('change', '')
  inputEl.value?.focus()
}
</script>

<template>
  <div class="amount-input" :class="{
    'is-focus': focused,
    'is-disabled': disabled,
    'is-readonly': readonly,
    'has-suffix': showSuffix,
    'has-currency': showCurrency,
  }" @mouseenter="hovered = true" @mouseleave="hovered = false">
    <!-- 币种徽章（前置，无实心、单色） -->
    <CurrencyIcon v-if="showCurrency" :code="currency" size="md" :variant="currencyVariant"
      class="amount-input__currency" />
    <!-- 币种与输入框之间的分隔线 -->
    <span v-if="showCurrency" class="amount-input__currency-divider" aria-hidden="true" />

    <input ref="inputEl" class="amount-input__inner" type="text" inputmode="decimal" autocomplete="off" :value="display"
      :placeholder="placeholder" :disabled="disabled" :readonly="readonly" @input="onInput" @focus="onFocus"
      @blur="onBlur" />
    <button v-if="showClear" class="amount-input__clear" type="button" tabindex="-1" aria-label="清空" @mousedown.prevent
      @click="clear">
      ×
    </button>
    <span v-if="showSuffix" class="amount-input__suffix">{{ suffix }}</span>
  </div>
</template>

<style scoped>
.amount-input {
  position: relative;
  display: flex;
  align-items: center;
  height: 36px;
  padding: 0 12px;
  background: var(--au-surface, #fff);
  border: 1px solid var(--au-line, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  transition:
    border-color 0.18s ease,
    box-shadow 0.18s ease,
    background-color 0.18s ease;
}

.amount-input:hover:not(.is-disabled):not(.is-readonly) {
  border-color: var(--au-primary-soft, rgba(108, 92, 231, 0.45));
}

.amount-input.is-focus {
  border-color: var(--au-primary, #6c5ce7);
  box-shadow: 0 0 0 3px rgba(108, 92, 231, 0.12);
}

.amount-input.is-disabled {
  background: rgba(124, 92, 220, 0.04);
  cursor: not-allowed;
}

.amount-input.is-readonly {
  background: rgba(124, 92, 220, 0.03);
}

/* ==================== 币种徽章（前置） ==================== */
.amount-input__currency {
  flex-shrink: 0;
  color: var(--au-text-muted, #8a8699);
  transition: color 0.18s ease;
}

.amount-input.is-focus .amount-input__currency {
  color: var(--au-primary, #6c5ce7);
}

/* 币种与输入框之间的分隔线 */
.amount-input__currency-divider {
  width: 1px;
  height: 16px;
  margin: 0 10px 0 8px;
  background: var(--au-line, rgba(124, 92, 220, 0.16));
  flex-shrink: 0;
}

/* ==================== 输入框（左对齐） ==================== */
.amount-input__inner {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 14px;
  font-variant-numeric: tabular-nums;
  letter-spacing: 0.01em;
  color: var(--au-text, #23202e);
  text-align: left;
  /* ✅ 从 right 改为 left */
}

.amount-input__inner::placeholder {
  color: var(--au-text-muted, #a5a1b3);
  letter-spacing: 0;
  text-align: left;
}

.amount-input__inner:disabled {
  cursor: not-allowed;
  color: var(--au-text-muted, #a5a1b3);
}

/* ==================== 清除按钮（输入框右侧） ==================== */
.amount-input__clear {
  width: 16px;
  height: 16px;
  margin-left: 6px;
  padding: 0;
  border: 0;
  border-radius: 50%;
  background: rgba(124, 92, 220, 0.16);
  color: #6c5ce7;
  font-size: 12px;
  line-height: 1;
  cursor: pointer;
  transition: background-color 0.16s ease, transform 0.16s ease, opacity 0.16s ease;
  opacity: 0.85;
  flex-shrink: 0;
}

.amount-input__clear:hover {
  background: rgba(124, 92, 220, 0.28);
  transform: scale(1.08);
}

/* ==================== 后缀（如"万元"等，右侧） ==================== */
.amount-input__suffix {
  margin-left: 8px;
  padding-left: 10px;
  border-left: 1px solid var(--au-line, rgba(124, 92, 220, 0.16));
  font-size: 12px;
  color: var(--au-text-muted, #8a8699);
  white-space: nowrap;
  flex-shrink: 0;
}
</style>
