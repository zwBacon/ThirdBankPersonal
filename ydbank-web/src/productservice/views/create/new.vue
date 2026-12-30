<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { catalogApi, type CatalogVO } from '@/productservice/api/catalog'
import { fieldDefApi, type FieldDefVO } from '@/productservice/api/fielddef'
import { ledgerApi, type ProductFieldVO, type ProductSave, type ProductSubmitResult } from '@/productservice/api/ledger'
import { typeApi, type ProdTypeVO } from '@/productservice/api/type'
import { productStatusText, productStatusType } from '@/productservice/constant/product'
import { dictApi } from '@/configservice/api/dict'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdAmountInput,
  YdDatePicker,
  YdDialog,
  YdRadioGroup,
  YdSelect,
  YdSteps,
  YdTag,
  YdTextarea,
  YdTreeSelect,
  type SelectOption,
  type SelectValue,
  type StepItem,
  type TreeNode,
} from '@/common/components'
import { message } from '@/common/utils/message'

/**
 * 新建产品与续写草稿（《产品中心》11.4、R-023、R-024）。
 * 表单由产品类型字段定义驱动，步骤条按分组跟进填写进度；草稿可反复保存，必填校验仅在提交时执行。
 */
const route = useRoute()
const router = useRouter()

const productId = ref<number | null>(route.query.productId ? Number(route.query.productId) : null)
const prodStatus = ref<string | null>(null)
const locked = computed(() => productId.value !== null && prodStatus.value !== null && prodStatus.value !== 'DRAFT')

const form = reactive({
  prodTypeId: null as SelectValue | null,
  prodCode: '',
  prodName: '',
  catalogId: null as SelectValue | null,
  currency: '',
  remark: '',
  version: undefined as number | undefined,
})

/** 动态字段值：字段编码 → 取值 */
const fieldValues = reactive<Record<string, string>>({})
const prodTypes = ref<ProdTypeVO[]>([])
const catalogs = ref<CatalogVO[]>([])
const activeStep = ref(0)
const savingDraft = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof StandardFormPage> | null>(null)
const submitResult = ref<ProductSubmitResult | null>(null)
const resultVisible = ref(false)

interface FieldGroup {
  key: string
  title: string
  fields: ProductFieldVO[]
}

const fieldGroups = ref<FieldGroup[]>([])

const prodTypeOptions = computed<SelectOption[]>(() =>
  prodTypes.value.map((item) => ({
    label: `${item.prodTypeName}（${item.prodTypeCode}）`,
    value: item.id,
    disabled: item.status !== 'ENABLED' || item.category !== 'DEPOSIT',
  })),
)

function toTreeNodes(list: CatalogVO[]): TreeNode[] {
  return list.map((item) => ({
    label: item.catalogName,
    value: item.id,
    disabled: item.status !== 'ENABLED',
    children: item.children && item.children.length > 0 ? toTreeNodes(item.children) : undefined,
  }))
}

const catalogTree = computed<TreeNode[]>(() => toTreeNodes(catalogs.value))

const formGroups = computed(() => fieldGroups.value.map((group) => ({ key: group.key, title: group.title })))

const steps = computed<StepItem[]>(() =>
  fieldGroups.value.map((group) => ({
    title: group.title,
    description: `${group.fields.filter((field) => (fieldValues[field.fieldCode] ?? '') !== '').length}/${group.fields.length} 项已填`,
    status: group.fields.every((field) => (fieldValues[field.fieldCode] ?? '') !== '') ? 'finish' : 'wait',
  })),
)

const allFields = computed<ProductFieldVO[]>(() => fieldGroups.value.flatMap((group) => group.fields))

const formRules: FormRules = {
  prodTypeId: [{ required: true, message: '请选择产品类型' }],
  prodCode: [{ required: true, message: '请输入产品代码' }],
  prodName: [{ required: true, message: '请输入产品名称' }],
}

