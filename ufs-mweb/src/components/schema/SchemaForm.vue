<script setup lang="ts">
// [v2.5.4] Schema 驱动表单 · 布局重构 + 模板填充标记
//   ① 按类型分组排序：normal（下拉/文本/日期…）→ compact（switch/radio）→ wide（textarea/array/file/image）
//   ② 每组内 3 列排，最后一行只剩 1 个时该字段 span=3（避免单格悬空）
//   ③ switch 加 cell 边框背景；radio 不加（视觉更轻）
//   ④ textarea/richtext/array/file/image 强制 span=3（独占行）
//   ⑤ templateMark === 'prefill' → 标签红；'default' → 标签紫
import { computed, reactive, watch } from 'vue'
import type {
  ProductFieldConfig,
  StepConfig,
  VisibleOnMode,
} from '@/modules/product-center/types/feature-config'
import SchemaField from './SchemaField.vue'
import type { FieldRule } from '@/modules/product-center/types/v2'

interface FeatureSetConfig {
  setCode: 'biz' | 'issuer' | 'compliance' | 'deposit'
  setName: string
  fields: ProductFieldConfig[]
}

interface Props {
  steps?: StepConfig[]
  featureSets?: FeatureSetConfig[]
  modelValue: Record<string, unknown>
  mode: VisibleOnMode
  disabled?: boolean
  errors?: Record<string, string>
  showFieldGroupTabs?: boolean
  rulesByCode?: Record<string, FieldRule>
}

const props = withDefaults(defineProps<Props>(), {
  steps: () => [],
  featureSets: () => [],
  disabled: false,
  errors: () => ({}),
  showFieldGroupTabs: false,
  rulesByCode: () => ({}),
})

const emit = defineEmits<{
  (e: 'update:modelValue', v: Record<string, unknown>): void
  (e: 'change', key: string, value: unknown): void
  (e: 'field-clear', key: string): void
}>()

/* ==================== 分组逻辑 ==================== */

const activeGroup = reactive<{ key: string }>({ key: '' })

const stepGroups = computed(() => {
  if (!props.steps || props.steps.length === 0) return []
  return props.steps.map((step) => {
    const fields: ProductFieldConfig[] = []
    for (const fs of props.featureSets) {
      for (const f of fs.fields) {
        if (f.group === step.key) fields.push(f)
      }
    }
    return { step, fields }
  })
})

const setGroups = computed(() => {
  if (!props.featureSets || props.featureSets.length === 0) return []
  return props.featureSets.filter((s) => s.fields.length > 0)
})

const fieldGroups = computed(() => {
  const map = new Map<string, { key: string; label: string; fields: ProductFieldConfig[] }>()
  const sources = props.featureSets.flatMap((s) => s.fields)
  for (const f of sources) {
    const g = f.fieldGroup || 'default'
    if (!map.has(g)) map.set(g, { key: g, label: g, fields: [] })
    map.get(g)!.fields.push(f)
  }
  return Array.from(map.values()).sort((a, b) => a.key.localeCompare(b.key))
})

watch(
  fieldGroups,
  (groups) => {
    if (groups.length > 0 && !groups.some((g) => g.key === activeGroup.key)) {
      activeGroup.key = groups[0]!.key
    }
  },
  { immediate: true },
)

/* ==================== 布局核心 ==================== */

const WIDE_TYPES = new Set(['textarea', 'richtext', 'array', 'file', 'image'])
const COMPACT_TYPES = new Set(['switch', 'radio'])

function applyGroupLayout(fields: ProductFieldConfig[]): ProductFieldConfig[] {
  const n = fields.length
  const remain = n % 3
  return fields.map((f, i) => {
    const isLast = i === n - 1
    if (isLast && remain === 1 && n > 1) {
      return { ...f, span: 3 as const }
    }
    return { ...f, span: (f.span ?? 1) as 1 | 2 | 3 }
  })
}

function prepareFields(fields: ProductFieldConfig[]): ProductFieldConfig[] {
  const normal: ProductFieldConfig[] = []
  const compact: ProductFieldConfig[] = []
  const wide: ProductFieldConfig[] = []

  for (const f of fields) {
    if (WIDE_TYPES.has(f.type)) wide.push(f)
    else if (COMPACT_TYPES.has(f.type)) compact.push(f)
    else normal.push(f)
  }

  const result: ProductFieldConfig[] = []
  result.push(...applyGroupLayout(normal))
  result.push(...applyGroupLayout(compact))
  for (const f of wide) result.push({ ...f, span: 3 as const })
  return result
}

/** cell class 计算（含模板标记） */
function cellClass(f: ProductFieldConfig): (string | false)[] {
  const anyF = f as any
  return [
    'au-schema-field-cell',
    `au-schema-field-cell--${f.type}`,
    `au-schema-field-cell--span-${f.span ?? 1}`,
    anyF.templateMark === 'prefill' && 'is-template-prefill',
    anyF.templateMark === 'default' && 'is-template-default',
  ]
}

/* ==================== 交互 ==================== */

function updateField(key: string, value: unknown) {
  const next = { ...props.modelValue, [key]: value }
  emit('update:modelValue', next)
  emit('change', key, value)
}

function clearField(key: string) {
  const next = { ...props.modelValue, [key]: '' }
  emit('update:modelValue', next)
  emit('field-clear', key)
}
</script>

