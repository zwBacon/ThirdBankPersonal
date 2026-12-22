<script setup lang="ts">
// [改造] 第 1 轮 · 字段规则驱动
// 契约：POST /v2/product-field-rules
//   visible / required / readonly / options / validateRule 全部由接口返回
//   前端不再计算 visibleWhen / requiredWhen / disabledWhen（useConditionEvaluator 已移除）
import { computed, watch } from 'vue'
import type {
  ProductFieldConfig,
  VisibleOnMode,
} from '@/modules/product-center/types/feature-config'
import type { FieldRule } from '@/modules/product-center/types/v2'
import FieldRenderer from './FieldRenderer.vue'

interface Props {
  field: ProductFieldConfig
  modelValue: unknown
  formValues: Record<string, unknown>
  mode: VisibleOnMode
  error?: string
  parentDisabled?: boolean
  /** 后端字段规则；缺省时按字段静态配置兜底（不做条件求值） */
  rule?: FieldRule
}

const props = withDefaults(defineProps<Props>(), {
  error: undefined,
  parentDisabled: false,
  rule: undefined,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: unknown): void
  (e: 'clear', key: string): void
}>()

const visible = computed<boolean>(() => props.rule?.visible !== false)

const isReadonlyType = computed(() => props.field.type === 'readonly')
const isModeLocked = computed(() => props.mode === 'view' || props.mode === 'diff')

const required = computed<boolean>(() =>
  props.rule ? props.rule.required === true : props.field.required === true,
)

/** 是否因模式锁定 */
const isReadonlyMode = computed(() => props.mode === 'view' || props.mode === 'diff')

const finalDisabled = computed<boolean>(() =>
  isReadonlyType.value                       // ① 类型即只读
  || props.rule?.readonly === true           // ② 后端规则
  || props.field.disabled === true           // ③ 页面注入的派生结果
  || props.parentDisabled                    // ④ 父级禁用
  || isModeLocked.value,                     // ⑤ 模式锁定
)

/** 展示文案：接口 label 优先 */
const labelText = computed(() => props.rule?.fieldName || props.field.label)

/** 错误文案：外部错误优先，其次接口 errorMessage（errorCode 非空视为后端已判错） */
const errorText = computed(
  () => props.error || (props.rule?.errorCode ? props.rule.errorMessage || '' : ''),
)

/** 显隐切换清理：hidden 且 onHideValue='clear' 时清空 */
watch(visible, (v) => {
  if (!v && props.field.onHideValue === 'clear') {
    emit('clear', props.field.key)
  }
})

function update(v: unknown) {
  emit('update:modelValue', v)
}
</script>

<template>
  <div v-if="visible" class="au-schema-field" :class="[
    `au-schema-field--span-${field.span ?? 1}`,
    { 'is-required': required, 'is-disabled': finalDisabled, 'has-error': !!errorText },
  ]">
    <label class="au-schema-field__label">
      {{ labelText }}
      <em v-if="required" class="au-schema-field__required">*</em>
      <span v-if="field.help" class="au-schema-field__help" :title="field.help">?</span>
    </label>

    <FieldRenderer :field="field" :model-value="modelValue" :form-values="formValues" :rule="rule"
      :disabled="finalDisabled" @update:model-value="update" />

    <div v-if="errorText" class="au-schema-field__error">{{ errorText }}</div>
    <div v-else-if="field.help" class="au-schema-field__hint">{{ field.help }}</div>
  </div>
</template>

<style scoped>
.au-schema-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.au-schema-field--span-1 {
  grid-column: span 1;
}

.au-schema-field--span-2 {
  grid-column: span 2;
}

.au-schema-field--span-3 {
  grid-column: span 3;
}

.au-schema-field__label {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary, #5a5a7a);
  line-height: 1.4;
}

.au-schema-field__required {
  color: #dc2626;
  font-style: normal;
}

.au-schema-field__help {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 14px;
  height: 14px;
  margin-left: 2px;
  font-size: 10px;
  color: var(--text-tertiary, #8a8699);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 50%;
  cursor: help;
}

.au-schema-field__error {
  font-size: 11px;
  color: #dc2626;
  line-height: 1.4;
}

.au-schema-field__hint {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
  line-height: 1.4;
}

.au-schema-field.has-error :deep(input),
.au-schema-field.has-error :deep(textarea),
.au-schema-field.has-error :deep(.dict-select),
.au-schema-field.has-error :deep(.au-text-input) {
  border-color: #dc2626;
}
</style>