/** 按分组归集字段，分组顺序按字段排序号首次出现顺序 */
function groupFields(fields: ProductFieldVO[]): FieldGroup[] {
  const groups: FieldGroup[] = []
  fields
    .slice()
    .sort((left, right) => left.sortNo - right.sortNo)
    .forEach((field) => {
      const name = field.groupName ?? '未分组'
      let group = groups.find((item) => item.title === name)
      if (!group) {
        group = { key: `g${groups.length}`, title: name, fields: [] }
        groups.push(group)
      }
      group.fields.push(field)
    })
  return groups
}

/** 字段定义 → 回显字段 */
function toFieldVO(def: FieldDefVO): ProductFieldVO {
  return {
    fieldCode: def.fieldCode,
    fieldName: def.fieldName,
    dataType: def.dataType,
    stage: def.stage,
    groupName: def.groupName,
    requiredFlag: def.requiredFlag,
    dictTypeCode: def.dictTypeCode,
    validateRule: def.validateRule,
    sortNo: def.sortNo,
    fieldValue: null,
  }
}

/** 字典类型 → 选项 */
const dictOptions = reactive<Record<string, SelectOption[]>>({})

async function loadDictOptions(fields: ProductFieldVO[]) {
  const codes = new Set(
    fields
      .filter((field) => field.dataType === 'DICT' && field.dictTypeCode)
      .map((field) => String(field.dictTypeCode)),
  )
  await Promise.all(
    Array.from(codes).map(async (code) => {
      if (dictOptions[code]) return
      const items = await dictApi.listItems(code)
      dictOptions[code] = items
        .filter((item) => item.enabledFlag === 1)
        .map((item) => ({ label: item.itemLabel, value: item.itemValue }))
    }),
  )
}

/** 下拉与单选回填：控件值为 SelectValue，统一转字符串保存 */
function setFieldValue(fieldCode: string, value: SelectValue | null) {
  fieldValues[fieldCode] = value === null ? '' : String(value)
}

function applyFields(fields: ProductFieldVO[]) {
  fieldGroups.value = groupFields(fields)
  fieldGroups.value.forEach((group) => {
    group.fields.forEach((field) => {
      fieldValues[field.fieldCode] = field.fieldValue ?? ''
    })
  })
  activeStep.value = 0
  loadDictOptions(fields)
}

/** 选择产品类型后快照字段定义版本（R-024） */
async function handleProdTypeChange() {
  if (productId.value !== null || form.prodTypeId === null) return
  Object.keys(fieldValues).forEach((key) => delete fieldValues[key])
  const snapshot = await fieldDefApi.snapshot(Number(form.prodTypeId))
  applyFields(snapshot.fields.filter((field) => field.stage === 'DECLARE').map(toFieldVO))
}

async function loadDraft(id: number) {
  const detail = await ledgerApi.detail(id)
  prodStatus.value = detail.product.prodStatus
  form.prodTypeId = detail.product.prodTypeId
  form.prodCode = detail.product.prodCode
  form.prodName = detail.product.prodName
  form.catalogId = detail.product.catalogId
  form.currency = detail.product.currency ?? ''
  applyFields(detail.groups.flatMap((group) => group.fields))
}

/** 汇总提交载荷：字段值统一以字符串提交 */
function buildPayload(): ProductSave {
  return {
    prodTypeId: productId.value === null && form.prodTypeId !== null ? Number(form.prodTypeId) : undefined,
    prodCode: form.prodCode,
    prodName: form.prodName,
    catalogId: form.catalogId === null ? null : Number(form.catalogId),
    currency: form.currency || undefined,
    remark: form.remark || undefined,
    version: form.version,
    fields: Object.entries(fieldValues).map(([fieldCode, fieldValue]) => ({ fieldCode, fieldValue })),
  }
}

async function saveDraft(showMessage = true): Promise<boolean> {
  savingDraft.value = true
  try {
    const payload = buildPayload()
    if (productId.value === null) {
      productId.value = await ledgerApi.createDraft(payload)
    } else {
      await ledgerApi.updateDraft(productId.value, payload)
    }
    prodStatus.value = 'DRAFT'
    if (showMessage) message.success('草稿已保存')
    return true
  } finally {
    savingDraft.value = false
  }
}

