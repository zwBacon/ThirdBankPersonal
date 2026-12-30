<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  changeApi,
  type ChangeCompareVO,
  type ChangeImpactVO,
  type ChangeVersionDetailVO,
  type ChangeVersionVO,
} from '@/productservice/api/change'
import { ledgerApi, type ProductVO } from '@/productservice/api/ledger'
import { CHANGE_STATUS_LABELS, CHANGE_TYPE_LABELS } from '@/productservice/constant/product'
import StandardListPage from '@/common/templates/StandardListPage.vue'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import type { FormRules } from '@/common/templates/types'
import {
  YdDatePicker,
  YdDialog,
  YdRadioGroup,
  YdSelect,
  YdTag,
  YdTextarea,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDateTime } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 产品变更（《产品中心》11.10）。
 * 变更生成新版本并记录变更前后值与生效日期；涉及利率、期限等关键要素须确认存量业务影响后方可提交。
 */
const route = useRoute()

const productId = ref<number | null>(route.query.productId ? Number(route.query.productId) : null)
const products = ref<ProductVO[]>([])
const selectorValue = ref<SelectValue | null>(productId.value)

const productOptions = computed<SelectOption[]>(() =>
  products.value.map((item) => ({ label: `${item.prodName}（${item.prodCode}）`, value: item.id })),
)

const query = reactive({
  changeStatus: null as SelectValue | null,
  pageNum: 1,
  pageSize: 10,
})

const loading = ref(false)
const rows = ref<ChangeVersionVO[]>([])
const total = ref(0)

