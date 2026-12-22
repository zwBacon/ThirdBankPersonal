<script setup lang="ts">
// [重写 v2.5.0] 产品模板 · 属性清单（下拉选字段 + 详情回显 + 添加为列表）
// 契约：GET /v2/product-template-fields?productType&templateId&stage
//  ① 顶部下拉选择字段（自建下拉，始终朝下，排除已添加字段）
//  ② 详情只读回显：字段编码/名称/是否通用/是否必填/数据类型/默认值来源
//  ③ defaultValueSource=SYSTEM → 默认值、预填值不可编辑；其余可编辑
//  ④ 默认值、预填值并排一行；至少填一个才可「添加到列表」
//  ⑤ 列表数据通过 v-model:items 回传父组件，支持删除
//  ⑥ 按 dataType 映射自定义控件：
//     NUMBER→AmountInput / TEXT→TextareaInput / STRING→TextInput
//     BOOL→SwitchInput / MULTI_ENUM→MultiSelect / ENUM→DictSelect
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import StatusTag from '@/components/aurum/StatusTag.vue'
import DictSelect from '@/components/DictSelect.vue'
import AmountInput from '@/components/AmountInput.vue'
import TextInput from '@/components/form/TextInput.vue'
import TextareaInput from '@/components/form/TextareaInput.vue'
import SwitchInput from '@/components/form/SwitchInput.vue'
import MultiSelect from '@/components/form/MultiSelect.vue'
import { useDict, preloadDicts, labelOfByDict } from '@/composables/useDict'
import { v2Api } from '@/modules/product-center/api/v2'
import type { AppError } from '@/types/api'
import type { TemplateField, TemplateFieldResp } from '@/modules/product-center/types/v2'

export interface TemplateFieldItem {
  fieldCode: string
  fieldName: string
  dataType: string
  common: boolean
  required: boolean
  defaultValueSource: string
  /** 后端补充：ENUM / MULTI_ENUM 的字典编码 */
  dictCode?: string
  defaultValue: unknown
  prefillValue: unknown
}

interface Props {
  productType: string
  templateId?: string
  stage?: string
  /** 清单结构不可编辑（字段定义只读），值编辑由 defaultValueSource 决定 */
  editable?: boolean
  /** 已添加字段列表（v-model:items） */
  items?: TemplateFieldItem[]
}

const props = withDefaults(defineProps<Props>(), {
  templateId: undefined,
  stage: undefined,
  editable: false,
  items: () => [],
})

const emit = defineEmits<{
  (e: 'update:items', v: TemplateFieldItem[]): void
}>()

const sourceDict = useDict('DEFAULT_VALUE_SOURCE')

/* ==================== 数据类型文案 ==================== */
const DATA_TYPE_LABELS: Record<string, string> = {
  NUMBER: '数字（NUMBER）',
  TEXT: '长文本（TEXT）',
  STRING: '文本（STRING）',
  BOOL: '布尔（BOOL）',
  MULTI_ENUM: '多选枚举（MULTI_ENUM）',
  ENUM: '单选枚举（ENUM）',
}
function dataTypeLabel(t?: string): string {
  if (!t) return '—'
  return DATA_TYPE_LABELS[t] ?? t
}

/* ==================== 清单加载 ==================== */
const data = ref<TemplateFieldResp | null>(null)
const loading = ref(false)
const error = ref<AppError | null>(null)

const groups = computed<Array<{ key: string; label: string; fields: TemplateField[] }>>(() => {
  const d = data.value
  if (!d) return []
  if (d.groups?.length) return d.groups
  if (d.commonFields?.length || d.featureFields?.length) {
    return [
      { key: 'COMMON', label: '通用字段', fields: d.commonFields ?? [] },
      { key: 'FEATURE', label: '特性字段', fields: d.featureFields ?? [] },
    ].filter((g) => g.fields.length)
  }
  const all = d.fields ?? []
  return [
    { key: 'COMMON', label: '通用字段', fields: all.filter((f) => f.common) },
    { key: 'FEATURE', label: '特性字段', fields: all.filter((f) => !f.common) },
  ].filter((g) => g.fields.length)
})