async function handleDraft() {
  if (locked.value) return
  await saveDraft()
}

function validateRequired(): boolean {
  const missing = allFields.value.filter((field) => field.requiredFlag === 1 && (fieldValues[field.fieldCode] ?? '') === '')
  if (missing.length === 0) return true
  const firstGroup = fieldGroups.value.find((group) =>
    group.fields.some((field) => missing.some((item) => item.fieldCode === field.fieldCode)),
  )
  activeStep.value = firstGroup ? fieldGroups.value.indexOf(firstGroup) : 0
  message.error(`以下必填字段未填写：${missing.map((field) => field.fieldName).join('、')}`)
  return false
}

async function handleSubmit() {
  if (locked.value) {
    message.warning('当前产品状态不可修改，请通过产品变更流程调整')
    return
  }
  const result = formRef.value?.validate({
    prodTypeId: form.prodTypeId,
    prodCode: form.prodCode,
    prodName: form.prodName,
  })
  if (!result?.valid) {
    message.error('请先补全基础信息')
    return
  }
  if (!validateRequired()) return

  submitting.value = true
  try {
    await saveDraft(false)
    if (productId.value === null) {
      message.error('草稿保存失败，无法提交审批')
      return
    }
    submitResult.value = await ledgerApi.submit(productId.value)
    prodStatus.value = submitResult.value.prodStatus
    resultVisible.value = true
    message.success('申报审批已提交')
  } finally {
    submitting.value = false
  }
}

function backToLedger() {
  router.push('/product/ledger')
}

onMounted(async () => {
  const [typePage, catalogTreeData] = await Promise.all([
    typeApi.page({ pageNum: 1, pageSize: 200 }),
    catalogApi.tree(),
  ])
  prodTypes.value = typePage.records
  catalogs.value = catalogTreeData
  if (productId.value !== null) await loadDraft(productId.value)
})
</script>