<template>
  <div class="au-schema-form">
    <!-- 模式 1：fieldGroup Tab（用 g 作用域） -->
    <template v-if="showFieldGroupTabs && fieldGroups.length > 0">
      <nav class="au-schema-form__tabs">
        <button v-for="g in fieldGroups" :key="g.key" class="au-schema-form__tab"
          :class="{ active: activeGroup.key === g.key }" type="button" @click="activeGroup.key = g.key">
          {{ g.label }}
        </button>
      </nav>
      <div v-for="g in fieldGroups" v-show="activeGroup.key === g.key" :key="`pane-${g.key}`"
        class="au-schema-form__grid">
        <div v-for="f in prepareFields(g.fields)" :key="f.key" :class="cellClass(f)">
          <SchemaField :field="f" :model-value="modelValue[f.key]" :form-values="modelValue" :mode="mode"
            :error="errors[f.key]" :rule="rulesByCode[f.key]" :parent-disabled="disabled"
            @update:model-value="(v) => updateField(f.key, v)" @clear="clearField" />
        </div>
      </div>
    </template>

    <!-- 模式 2：steps（用 g 作用域；g 是 { step, fields }） -->
    <template v-else-if="stepGroups.length > 0">
      <div v-for="g in stepGroups" :key="g.step.key" class="au-schema-form__section">
        <h3 class="au-schema-form__section-title">
          {{ g.step.title }}
          <small v-if="g.step.description" class="au-schema-form__section-desc">
            {{ g.step.description }}
          </small>
        </h3>
        <div class="au-schema-form__grid">
          <div v-for="f in prepareFields(g.fields)" :key="f.key" :class="cellClass(f)">
            <SchemaField :field="f" :model-value="modelValue[f.key]" :form-values="modelValue" :mode="mode"
              :error="errors[f.key]" :rule="rulesByCode[f.key]" :parent-disabled="disabled"
              @update:model-value="(v) => updateField(f.key, v)" @clear="clearField" />
          </div>
        </div>
      </div>
    </template>

    <!-- 模式 3：featureSets（用 s 作用域；s 是 { setCode, setName, fields }） -->
    <template v-else-if="setGroups.length > 0">
      <div v-for="s in setGroups" :key="s.setCode" class="au-schema-form__section">
        <h3 class="au-schema-form__section-title">{{ s.setName }}</h3>
        <div class="au-schema-form__grid">
          <div v-for="f in prepareFields(s.fields)" :key="f.key" :class="cellClass(f)">
            <SchemaField :field="f" :model-value="modelValue[f.key]" :form-values="modelValue" :mode="mode"
              :error="errors[f.key]" :rule="rulesByCode[f.key]" :parent-disabled="disabled"
              @update:model-value="(v) => updateField(f.key, v)" @clear="clearField" />
          </div>
        </div>
      </div>
    </template>

    <div v-else class="au-schema-form__empty">
      没有可渲染的字段（请检查 steps / featureSets 是否传入）
    </div>
  </div>
</template>

<style scoped>
.au-schema-form {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* ==================== Tab ==================== */
.au-schema-form__tabs {
  display: flex;
  gap: 2px;
  padding: 3px;
  background: rgba(107, 63, 191, 0.04);
  border-radius: 9px;
  flex-wrap: wrap;
}

.au-schema-form__tab {
  padding: 6px 14px;
  border-radius: 7px;
  font-size: 11.5px;
  font-weight: 500;
  color: var(--text-secondary, #5a5a7a);
  background: none;
  border: 1px solid transparent;
  cursor: pointer;
  transition: all 0.2s;
  font-family: inherit;
}

.au-schema-form__tab:hover {
  color: var(--primary, #6c5ce7);
}

.au-schema-form__tab.active {
  background: var(--bg-panel, #fff);
  color: var(--primary, #6c5ce7);
  font-weight: 600;
  border-color: var(--border-strong, #d5cfe3);
}

/* ==================== Section ==================== */
.au-schema-form__section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.au-schema-form__section-title {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin: 0;
  padding-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
}

.au-schema-form__section-desc {
  font-size: 11px;
  font-weight: 400;
  color: var(--text-tertiary, #8a8699);
}

/* ==================== Grid + Cell ==================== */
.au-schema-form__grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px 20px;
}

.au-schema-field-cell {
  min-width: 0;
}

.au-schema-field-cell--span-2 {
  grid-column: span 2;
}

.au-schema-field-cell--span-3 {
  grid-column: span 3;
}

/* switch 加视觉边框；radio 不加 */
.au-schema-field-cell--switch {
  padding: 10px 14px;
  background: var(--bg-subtle, rgba(124, 92, 220, 0.025));
  border: 1px solid var(--border, rgba(124, 92, 220, 0.1));
  border-radius: 8px;
}

/* ==================== 模板填充视觉标记 ==================== */
/* 使用预填值 → 标签红 */
.au-schema-field-cell.is-template-prefill :deep(label) {
  color: #dc2626 !important;
}

/* 使用默认值 → 标签紫 */
.au-schema-field-cell.is-template-default :deep(label) {
  color: #5b21b6 !important;
}

/* ==================== 响应式 ==================== */
@media (max-width: 900px) {
  .au-schema-form__grid {
    grid-template-columns: 1fr;
  }

  .au-schema-field-cell--span-2,
  .au-schema-field-cell--span-3 {
    grid-column: span 1;
  }
}

.au-schema-form__empty {
  padding: 48px 16px;
  text-align: center;
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-radius: var(--radius-input, 7px);
}
</style>