const flatFields = computed<TemplateField[]>(() => groups.value.flatMap((g) => g.fields))
const summary = computed(() => data.value?.summary ?? null)

const addedCodes = computed(() => new Set(props.items.map((i) => i.fieldCode)))

/** 可选项：排除已添加字段 */
const selectableGroups = computed(() =>
  groups.value
    .map((g) => ({
      ...g,
      fields: g.fields.filter((f) => !addedCodes.value.has(f.fieldCode)),
    }))
    .filter((g) => g.fields.length),
)

function dictCodeOfField(f: TemplateField): string | undefined {
  return (f as TemplateField & { dictCode?: string }).dictCode
}
function fieldDefaultOf(f: TemplateField): unknown {
  return (f as TemplateField & { defaultValue?: unknown }).defaultValue
}

/* 清单加载后，enrich 已有 items 的元信息（兼容历史只存了值的格式） */
watch(flatFields, (list) => {
  if (!list.length || !props.items.length) return
  const map = new Map(list.map((f) => [f.fieldCode, f]))
  let changed = false
  const next = props.items.map((it) => {
    const src = map.get(it.fieldCode)
    if (!src) return it
    if (it.fieldName && it.dataType && it.defaultValueSource) return it
    changed = true
    return {
      ...it,
      fieldName: it.fieldName || src.fieldName,
      dataType: it.dataType || src.dataType,
      common: it.common ?? src.common,
      required: it.required ?? src.required,
      defaultValueSource: it.defaultValueSource || src.defaultValueSource,
      dictCode: it.dictCode || dictCodeOfField(src),
    } as TemplateFieldItem
  })
  if (changed) emit('update:items', next)
})

/**
 * 预加载 items 中所有 ENUM / MULTI_ENUM 字段的字典。
 * 用 dictCode 排序后 join 做变化检测：集合不变不重复请求。
 */
watch(
  () =>
    props.items
      .filter(
        (it) =>
          (it.dataType === 'ENUM' || it.dataType === 'MULTI_ENUM') && it.dictCode,
      )
      .map((it) => it.dictCode!)
      .sort()
      .join('|'),
  (key) => {
    if (!key) return
    preloadDicts(key.split('|'))
  },
  { immediate: true },
)

/* ==================== 自建下拉（始终朝下） ==================== */
const open = ref(false)
const triggerRef = ref<HTMLElement | null>(null)
const panelRef = ref<HTMLElement | null>(null)
const panelStyle = ref<Record<string, string>>({})

const editingCode = ref('')
const editingField = computed<TemplateField | null>(
  () => flatFields.value.find((f) => f.fieldCode === editingCode.value) ?? null,
)
const triggerLabel = computed(() => {
  const f = editingField.value
  return f ? `${f.fieldCode} - ${f.fieldName}` : ''
})


function updatePanelPosition() {
  const el = triggerRef.value
  if (!el) return
  const r = el.getBoundingClientRect()
  panelStyle.value = {
    left: `${r.left}px`,
    top: `${r.bottom + 6}px`, // 始终朝下
    width: `${r.width}px`,
    maxHeight: `${Math.max(160, Math.min(320, window.innerHeight - r.bottom - 24))}px`,
  }
}

function openPanel() {
  if (!selectableGroups.value.length) return
  open.value = true
  nextTick(() => {
    updatePanelPosition()
    panelRef.value
      ?.querySelector<HTMLElement>('.tfl-panel__opt.is-selected')
      ?.scrollIntoView({ block: 'nearest' })
  })
  document.addEventListener('mousedown', onDocMouseDown, true)
  window.addEventListener('scroll', updatePanelPosition, true)
  window.addEventListener('resize', updatePanelPosition)
}

function closePanel() {
  open.value = false
  document.removeEventListener('mousedown', onDocMouseDown, true)
  window.removeEventListener('scroll', updatePanelPosition, true)
  window.removeEventListener('resize', updatePanelPosition)
}

function togglePanel() {
  open.value ? closePanel() : openPanel()
}