async function load() {
  if (productId.value === null) return
  loading.value = true
  try {
    const page = await changeApi.page({
      productId: productId.value,
      changeStatus: query.changeStatus === null ? undefined : String(query.changeStatus),
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    })
    rows.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}

async function handleProductChange() {
  productId.value = selectorValue.value === null ? null : Number(selectorValue.value)
  query.pageNum = 1
  await load()
}

function handleSearch() {
  query.pageNum = 1
  load()
}

function handlePageChange(pageNum: number, pageSize: number) {
  query.pageNum = pageNum
  query.pageSize = pageSize
  load()
}

/* ==================== 发起变更 ==================== */
const initiateVisible = ref(false)
const initiateSubmitting = ref(false)
const initiateFormRef = ref<InstanceType<typeof StandardFormPage> | null>(null)

const initiateForm = reactive({
  changeReason: '',
  effectiveDate: '',
  force: '0' as SelectValue,
  remark: '',
})

const FORCE_OPTIONS: SelectOption[] = [
  { label: '普通变更', value: '0' },
  { label: '强制变更通道（超级管理员）', value: '1' },
]

const initiateGroups = [{ key: 'base', title: '变更申请' }]

const initiateRules: FormRules = {
  changeReason: [{ required: true, message: '请填写变更原因' }],
}

function openInitiate() {
  if (productId.value === null) {
    message.warning('请先选择产品')
    return
  }
  initiateForm.changeReason = ''
  initiateForm.effectiveDate = ''
  initiateForm.force = '0'
  initiateForm.remark = ''
  initiateVisible.value = true
}

async function handleInitiate() {
  const result = initiateFormRef.value?.validate({ changeReason: initiateForm.changeReason })
  if (!result?.valid || productId.value === null) return

  initiateSubmitting.value = true
  try {
    const versionId = await changeApi.initiate(productId.value, {
      changeReason: initiateForm.changeReason,
      effectiveDate: initiateForm.effectiveDate || undefined,
      force: initiateForm.force === '1',
      remark: initiateForm.remark || undefined,
    })
    initiateVisible.value = false
    message.success('变更版本已创建，请填写变更项')
    await load()
    await openEditor(versionId)
  } finally {
    initiateSubmitting.value = false
  }
}

/* ==================== 填写变更项与比对 ==================== */
const editorVisible = ref(false)
const editorLoading = ref(false)
const savingItems = ref(false)
const submitting = ref(false)
const versionId = ref<number | null>(null)
const versionDetail = ref<ChangeVersionDetailVO | null>(null)
const compare = ref<ChangeCompareVO | null>(null)
const editedValues = reactive<Record<string, string>>({})

async function openEditor(id: number) {
  versionId.value = id
  editorVisible.value = true
  editorLoading.value = true
  try {
    const detail = await changeApi.detail(id)
    versionDetail.value = detail
    Object.keys(editedValues).forEach((key) => delete editedValues[key])
    ;(detail.items ?? []).forEach((item) => {
      editedValues[item.fieldCode] = item.afterValue ?? ''
    })
    compare.value = await changeApi.compare(id)
  } finally {
    editorLoading.value = false
  }
}

async function handleSaveItems() {
  if (versionId.value === null) return
  savingItems.value = true
  try {
    await changeApi.saveItems(
      versionId.value,
      Object.entries(editedValues).map(([fieldCode, fieldValue]) => ({ fieldCode, fieldValue })),
    )
    compare.value = await changeApi.compare(versionId.value)
    message.success('变更项已保存')
  } finally {
    savingItems.value = false
  }
}

/* ==================== 影响评估与提交 ==================== */
const impactVisible = ref(false)
const impact = ref<ChangeImpactVO | null>(null)

async function handleSubmitVersion(id: number) {
  submitting.value = true
  try {
    const result = await changeApi.impact(id)
    if (result.confirmRequired) {
      impact.value = result
      impactVisible.value = true
      return
    }
    await changeApi.submit(id)
    message.success('变更审批已提交')
    editorVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

async function confirmImpact() {
  if (versionId.value === null) return
  await changeApi.submit(versionId.value, true)
  impactVisible.value = false
  editorVisible.value = false
  message.success('已确认存量业务影响，变更审批已提交')
  await load()
}

async function handleSubmitCurrent() {
  if (versionId.value === null) return
  await handleSubmitVersion(versionId.value)
}

/* ==================== 详情 ==================== */
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<ChangeCompareVO | null>(null)
const detailVersion = ref<ChangeVersionVO | null>(null)

async function openDetail(row: ChangeVersionVO) {
  detailVisible.value = true
  detailLoading.value = true
  detailVersion.value = row
  try {
    detail.value = await changeApi.compare(row.id)
  } finally {
    detailLoading.value = false
  }
}

onMounted(async () => {
  const page = await ledgerApi.page({ pageNum: 1, pageSize: 200 })
  products.value = page.records
  if (productId.value !== null) await load()
})
</script>

<template>
  <div class="yd-change">
    <StandardListPage
      title="产品变更"
      :total="total"
      :page-num="query.pageNum"
      :page-size="query.pageSize"
      :loading="loading"
      @search="handleSearch"
      @page-change="handlePageChange"
    >
      <template #query>
        <label class="yd-field">
          <span class="yd-field__label">产品</span>
          <YdSelect v-model="selectorValue" :options="productOptions" placeholder="选择产品" @change="handleProductChange" />
        </label>
        <label class="yd-field">
          <span class="yd-field__label">变更状态</span>
          <YdSelect
            v-model="query.changeStatus"
            :options="[
              { label: '草稿', value: 'DRAFT' },
              { label: '审批中', value: 'APPROVING' },
              { label: '已生效', value: 'EFFECTIVE' },
              { label: '已拒绝', value: 'REJECTED' },
            ]"
            clearable
            placeholder="全部"
          />
        </label>
      </template>

      <template #actions>
        <button v-permission="'PRODUCT_CHANGE_CREATE'" type="button" class="yd-btn yd-btn--primary" @click="openInitiate">
          发起变更
        </button>
      </template>

      <template #table>
        <table class="yd-table">
          <thead>
            <tr>
              <th>版本号</th>
              <th>产品名称</th>
              <th>变更类型</th>
              <th>变更原因</th>
              <th>变更状态</th>
              <th>生效日期</th>
              <th>审批实例</th>
              <th>创建时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.id">
              <td>V{{ row.versionNo }}</td>
              <td>{{ row.prodName }}</td>
              <td>{{ CHANGE_TYPE_LABELS[row.changeType] ?? row.changeType }}</td>
              <td>{{ row.changeReason ?? '—' }}</td>
              <td>
                <YdTag
                  :text="CHANGE_STATUS_LABELS[row.changeStatus] ?? row.changeStatus"
                  :type="row.changeStatus === 'EFFECTIVE' ? 'success' : row.changeStatus === 'APPROVING' ? 'warning' : 'default'"
                />
              </td>
              <td>{{ row.effectiveDate ?? '—' }}</td>
              <td>{{ row.instanceNo ?? '—' }}</td>
              <td>{{ formatDateTime(row.createTime) }}</td>
              <td class="yd-change__row-actions">
                <button
                  v-permission="'PRODUCT_CHANGE_COMPARE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openDetail(row)"
                >
                  比对
                </button>
                <button
                  v-if="row.changeStatus === 'DRAFT'"
                  v-permission="'PRODUCT_CHANGE_UPDATE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="openEditor(row.id)"
                >
                  填写变更项
                </button>
                <button
                  v-if="row.changeStatus === 'DRAFT'"
                  v-permission="'PRODUCT_CHANGE_SUBMIT'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="handleSubmitVersion(row.id)"
                >
                  提交审批
                </button>
              </td>
            </tr>
            <tr v-if="rows.length === 0">
              <td colspan="9" class="yd-change__empty">暂无变更记录</td>
            </tr>
          </tbody>
        </table>
      </template>
    </StandardListPage>

    <YdDialog v-model:visible="initiateVisible" title="发起产品变更" :width="620" :show-footer="false">
      <StandardFormPage
        ref="initiateFormRef"
        :groups="initiateGroups"
        :rules="initiateRules"
        :submitting="initiateSubmitting"
        :show-draft="false"
        :show-cancel="true"
        submit-text="创建变更版本"
        @submit="handleInitiate"
        @cancel="initiateVisible = false"
      >
        <template #group-base>
          <div class="yd-form-grid">
            <label class="yd-field">
              <span class="yd-field__label">变更原因<span class="yd-field__required">*</span></span>
              <input v-model="initiateForm.changeReason" class="yd-control" placeholder="请输入变更原因" />
            </label>
            <label class="yd-field">
              <span class="yd-field__label">生效日期</span>
              <YdDatePicker v-model="initiateForm.effectiveDate" placeholder="不填即审批通过之日" />
            </label>
            <label class="yd-field">
              <span class="yd-field__label">变更通道</span>
              <YdRadioGroup v-model="initiateForm.force" :options="FORCE_OPTIONS" />
              <span class="yd-field__desc">强制变更通道仅超级管理员可用，全程审计并告警</span>
            </label>
            <label class="yd-field">
              <span class="yd-field__label">备注</span>
              <YdTextarea v-model="initiateForm.remark" :rows="2" :maxlength="500" placeholder="备注说明" />
            </label>
          </div>
        </template>
      </StandardFormPage>
    </YdDialog>

    <YdDialog v-model:visible="editorVisible" title="填写变更项" :width="960" :show-footer="false">
      <div v-if="editorLoading" class="yd-change__empty">加载中…</div>
      <div v-else-if="versionDetail" class="yd-change__editor">
        <div class="yd-change__editor-head">
          <h4 class="yd-change__editor-title">V{{ versionDetail.versionNo }} · {{ versionDetail.changeReason ?? '未填写原因' }}</h4>
          <span class="yd-change__hint">关键要素：{{ (versionDetail.criticalFields ?? []).join('、') || '无' }}</span>
        </div>
        <table class="yd-table">
          <thead>
            <tr>
              <th>字段</th>
              <th>变更前值</th>
              <th>变更后值</th>
              <th>是否关键要素</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in versionDetail.items ?? []" :key="item.fieldCode">
              <td>{{ item.fieldName }}</td>
              <td>{{ item.beforeValue ?? '—' }}</td>
              <td>
                <input v-model="editedValues[item.fieldCode]" class="yd-control" placeholder="请输入变更后取值" />
              </td>
              <td>{{ item.critical ? '是' : '否' }}</td>
            </tr>
            <tr v-if="!versionDetail.items || versionDetail.items.length === 0">
              <td colspan="4" class="yd-change__empty">暂无可变更要素</td>
            </tr>
          </tbody>
        </table>
        <div class="yd-change__footer">
          <button type="button" class="yd-btn" :disabled="savingItems" @click="handleSaveItems">
            {{ savingItems ? '保存中…' : '保存变更项' }}
          </button>
          <button
            type="button"
            class="yd-btn yd-btn--primary"
            :disabled="submitting"
            @click="handleSubmitCurrent"
          >
            提交变更审批
          </button>
        </div>
      </div>
    </YdDialog>

    <YdDialog v-model:visible="detailVisible" title="变更前后值比对" :width="820" :show-footer="false">
      <div v-if="detailLoading" class="yd-change__empty">加载中…</div>
      <div v-else-if="detail">
        <p class="yd-change__hint">
          V{{ detail.versionNo }} · {{ CHANGE_STATUS_LABELS[detail.changeStatus] ?? detail.changeStatus }} ·
          变化 {{ detail.changedCount }} 项
        </p>
        <table class="yd-table">
          <thead>
            <tr>
              <th>字段</th>
              <th>变更前值</th>
              <th>变更后值</th>
              <th>是否变化</th>
              <th>是否关键要素</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in detail.items" :key="item.fieldCode">
              <td>{{ item.fieldName }}</td>
              <td>{{ item.beforeValue ?? '—' }}</td>
              <td>{{ item.afterValue ?? '—' }}</td>
              <td>{{ item.changed ? '是' : '否' }}</td>
              <td>{{ item.critical ? '是' : '否' }}</td>
            </tr>
            <tr v-if="detail.items.length === 0">
              <td colspan="5" class="yd-change__empty">暂无变更项</td>
            </tr>
          </tbody>
        </table>
        <p class="yd-change__hint">{{ detailVersion?.prodName ?? '' }}</p>
      </div>
    </YdDialog>

    <YdDialog v-model:visible="impactVisible" title="存量业务影响确认" :width="560" :show-footer="false">
      <div v-if="impact" class="yd-change__impact">
        <p>{{ impact.tip ?? '本次变更涉及关键要素，提交前须确认对存量业务的影响。' }}</p>
        <p class="yd-change__hint">涉及关键要素：{{ impact.criticalFieldNames.join('、') || '—' }}</p>
        <div class="yd-change__footer">
          <button type="button" class="yd-btn" @click="impactVisible = false">取消</button>
          <button type="button" class="yd-btn yd-btn--primary" @click="confirmImpact">已确认，提交审批</button>
        </div>
      </div>
    </YdDialog>
  </div>
</template>

<style scoped>
.yd-change {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-change__row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  white-space: nowrap;
}

.yd-change__empty {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-change__hint {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-change__editor {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.yd-change__editor-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.yd-change__editor-title {
  font-size: 13px;
  font-weight: 600;
}

.yd-change__footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
}

.yd-change__impact {
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
  line-height: 1.7;
}

.yd-form-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 14px;
}
</style>
