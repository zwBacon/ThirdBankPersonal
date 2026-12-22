<script setup lang="ts">
import { computed } from 'vue'
import type { ProductFieldConfig } from '@/modules/product-center/types/feature-config'
import type { FieldRule } from '@/modules/product-center/types/v2'

import TextInput from '@/components/form/TextInput.vue'
import TextareaInput from '@/components/form/TextareaInput.vue'
import AmountInput from '@/components/AmountInput.vue'
import RateInput from '@/components/form/RateInput.vue'
import PercentInput from '@/components/form/PercentInput.vue'
import IntegerInput from '@/components/form/IntegerInput.vue'
import DatePicker from '@/components/DatePicker.vue'
import DateTimePicker from '@/components/form/DateTimePicker.vue'
import DictSelect from '@/components/DictSelect.vue'
import MultiSelect from '@/components/form/MultiSelect.vue'
import RadioGroup from '@/components/form/RadioGroup.vue'
import SwitchInput from '@/components/form/SwitchInput.vue'
import ReadonlyField from '@/components/form/ReadonlyField.vue'
import ArrayField from '@/components/form/ArrayField.vue'
import FileUpload from '@/components/form/FileUpload.vue'
import ImageUpload from '@/components/form/ImageUpload.vue'
import RichTextArea from '@/components/form/RichTextArea.vue'
import { toChineseAmount } from '@/utils/chinese-number'

import type {
  Condition,
  ConditionGroup,
  ConditionalDict,
} from '@/modules/product-center/types/feature-config'

interface Props {
  field: ProductFieldConfig
  modelValue: unknown
  formValues: Record<string, unknown>
  disabled?: boolean
  readonly?: boolean
  rule?: FieldRule
}

const props = withDefaults(defineProps<Props>(), {
  disabled: false,
  readonly: false,
  rule: undefined,
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: unknown): void
}>()

const isDisabled = computed(() => props.disabled || props.readonly)
const ruleOptions = computed(() => props.rule?.options ?? null)

function update(v: unknown) {
  emit('update:modelValue', v)
}

/** dictCascade：级联父字段值作为 parentCode */
const cascadeParentCode = computed<string | undefined>(() => {
  if (!props.field.dictCascade) return undefined
  const v = props.formValues[props.field.dictCascade.parentField]
  return v == null || v === '' ? undefined : String(v)
})

// ============================================================
// 条件求值（local，与新建产品页的 evalConditionGroup 同构）
// 不引入额外 composable 依赖，保持 SingleFieldRenderer 自包含
// ============================================================
function evalConditionGroup(
  g: ConditionGroup | undefined,
  formValues: Record<string, unknown>,
): boolean {
  if (!g) return true
  const results = g.conditions.map((c) => {
    if ('logic' in c && (c as ConditionGroup).conditions) {
      return evalConditionGroup(c as ConditionGroup, formValues)
    }
    const cond = c as Condition
    const v = formValues[cond.field]
    switch (cond.op) {
      case 'eq':
        return String(v ?? '') === String(cond.value ?? '')
      case 'ne':
        return String(v ?? '') !== String(cond.value ?? '')
      case 'in':
        return Array.isArray(cond.value) && cond.value.map(String).includes(String(v ?? ''))
      case 'notIn':
        return Array.isArray(cond.value) && !cond.value.map(String).includes(String(v ?? ''))
      case 'truthy':
        return !!v && v !== 'FALSE' && v !== 'false'
      case 'falsy':
        return !v || v === 'FALSE' || v === 'false'
      case 'gt':
        return Number(v ?? 0) > Number(cond.value ?? 0)
      case 'lt':
        return Number(v ?? 0) < Number(cond.value ?? 0)
      case 'contains':
        return String(v ?? '').includes(String(cond.value ?? ''))
      default:
        return true
    }
  })
  return g.logic === 'OR' ? results.some(Boolean) : results.every(Boolean)
}