function onDocMouseDown(e: MouseEvent) {
  const t = e.target as Node
  if (triggerRef.value?.contains(t)) return
  if (panelRef.value?.contains(t)) return
  closePanel()
}

function chooseField(f: TemplateField) {
  editingCode.value = f.fieldCode
  closePanel()
}

/* ==================== 编辑草稿 ==================== */
const defaultDraft = ref<unknown>(undefined)
const prefillDraft = ref<unknown>(undefined)

function setDefaultDraft(v: unknown) {
  defaultDraft.value = v
}
function setPrefillDraft(v: unknown) {
  prefillDraft.value = v
}

watch(editingCode, () => {
  defaultDraft.value = undefined
  prefillDraft.value = undefined
})

const isSystemSource = computed(() => editingField.value?.defaultValueSource === 'SYSTEM')
const canEditValue = computed(() => !!editingField.value && !isSystemSource.value)

const editingDictCode = computed(() => {
  const f = editingField.value
  return f ? dictCodeOfField(f) ?? '' : ''
})

function isEmptyValue(v: unknown, dataType: string): boolean {
  if (dataType === 'BOOL') return false // BOOL 总有值
  if (Array.isArray(v)) return v.length === 0
  return v === undefined || v === null || v === ''
}

const canAdd = computed(() => {
  const f = editingField.value
  if (!f) return false
  if (addedCodes.value.has(f.fieldCode)) return false
  const dt = f.dataType
  const dv = isSystemSource.value ? undefined : defaultDraft.value
  const pv = isSystemSource.value ? undefined : prefillDraft.value
  return !isEmptyValue(dv, dt) || !isEmptyValue(pv, dt)
})

function normalizeValue(v: unknown, dataType: string): unknown {
  if (v === undefined || v === null || v === '') return undefined
  if (dataType === 'MULTI_ENUM') {
    return Array.isArray(v) ? v.join(',') : String(v)
  }
  if (dataType === 'BOOL') {
    return String(v) === 'TRUE' || String(v) === 'true' ? 'TRUE' : 'FALSE'
  }
  return v
}

function addItem() {
  const f = editingField.value
  if (!f || !canAdd.value) return
  const dv = isSystemSource.value
    ? defaultDraft.value ?? fieldDefaultOf(f)
    : defaultDraft.value
  const pv = prefillDraft.value
  const item: TemplateFieldItem = {
    fieldCode: f.fieldCode,
    fieldName: f.fieldName,
    dataType: f.dataType,
    common: f.common,
    required: f.required,
    defaultValueSource: f.defaultValueSource,
    dictCode: dictCodeOfField(f),
    defaultValue: normalizeValue(dv, f.dataType),
    prefillValue: normalizeValue(pv, f.dataType),
  }
  emit('update:items', [...props.items, item])
  // 清空编辑区，自动选中下一个可用字段
  defaultDraft.value = undefined
  prefillDraft.value = undefined
  editingCode.value = ''
  nextTick(() => {
    const first = selectableGroups.value[0]?.fields[0]
    if (first) editingCode.value = first.fieldCode
  })
}

function removeItem(code: string) {
  emit(
    'update:items',
    props.items.filter((i) => i.fieldCode !== code),
  )
  if (!editingCode.value) {
    nextTick(() => {
      const first = selectableGroups.value[0]?.fields[0]
      if (first) editingCode.value = first.fieldCode
    })
  }
}

/* ==================== 值转换（控件适配） ==================== */
function toStr(v: unknown): string {
  return v === null || v === undefined ? '' : String(v)
}
function toBool(v: unknown): 'TRUE' | 'FALSE' {
  return String(v) === 'TRUE' || String(v) === 'true' ? 'TRUE' : 'FALSE'
}
function toArr(v: unknown): string[] {
  if (Array.isArray(v)) return v.map(String)
  const s = toStr(v).trim()
  if (!s) return []
  return s
    .replace(/^\[|\]$/g, '')
    .split(/[,，]/)                        // ✅ 英文 / 中文逗号都切
    .map((x) => x.trim().replace(/^"|"$/g, ''))
    .filter(Boolean)
}

