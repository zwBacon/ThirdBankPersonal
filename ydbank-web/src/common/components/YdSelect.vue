<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { SelectValue, YdSelectEmits, YdSelectProps } from './types'

const props = withDefaults(defineProps<YdSelectProps>(), {
  modelValue: null,
  options: () => [],
  placeholder: '请选择',
  disabled: false,
  clearable: false,
  size: 'default',
})

const emit = defineEmits<YdSelectEmits>()

const selectRef = ref<HTMLSelectElement | null>(null)

/** 未选择：输入框内以灰色占位文案展示，占位文案不参与选项列表 */
const isEmpty = computed(() => props.modelValue === null || props.modelValue === undefined || props.modelValue === '')

/** 无可选数据时列表展示空状态提示（不可选中的占位行，不是业务选项） */
const hasOptions = computed(() => props.options.length > 0)

/**
 * 选项异步到位后重新对齐选中值：原生 select 在选项列表变化时可能自动选中首项，
 * 未选择状态必须保持空白（占位文案由输入框内的提示层展示）。
 */
watch(
  [() => props.options, () => props.modelValue],
  () => {
    const el = selectRef.value
    if (el === null) return
    const target = isEmpty.value ? '' : String(props.modelValue)
    if (el.value !== target) el.value = target
  },
  { flush: 'post' },
)

function handleChange(event: Event) {
  const raw = (event.target as HTMLSelectElement).value
  if (raw === '') {
    clear()
    return
  }
  const option = props.options.find((item) => String(item.value) === raw) ?? null
  const value: SelectValue | null = option === null ? null : option.value
  emit('update:modelValue', value)
  emit('change', value, option)
}

function clear() {
  emit('update:modelValue', null)
  emit('change', null, null)
  emit('clear')
}
</script>

<template>
  <span class="yd-select" :class="{ 'is-disabled': disabled }">
    <select
      ref="selectRef"
      class="yd-control yd-select__native"
      :class="[`yd-control--${size}`, { 'is-placeholder': isEmpty }]"
      :value="modelValue === null || modelValue === undefined ? '' : String(modelValue)"
      :disabled="disabled"
      @change="handleChange"
    >
      <option
        v-for="option in options"
        :key="String(option.value)"
        :value="String(option.value)"
        :disabled="option.disabled"
      >
        {{ option.label }}
      </option>
      <option v-if="!hasOptions" value="__yd_empty__" disabled>暂无可选项</option>
    </select>
    <span v-if="isEmpty" class="yd-select__placeholder" aria-hidden="true">{{ placeholder }}</span>
    <button
      v-if="clearable && !isEmpty && !disabled"
      type="button"
      class="yd-select__clear"
      aria-label="清空"
      @click="clear"
    >
      ×
    </button>
  </span>
</template>

<style scoped>
.yd-select {
  position: relative;
  display: inline-flex;
  width: 100%;
}

.yd-select__native {
  appearance: none;
  padding-right: 26px;
  cursor: pointer;
}

/* 未选择时输入框内的灰色占位文案：不占用选项列表，点击穿透到下拉控件 */
.yd-select__placeholder {
  position: absolute;
  top: 50%;
  left: 11px;
  max-width: calc(100% - 34px);
  overflow: hidden;
  transform: translateY(-50%);
  color: var(--yd-text-tertiary);
  text-overflow: ellipsis;
  white-space: nowrap;
  pointer-events: none;
}

.yd-select__clear {
  position: absolute;
  top: 50%;
  right: 8px;
  transform: translateY(-50%);
  border: none;
  background: transparent;
  color: var(--yd-text-tertiary);
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
}

.yd-select__clear:hover {
  color: var(--yd-danger);
}
</style>