/**
 * conditionalDict：按条件选择 dictCode（命中第一个匹配的条件）
 * - 条件命中 → 用命中项的 dictCode
 * - 都不命中 → fallback 到 field.dictCode
 */
const effectiveDictCode = computed<string | undefined>(() => {
  const condDicts = props.field.conditionalDict
  if (condDicts && condDicts.length > 0) {
    for (const cd of condDicts) {
      if (evalConditionGroup(cd.when, props.formValues)) {
        return cd.dictCode
      }
    }
  }
  return props.field.dictCode
})

const asString = computed<string>(() => {
  const v = props.modelValue
  return v == null ? '' : String(v)
})

const asStringArray = computed<string[]>(() => {
  const v = props.modelValue
  return Array.isArray(v) ? (v as string[]) : []
})

const asBoolFlag = computed<'TRUE' | 'FALSE'>(() => {
  return props.modelValue === 'TRUE' ? 'TRUE' : 'FALSE'
})

const asRecordArray = computed<Record<string, unknown>[]>(() => {
  const v = props.modelValue
  return Array.isArray(v) ? (v as Record<string, unknown>[]) : []
})

/* ============================================================
 * 新增：金额字段币种联动
 * 三层 fallback：field.currencyFieldKey → suitCurrency → currencyCode/currency
 * 都取不到 → 返回 null，AmountInput 不显示图标（老表单兼容）
 * ============================================================ */
const currencyCode = computed<string | null>(() => {
  // ① Schema 显式声明
  const explicitKey = props.field.currencyFieldKey
  if (explicitKey) {
    const v = props.formValues[explicitKey]
    if (v != null && v !== '') return String(v)
  }
  // ② 约定字段名 fallback（可选）
  const fallbacks = ['suitCurrency', 'currencyCode', 'currency'] as const
  for (const k of fallbacks) {
    const v = props.formValues[k]
    if (v != null && v !== '') return String(v)
  }
  return null
})

/** amount 字段最终传给 AmountInput 的 suffix：
 *  - 无币种字段 → 保留原 suffix（默认 '元'），保持向后兼容
 *  - 有币种字段 → 图标接管；suffix='元' 不显示；其他 suffix（如'万元'）保留
 */
const amountSuffix = computed<string | undefined>(() => {
  const raw = props.field.suffix
  const hasCurrency = !!currencyCode.value
  if (!hasCurrency) return raw ?? '元'
  if (raw && raw !== '元') return raw
  return undefined
})
</script>