function displayValue(
  v: unknown,
  dataType: string,
  dictCode?: string,
): string {
  if (v === undefined || v === null || v === '') return '—'
  if (dataType === 'BOOL') return String(v) === 'TRUE' ? '是' : '否'

  if (dataType === 'MULTI_ENUM') {
    const arr = toArr(v)
    if (!arr.length) return '—'
    // ✅ code → label；字典未加载时回退 code，加载完自动刷新
    return arr.map((code) => labelOfByDict(dictCode, code)).join(',')
  }

  if (dataType === 'ENUM') {
    // ✅ 单值 code → label
    return labelOfByDict(dictCode, String(v))
  }

  return String(v)
}

/* ==================== 加载清单 ==================== */
async function load() {
  if (!props.productType) {
    data.value = null
    return
  }
  loading.value = true
  error.value = null
  try {
    const res = await v2Api.templateFields({
      productType: props.productType,
      templateId: props.templateId,
      stage: props.stage,
    })
    data.value = res.data ?? null
    nextTick(() => {
      if (!editingCode.value) {
        const first = selectableGroups.value[0]?.fields[0]
        if (first) editingCode.value = first.fieldCode
      }
    })
  } catch (e) {
    error.value = e as AppError
    data.value = null
    console.warn('[TemplateFieldList] 加载属性清单失败', e)
  } finally {
    loading.value = false
  }
}

watch(() => [props.productType, props.templateId, props.stage], load, { immediate: true })

onBeforeUnmount(() => {
  document.removeEventListener('mousedown', onDocMouseDown, true)
  window.removeEventListener('scroll', updatePanelPosition, true)
  window.removeEventListener('resize', updatePanelPosition)
})
</script>