<template>
  <div class="yd-product-form">
    <section class="yd-card yd-product-form__head">
      <div class="yd-product-form__info">
        <h2 class="yd-product-form__title">{{ productId === null ? '新建产品' : '续写草稿' }}</h2>
        <p class="yd-product-form__desc">
          产品代码全局唯一，草稿可反复保存；提交后基础信息锁定，发行信息补充完整后仅可通过产品变更调整。
        </p>
      </div>
      <YdTag v-if="prodStatus" :text="productStatusText(prodStatus)" :type="productStatusType(prodStatus)" />
    </section>

    <section class="yd-card yd-product-form__base">
      <div class="yd-form-grid">
        <label class="yd-field">
          <span class="yd-field__label">产品类型<span class="yd-field__required">*</span></span>
          <YdSelect
            v-model="form.prodTypeId"
            :options="prodTypeOptions"
            :disabled="productId !== null || locked"
            placeholder="请选择产品类型"
            @change="handleProdTypeChange"
          />
          <span class="yd-field__desc">第一阶段仅启用存款类产品</span>
        </label>
        <label class="yd-field">
          <span class="yd-field__label">产品代码<span class="yd-field__required">*</span></span>
          <input v-model="form.prodCode" class="yd-control" :disabled="locked" placeholder="全局唯一，删除不释放" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">产品名称<span class="yd-field__required">*</span></span>
          <input v-model="form.prodName" class="yd-control" :disabled="locked" placeholder="请输入产品名称" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">所属目录</span>
          <YdTreeSelect v-model="form.catalogId" :data="catalogTree" clearable :disabled="locked" placeholder="请选择目录" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">币种</span>
          <input v-model="form.currency" class="yd-control" :disabled="locked" placeholder="缺省 CNY" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">备注</span>
          <YdTextarea v-model="form.remark" :rows="2" :maxlength="500" :disabled="locked" placeholder="备注说明" />
        </label>
      </div>
    </section>

    <YdSteps v-if="steps.length > 0" :active="activeStep" :steps="steps" clickable @change="activeStep = $event" />

    <StandardFormPage
      v-if="fieldGroups.length > 0"
      ref="formRef"
      :groups="formGroups"
      :rules="formRules"
      :submitting="submitting"
      :saving-draft="savingDraft"
      submit-text="提交申报审批"
      draft-text="保存草稿"
      :show-draft="!locked"
      :show-cancel="true"
      @submit="handleSubmit"
      @draft="handleDraft"
      @cancel="backToLedger"
    >
      <template v-for="group in fieldGroups" :key="group.key" #[`group-${group.key}`]>
        <label v-for="field in group.fields" :key="field.fieldCode" class="yd-field">
          <span class="yd-field__label">
            {{ field.fieldName }}<span v-if="field.requiredFlag === 1" class="yd-field__required">*</span>
          </span>
          <YdDatePicker
            v-if="field.dataType === 'DATE'"
            v-model="fieldValues[field.fieldCode]"
            :disabled="locked"
            placeholder="请选择日期"
          />
          <YdAmountInput
            v-else-if="field.dataType === 'AMOUNT'"
            v-model="fieldValues[field.fieldCode]"
            :disabled="locked"
            placeholder="请输入金额"
          />
          <YdSelect
            v-else-if="field.dataType === 'DICT'"
            :model-value="fieldValues[field.fieldCode]"
            :options="field.dictTypeCode ? dictOptions[field.dictTypeCode] ?? [] : []"
            :disabled="locked"
            clearable
            placeholder="请选择"
            @update:model-value="setFieldValue(field.fieldCode, $event)"
          />
          <YdRadioGroup
            v-else-if="field.dataType === 'BOOLEAN'"
            :model-value="fieldValues[field.fieldCode]"
            :options="[
              { label: '是', value: '1' },
              { label: '否', value: '0' },
            ]"
            :disabled="locked"
            @update:model-value="setFieldValue(field.fieldCode, $event)"
          />
          <input
            v-else
            v-model="fieldValues[field.fieldCode]"
            class="yd-control"
            :disabled="locked"
            :inputmode="field.dataType === 'NUMBER' || field.dataType === 'RATE' ? 'decimal' : 'text'"
            :placeholder="`请输入${field.fieldName}`"
          />
          <span v-if="field.validateRule" class="yd-field__desc">校验规则：{{ field.validateRule }}</span>
        </label>
      </template>
    </StandardFormPage>

    <section v-else class="yd-product-form__empty">
      <p>请先选择产品类型，系统将按该类型的字段定义生成申报表单。</p>
    </section>

    <YdDialog v-model:visible="resultVisible" title="申报提交结果" :width="540" :show-footer="false">
      <div v-if="submitResult" class="yd-product-form__result">
        <p><span>产品状态</span>{{ productStatusText(submitResult.prodStatus) }}</p>
        <p><span>审批实例编号</span>{{ submitResult.instanceNo ?? '—' }}</p>
        <p><span>审批状态</span>{{ submitResult.approvalStatus ?? '—' }}</p>
        <p><span>审批单文件 ID</span>{{ submitResult.approvalFileId ?? '—' }}</p>
        <button type="button" class="yd-btn yd-btn--primary" @click="backToLedger">返回产品台账</button>
      </div>
    </YdDialog>
  </div>
</template>

<style scoped>
.yd-product-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-product-form__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
}

.yd-product-form__title {
  font-size: 15px;
  font-weight: 600;
}

.yd-product-form__desc {
  margin-top: 4px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  line-height: 1.6;
}

.yd-product-form__base {
  padding: 14px 16px;
}

.yd-form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 14px;
}

.yd-product-form__empty {
  padding: 40px;
  border: 1px dashed var(--yd-border);
  border-radius: var(--yd-radius-lg);
  color: var(--yd-text-tertiary);
  font-size: 13px;
  text-align: center;
}

.yd-product-form__result {
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
}

.yd-product-form__result > p {
  display: flex;
  gap: 8px;
}

.yd-product-form__result > p > span:first-child {
  min-width: 100px;
  color: var(--yd-text-tertiary);
}
</style>