<template>
  <!-- text -->
  <TextInput v-if="field.type === 'text'" :model-value="asString"
    :max-length="field.rules?.find((r) => r.maxLength)?.maxLength" :placeholder="field.placeholder"
    :disabled="isDisabled" @update:model-value="update" />

  <!-- textarea -->
  <TextareaInput v-else-if="field.type === 'textarea'" :model-value="asString"
    :max-length="field.rules?.find((r) => r.maxLength)?.maxLength" :rows="4" :placeholder="field.placeholder"
    :disabled="isDisabled" @update:model-value="update" />

  <!-- amount（币种图标联动） -->
  <template v-else-if="field.type === 'amount'">
    <div class="au-amount-field">
      <AmountInput :model-value="asString" :precision="field.precision ?? 2" :placeholder="field.placeholder"
        :currency="currencyCode" :suffix="amountSuffix" :disabled="isDisabled" @update:model-value="update" />
      <div v-if="asString && !isDisabled" class="au-amount-field__upper">
        {{ toChineseAmount(asString) }}
      </div>
    </div>
  </template>

  <!-- rate -->
  <RateInput v-else-if="field.type === 'rate'" :model-value="asString" :precision="field.precision ?? 4"
    :suffix="field.suffix ?? '%'" :placeholder="field.placeholder" :disabled="isDisabled"
    @update:model-value="update" />

  <!-- percent -->
  <PercentInput v-else-if="field.type === 'percent'" :model-value="asString" :precision="field.precision ?? 2"
    :suffix="field.suffix ?? '%'" :placeholder="field.placeholder" :disabled="isDisabled"
    @update:model-value="update" />

  <!-- integer -->
  <IntegerInput v-else-if="field.type === 'integer'" :model-value="asString" :suffix="field.suffix"
    :placeholder="field.placeholder" :disabled="isDisabled" @update:model-value="update" />

  <!-- date -->
  <DatePicker v-else-if="field.type === 'date'" :model-value="asString" :disabled="isDisabled"
    @update:model-value="update" />

  <!-- datetime -->
  <DateTimePicker v-else-if="field.type === 'datetime'" :model-value="asString" :disabled="isDisabled"
    :placeholder="field.placeholder" @update:model-value="update" />

  <!-- select -->
  <DictSelect v-else-if="field.type === 'select'" :model-value="asString" :dict-code="effectiveDictCode || ''"
    :parent-code="cascadeParentCode" :options="ruleOptions" :placeholder="field.placeholder" :disabled="isDisabled"
    @update:model-value="update" />

  <!-- multiSelect -->
  <MultiSelect v-else-if="field.type === 'multiSelect'" :model-value="asStringArray"
    :dict-code="effectiveDictCode || ''" :placeholder="field.placeholder" :disabled="isDisabled"
    @update:model-value="update" />

  <!-- radio -->
  <RadioGroup v-else-if="field.type === 'radio'" :model-value="asString" :dict-code="effectiveDictCode || ''"
    direction="horizontal" :disabled="isDisabled" @update:model-value="update" />

  <!-- switch -->
  <SwitchInput v-else-if="field.type === 'switch'" :model-value="asBoolFlag" :disabled="isDisabled"
    @update:model-value="update" />

  <!-- readonly -->
  <ReadonlyField v-else-if="field.type === 'readonly'" :model-value="modelValue as string | number | null"
    :format="field.format" :dict-code="field.dictCode" />

  <!-- array -->
  <ArrayField v-else-if="field.type === 'array'" :model-value="asRecordArray" :items="field.items ?? []"
    :row-key="field.rowKey ?? 'id'" :min-items="field.minItems ?? 0" :max-items="field.maxItems ?? 100"
    :disabled="isDisabled" @update:model-value="update" />

  <!-- file -->
  <FileUpload v-else-if="field.type === 'file'" :model-value="asString" :accept="field.accept"
    :max-size-mb="field.maxSizeMB ?? 10" :multiple="field.multiple ?? false" :disabled="isDisabled"
    @update:model-value="update" />

  <!-- image -->
  <ImageUpload v-else-if="field.type === 'image'" :model-value="asString" :accept="field.accept"
    :max-size-mb="field.maxSizeMB ?? 5" :previewable="field.previewable ?? true" :disabled="isDisabled"
    @update:model-value="update" />

  <!-- richtext（降级 textarea） -->
  <RichTextArea v-else-if="field.type === 'richtext'" :model-value="asString"
    :max-length="field.rules?.find((r) => r.maxLength)?.maxLength" :rows="6" :placeholder="field.placeholder"
    :disabled="isDisabled" :enable-markdown-toolbar="!isDisabled" @update:model-value="update" />

  <!-- fallback -->
  <span v-else class="au-renderer-unsupported">不支持的类型：{{ field.type }}</span>
</template>

<style scoped>
.au-renderer-unsupported {
  font-size: 12px;
  color: #dc2626;
}

/* 金额字段：只保留中文大写行；右侧单位由 AmountInput 的币种徽章接管 */
.au-amount-field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.au-amount-field__upper {
  font-size: 11px;
  line-height: 1.5;
  color: var(--text-tertiary, #8a8699);
  padding-left: 2px;
  font-variant-numeric: tabular-nums;
}
</style>