<template>
  <section class="tfl">
    <header class="tfl__header">
      <div class="tfl__title-wrap">
        <h4 class="tfl__title">属性清单</h4>
        <StatusTag :theme="canEditValue ? 'info' : 'default'">
          {{ canEditValue ? '默认值 / 预填值可编辑' : '只读' }}
        </StatusTag>
      </div>
      <div class="tfl__summary">
        <span v-if="summary">
          通用 {{ summary.commonCount }} · 特性 {{ summary.featureCount }} · 合计 {{ summary.total }}
        </span>
        <span v-if="loading" class="tfl__muted">加载中…</span>
      </div>
    </header>

    <p v-if="error" class="tfl__muted">属性清单加载失败：{{ error.message || '未知错误' }}</p>

    <!-- 编辑区 -->
    <div class="tfl__edit">
      <div class="tfl__picker">
        <label class="tfl__picker-label">选择字段</label>
        <div ref="triggerRef" class="tfl__trigger" :class="{ 'is-open': open, 'is-disabled': !selectableGroups.length }"
          role="combobox" :aria-expanded="open" tabindex="0" @click="togglePanel" @keydown.enter.prevent="togglePanel"
          @keydown.space.prevent="togglePanel" @keydown.esc="closePanel">
          <span class="tfl__trigger-text" :class="{ 'is-placeholder': !triggerLabel }">
            {{ triggerLabel || (selectableGroups.length ? '请选择字段' : '所有字段已添加') }}
          </span>
          <span class="tfl__trigger-arrow" aria-hidden="true"><i /></span>
        </div>
      </div>

      <!-- 详情 + 值编辑 -->
      <div v-if="editingField" class="tfl__detail">
        <div class="tfl__meta">
          <div class="tfl__meta-item">
            <span class="tfl__meta-label">字段编码</span>
            <span class="tfl__meta-value tfl__mono">{{ editingField.fieldCode }}</span>
          </div>
          <div class="tfl__meta-item">
            <span class="tfl__meta-label">字段名称</span>
            <span class="tfl__meta-value">{{ editingField.fieldName }}</span>
          </div>
          <div class="tfl__meta-item">
            <span class="tfl__meta-label">是否通用</span>
            <span class="tfl__meta-value">{{ editingField.common ? '是' : '否' }}</span>
          </div>
          <div class="tfl__meta-item">
            <span class="tfl__meta-label">是否必填</span>
            <span class="tfl__meta-value">{{ editingField.required ? '是' : '否' }}</span>
          </div>
          <div class="tfl__meta-item">
            <span class="tfl__meta-label">数据类型</span>
            <span class="tfl__meta-value">{{ dataTypeLabel(editingField.dataType) }}</span>
          </div>
          <div class="tfl__meta-item">
            <span class="tfl__meta-label">默认值来源</span>
            <span class="tfl__meta-value">
              {{ sourceDict.labelOf(editingField.defaultValueSource) || editingField.defaultValueSource || '—' }}
            </span>
          </div>
        </div>

        <p v-if="isSystemSource" class="tfl__lock-hint">系统来源字段，默认值与预填值均不可编辑</p>

        <div class="tfl__value-row">
          <div class="tfl__value-cell">
            <label class="tfl__value-label">默认值</label>
            <div class="tfl__value-control">
              <SwitchInput v-if="editingField.dataType === 'BOOL'" :model-value="toBool(defaultDraft)"
                :disabled="!canEditValue" @update:model-value="setDefaultDraft" />
              <MultiSelect v-else-if="editingField.dataType === 'MULTI_ENUM'" :model-value="toArr(defaultDraft)"
                :dict-code="editingDictCode" :disabled="!canEditValue" @update:model-value="setDefaultDraft" />
              <DictSelect v-else-if="editingField.dataType === 'ENUM'" :model-value="toStr(defaultDraft)"
                :dict-code="editingDictCode" placeholder="请选择" :disabled="!canEditValue"
                @update:model-value="setDefaultDraft" />
              <AmountInput v-else-if="editingField.dataType === 'NUMBER'" :model-value="toStr(defaultDraft)"
                :precision="2" placeholder="请输入数字" :disabled="!canEditValue" @update:model-value="setDefaultDraft" />
              <TextareaInput v-else-if="editingField.dataType === 'TEXT'" :model-value="toStr(defaultDraft)" :rows="2"
                placeholder="请输入内容" :disabled="!canEditValue" @update:model-value="setDefaultDraft" />
              <TextInput v-else :model-value="toStr(defaultDraft)" placeholder="请输入内容" :disabled="!canEditValue"
                @update:model-value="setDefaultDraft" />
            </div>
          </div>
          <div class="tfl__value-cell">
            <label class="tfl__value-label">预填值</label>
            <div class="tfl__value-control">
              <SwitchInput v-if="editingField.dataType === 'BOOL'" :model-value="toBool(prefillDraft)"
                :disabled="!canEditValue" @update:model-value="setPrefillDraft" />
              <MultiSelect v-else-if="editingField.dataType === 'MULTI_ENUM'" :model-value="toArr(prefillDraft)"
                :dict-code="editingDictCode" :disabled="!canEditValue" @update:model-value="setPrefillDraft" />
              <DictSelect v-else-if="editingField.dataType === 'ENUM'" :model-value="toStr(prefillDraft)"
                :dict-code="editingDictCode" placeholder="请选择" :disabled="!canEditValue"
                @update:model-value="setPrefillDraft" />
              <AmountInput v-else-if="editingField.dataType === 'NUMBER'" :model-value="toStr(prefillDraft)"
                :precision="2" placeholder="请输入数字" :disabled="!canEditValue" @update:model-value="setPrefillDraft" />
              <TextareaInput v-else-if="editingField.dataType === 'TEXT'" :model-value="toStr(prefillDraft)" :rows="2"
                placeholder="请输入内容" :disabled="!canEditValue" @update:model-value="setPrefillDraft" />
              <TextInput v-else :model-value="toStr(prefillDraft)" placeholder="请输入内容" :disabled="!canEditValue"
                @update:model-value="setPrefillDraft" />
            </div>
          </div>
        </div>

        <div class="tfl__actions">
          <button class="tfl__add-btn" type="button" :disabled="!canAdd" @click="addItem">
            + 添加到列表
          </button>
          <span class="tfl__muted">默认值、预填值至少填一项</span>
        </div>
      </div>

      <p v-else-if="!loading && flatFields.length === 0" class="tfl__muted">请选择产品类型以加载属性清单</p>
      <p v-else-if="!loading && !selectableGroups.length" class="tfl__muted">所有字段均已添加</p>
    </div>

    <!-- 已添加列表 -->
    <div v-if="items.length" class="tfl__list">
      <h5 class="tfl__list-title">已添加字段（{{ items.length }}）</h5>
      <div class="tfl__table-wrap">
        <table class="tfl__table">
          <thead>
            <tr>
              <th>字段编码</th>
              <th>字段名称</th>
              <th>数据类型</th>
              <th>默认值</th>
              <th>预填值</th>
              <th class="tfl__op-col">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="it in items" :key="it.fieldCode">
              <td class="tfl__mono">{{ it.fieldCode }}</td>
              <td>{{ it.fieldName }}</td>
              <td>{{ dataTypeLabel(it.dataType) }}</td>
              <td class="tfl__val">{{ displayValue(it.defaultValue, it.dataType, it.dictCode) }}</td>
              <td class="tfl__val">{{ displayValue(it.prefillValue, it.dataType, it.dictCode) }}</td>
              <td class="tfl__op-col">
                <button class="tfl__del" type="button" @click="removeItem(it.fieldCode)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 下拉面板：Teleport 到 body，始终渲染在触发框下方 -->
    <Teleport to="body">
      <Transition name="tfl-pop">
        <div v-if="open" ref="panelRef" class="tfl-panel" :style="panelStyle" @mousedown.prevent>
          <div v-for="g in selectableGroups" :key="g.key" class="tfl-panel__group">
            <div class="tfl-panel__group-title">{{ g.label }}（{{ g.fields.length }}）</div>
            <ul class="tfl-panel__list">
              <li v-for="f in g.fields" :key="f.fieldCode" class="tfl-panel__opt"
                :class="{ 'is-selected': editingCode === f.fieldCode }" @click="chooseField(f)">
                <span class="tfl-panel__code">{{ f.fieldCode }}</span>
                <span class="tfl-panel__dash">-</span>
                <span class="tfl-panel__name">{{ f.fieldName }}</span>
              </li>
            </ul>
          </div>
        </div>
      </Transition>
    </Teleport>
  </section>
</template>

<style scoped>
.tfl {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.tfl__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.tfl__title-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
}

.tfl__title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
}

.tfl__summary {
  color: var(--text-tertiary);
  font-size: 12px;
}

.tfl__muted {
  color: var(--text-tertiary);
  font-size: 12px;
}

/* 编辑区 */
.tfl__edit {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.tfl__picker {
  display: flex;
  align-items: center;
  gap: 10px;
}

.tfl__picker-label {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary, #5f5b70);
}

.tfl__trigger {
  position: relative;
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
  height: 36px;
  padding: 0 34px 0 12px;
  border: 1px solid var(--border, #eae7f0);
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  cursor: pointer;
  outline: none;
  user-select: none;
  transition: border-color 0.18s, box-shadow 0.18s;
}

.tfl__trigger:hover:not(.is-disabled) {
  border-color: var(--primary, #6c5ce7);
}

.tfl__trigger:focus-visible,
.tfl__trigger.is-open {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.tfl__trigger.is-disabled {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: not-allowed;
}

.tfl__trigger-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  font-size: 13px;
  color: var(--text-primary, #23202e);
}

.tfl__trigger-text.is-placeholder {
  color: var(--text-tertiary, #a5a1b3);
}

.tfl__trigger-arrow {
  position: absolute;
  right: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 10px;
  height: 10px;
  pointer-events: none;
}

.tfl__trigger-arrow i {
  display: block;
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-top: 5px solid var(--text-tertiary, #8a8699);
  transition: transform 0.18s;
}

.tfl__trigger.is-open .tfl__trigger-arrow i {
  transform: rotate(180deg);
}

/* 详情卡片 */
.tfl__detail {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 16px;
  border: 1px solid var(--border, #eae7f0);
  border-radius: 8px;
  background: var(--bg-panel, #fff);
}

.tfl__meta {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px 16px;
}

.tfl__meta-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.tfl__meta-label {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}

.tfl__meta-value {
  font-size: 13px;
  color: var(--text-primary, #23202e);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tfl__mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
}

.tfl__lock-hint {
  margin: 0;
  font-size: 11.5px;
  color: var(--text-tertiary, #8a8699);
}

/* 默认值 / 预填值 并排一行 */
.tfl__value-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  padding-top: 12px;
  border-top: 1px dashed var(--border, #eae7f0);
}

.tfl__value-cell {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.tfl__value-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-secondary, #5f5b70);
}

.tfl__value-control {
  min-width: 0;
}

.tfl__actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.tfl__add-btn {
  height: 32px;
  padding: 0 16px;
  border: 1px dashed var(--primary, #6c5ce7);
  border-radius: 6px;
  background: var(--primary-soft, rgba(108, 92, 231, 0.08));
  color: var(--primary, #6c5ce7);
  font-size: 12.5px;
  font-weight: 600;
  font-family: inherit;
  cursor: pointer;
  transition: background 0.15s;
}

.tfl__add-btn:hover:not(:disabled) {
  background: rgba(108, 92, 231, 0.16);
}

.tfl__add-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* 已添加列表 */
.tfl__list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.tfl__list-title {
  margin: 0;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary, #5f5b70);
}

.tfl__table-wrap {
  overflow-x: auto;
  border: 1px solid var(--border, #eae7f0);
  border-radius: 6px;
  background: var(--bg-panel, #fff);
}

.tfl__table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12.5px;
}

.tfl__table th,
.tfl__table td {
  padding: 8px 12px;
  border-bottom: 1px solid var(--border, #eae7f0);
  text-align: left;
  vertical-align: middle;
}

.tfl__table th {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  color: var(--text-tertiary, #8a8699);
  font-weight: 500;
  font-size: 11.5px;
}

.tfl__table tbody tr:last-child td {
  border-bottom: none;
}

.tfl__val {
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--text-primary, #23202e);
}

.tfl__op-col {
  width: 72px;
  text-align: center;
}

.tfl__del {
  padding: 0 8px;
  font-size: 12px;
  color: #dc2626;
  background: none;
  border: none;
  cursor: pointer;
  font-family: inherit;
}

.tfl__del:hover {
  text-decoration: underline;
}

/* Teleport 下拉面板 */
.tfl-panel {
  position: fixed;
  z-index: 3000;
  padding: 6px;
  overflow-y: auto;
  background: var(--bg-panel, #fff);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.14));
  border-radius: 8px;
  box-shadow: 0 12px 32px rgba(35, 32, 46, 0.12), 0 2px 6px rgba(35, 32, 46, 0.06);
}

.tfl-panel__group+.tfl-panel__group {
  margin-top: 4px;
  padding-top: 4px;
  border-top: 1px dashed var(--border, rgba(124, 92, 220, 0.12));
}

.tfl-panel__group-title {
  padding: 4px 10px;
  font-size: 11px;
  font-weight: 700;
  color: var(--text-tertiary, #8a8699);
  letter-spacing: 0.5px;
}

.tfl-panel__list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.tfl-panel__opt {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 10px;
  border-radius: 5px;
  font-size: 13px;
  color: var(--text-primary, #23202e);
  cursor: pointer;
  transition: background-color 0.14s;
}

.tfl-panel__opt:hover {
  background: rgba(108, 92, 231, 0.08);
}

.tfl-panel__opt.is-selected {
  background: rgba(108, 92, 231, 0.1);
  color: var(--primary, #6c5ce7);
  font-weight: 600;
}

.tfl-panel__code {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11.5px;
  color: var(--text-tertiary, #8a8699);
  flex-shrink: 0;
}

.tfl-panel__dash {
  color: var(--text-tertiary, #b8b2c7);
}

.tfl-panel__name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tfl-pop-enter-active,
.tfl-pop-leave-active {
  transition: opacity 0.14s, transform 0.14s;
  transform-origin: top center;
}

.tfl-pop-enter-from,
.tfl-pop-leave-to {
  opacity: 0;
  transform: translateY(-4px) scale(0.98);
}
</style>
