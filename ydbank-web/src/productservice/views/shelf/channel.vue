<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ledgerApi, type ProductVO, type ProductChannelVO } from '@/productservice/api/ledger'
import { shelfApi, type ChannelConfig, type SaleOrgVO } from '@/productservice/api/shelf'
import { PUBLISH_STATUS_LABELS, labelOf } from '@/productservice/constant/product'
import StandardFormPage from '@/common/templates/StandardFormPage.vue'
import {
  YdConfirmDialog,
  YdDialog,
  YdMultiSelect,
  YdNumberInput,
  YdSelect,
  YdTag,
  type ControlStatus,
  type SelectOption,
  type SelectValue,
} from '@/common/components'
import { formatDateTime } from '@/common/utils/format'
import { message } from '@/common/utils/message'

/**
 * 渠道发布（《产品中心》11.8、R-035）。
 * 渠道清单与发布状态查询、渠道配置整体保存、多选渠道发布/下线、可售机构整体替换保存。
 */
const route = useRoute()

const productId = ref<number | null>(route.query.productId ? Number(route.query.productId) : null)
const selectorValue = ref<SelectValue | null>(productId.value)
const products = ref<ProductVO[]>([])

const productOptions = computed<SelectOption[]>(() =>
  products.value.map((item) => ({ label: `${item.prodName}（${item.prodCode}）`, value: item.id })),
)

/* ==================== 渠道清单 ==================== */
const channels = ref<ProductChannelVO[]>([])
const channelLoading = ref(false)
const selectedChannels = ref<SelectValue[]>([])

const channelOptions = computed<SelectOption[]>(() =>
  channels.value.map((item) => ({
    label: item.channelName ? `${item.channelName}（${item.channelCode}）` : item.channelCode,
    value: item.channelCode,
  })),
)

function publishStatusType(value: string): ControlStatus {
  if (value === 'PUBLISHED') return 'success'
  if (value === 'OFFLINE') return 'default'
  return 'info'
}

async function loadChannels() {
  if (productId.value === null) {
    channels.value = []
    return
  }
  channelLoading.value = true
  try {
    channels.value = await shelfApi.channels(productId.value)
  } finally {
    channelLoading.value = false
  }
}

/* ==================== 渠道配置 ==================== */
const configVisible = ref(false)
const configSaving = ref(false)
const configRows = ref<ChannelConfig[]>([])
const configGroups = [{ key: 'channels', title: '渠道配置' }]

function openConfig() {
  configRows.value = channels.value.map((item) => ({
    channelCode: item.channelCode,
    channelName: item.channelName ?? '',
    remark: undefined,
  }))
  configVisible.value = true
}

function addConfigRow() {
  configRows.value.push({ channelCode: '', channelName: '', remark: undefined })
}

function removeConfigRow(index: number) {
  configRows.value.splice(index, 1)
}

async function handleSaveConfig() {
  const id = productId.value
  if (id === null) return
  configSaving.value = true
  try {
    await shelfApi.saveChannels(
      id,
      configRows.value.map((row) => ({
        channelCode: row.channelCode,
        channelName: row.channelName || undefined,
        remark: row.remark,
      })),
    )
    message.success('渠道配置已保存')
    configVisible.value = false
    await loadChannels()
  } finally {
    configSaving.value = false
  }
}

/* ==================== 发布 / 下线 ==================== */
function handlePublish() {
  const id = productId.value
  if (id === null) return
  const codes = selectedChannels.value.map((item) => String(item))
  if (codes.length === 0) {
    message.warning('请先选择需要发布的渠道')
    return
  }
  askConfirm(
    '渠道发布',
    `确认将产品发布至所选 ${codes.length} 个渠道？发布后产品在该渠道内可售。`,
    false,
    async () => {
      await shelfApi.publishChannels(id, codes)
      message.success('渠道发布成功')
      selectedChannels.value = []
      await loadChannels()
    },
  )
}

function handleOffline() {
  const id = productId.value
  if (id === null) return
  const codes = selectedChannels.value.map((item) => String(item))
  if (codes.length === 0) {
    message.warning('请先选择需要下线的渠道')
    return
  }
  askConfirm(
    '渠道下线',
    `确认将产品从所选 ${codes.length} 个渠道下线？下线后该渠道不可再售，存量持有不受影响。`,
    true,
    async () => {
      await shelfApi.offlineChannels(id, codes)
      message.success('渠道下线成功')
      selectedChannels.value = []
      await loadChannels()
    },
  )
}

/* ==================== 可售机构 ==================== */
const saleOrgs = ref<SaleOrgVO[]>([])
const saleOrgLoading = ref(false)
const saleOrgSaving = ref(false)

async function loadSaleOrgs() {
  if (productId.value === null) {
    saleOrgs.value = []
    return
  }
  saleOrgLoading.value = true
  try {
    saleOrgs.value = await shelfApi.saleOrgs(productId.value)
  } finally {
    saleOrgLoading.value = false
  }
}

function addSaleOrg() {
  saleOrgs.value.push({
    orgCode: '',
    orgName: null,
    sortNo: saleOrgs.value.length + 1,
    remark: null,
  })
}

function removeSaleOrg(index: number) {
  saleOrgs.value.splice(index, 1)
}

async function handleSaveSaleOrgs() {
  const id = productId.value
  if (id === null) return
  saleOrgSaving.value = true
  try {
    await shelfApi.saveSaleOrgs(
      id,
      saleOrgs.value.map((row) => ({
        orgCode: row.orgCode,
        orgName: row.orgName,
        sortNo: row.sortNo,
        remark: row.remark,
      })),
    )
    message.success('可售机构已保存')
    await loadSaleOrgs()
  } finally {
    saleOrgSaving.value = false
  }
}

/* ==================== 产品切换 ==================== */
function handleProductChange() {
  productId.value = selectorValue.value === null ? null : Number(selectorValue.value)
  channels.value = []
  selectedChannels.value = []
  saleOrgs.value = []
  if (productId.value !== null) refreshAll()
}

async function refreshAll() {
  await Promise.all([loadChannels(), loadSaleOrgs()])
}

/* ==================== 确认弹窗 ==================== */
const confirmVisible = ref(false)
const confirmTitle = ref('操作确认')
const confirmContent = ref('')
const confirmDanger = ref(false)
const confirming = ref(false)
let confirmAction: (() => Promise<void>) | null = null

function askConfirm(title: string, content: string, danger: boolean, action: () => Promise<void>) {
  confirmTitle.value = title
  confirmContent.value = content
  confirmDanger.value = danger
  confirmAction = action
  confirmVisible.value = true
}

async function handleConfirm() {
  if (!confirmAction) return
  confirming.value = true
  try {
    await confirmAction()
    confirmVisible.value = false
  } finally {
    confirming.value = false
  }
}

onMounted(async () => {
  const page = await ledgerApi.page({ pageNum: 1, pageSize: 200 })
  products.value = page.records
  if (productId.value !== null) await refreshAll()
})
</script>

<template>
  <div class="yd-channel">
    <section class="yd-card yd-channel__head">
      <div>
        <h2 class="yd-channel__title">渠道发布</h2>
        <p class="yd-channel__desc">
          维护产品销售渠道并控制发布范围；渠道发布后产品可在该渠道销售，下线后不可再售、存量持有不受影响。
        </p>
      </div>
      <div class="yd-channel__selector">
        <YdSelect
          v-model="selectorValue"
          :options="productOptions"
          placeholder="选择产品"
          @change="handleProductChange"
        />
      </div>
    </section>

    <template v-if="productId !== null">
      <section class="yd-card yd-channel__block">
        <div class="yd-channel__section-head">
          <h3 class="yd-channel__section-title">渠道清单</h3>
          <div class="yd-channel__actions">
            <button
              v-permission="'PRODUCT_CHANNEL_LIST'"
              type="button"
              class="yd-btn"
              :disabled="channelLoading"
              @click="loadChannels"
            >
              {{ channelLoading ? '查询中…' : '渠道查询' }}
            </button>
            <button
              v-permission="'PRODUCT_CHANNEL_SAVE'"
              type="button"
              class="yd-btn"
              @click="openConfig"
            >
              渠道配置
            </button>
          </div>
        </div>

        <div class="yd-channel__publish">
          <label class="yd-field yd-channel__publish-field">
            <span class="yd-field__label">目标渠道</span>
            <YdMultiSelect
              v-model="selectedChannels"
              :options="channelOptions"
              clearable
              placeholder="选择需要发布或下线的渠道"
            />
          </label>
          <button
            v-permission="'PRODUCT_CHANNEL_PUBLISH'"
            type="button"
            class="yd-btn yd-btn--primary"
            @click="handlePublish"
          >
            渠道发布
          </button>
          <button
            v-permission="'PRODUCT_CHANNEL_OFFLINE'"
            type="button"
            class="yd-btn yd-btn--danger"
            @click="handleOffline"
          >
            渠道下线
          </button>
        </div>

        <table class="yd-table">
          <thead>
            <tr>
              <th>渠道编码</th>
              <th>渠道名称</th>
              <th>发布状态</th>
              <th>发布时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="channel in channels" :key="channel.channelCode">
              <td>{{ channel.channelCode }}</td>
              <td>{{ channel.channelName ?? '—' }}</td>
              <td>
                <YdTag
                  :text="labelOf(PUBLISH_STATUS_LABELS, channel.publishStatus)"
                  :type="publishStatusType(channel.publishStatus)"
                />
              </td>
              <td>{{ formatDateTime(channel.publishTime) }}</td>
            </tr>
            <tr v-if="channels.length === 0">
              <td colspan="4" class="yd-channel__empty">暂无渠道配置</td>
            </tr>
          </tbody>
        </table>
      </section>

      <section class="yd-card yd-channel__block">
        <div class="yd-channel__section-head">
          <h3 class="yd-channel__section-title">可售机构</h3>
          <div class="yd-channel__actions">
            <button
              v-permission="'PRODUCT_SALE_ORG_LIST'"
              type="button"
              class="yd-btn"
              :disabled="saleOrgLoading"
              @click="loadSaleOrgs"
            >
              {{ saleOrgLoading ? '查询中…' : '机构查询' }}
            </button>
            <button
              v-permission="'PRODUCT_SALE_ORG_SAVE'"
              type="button"
              class="yd-btn"
              @click="addSaleOrg"
            >
              新增机构
            </button>
            <button
              v-permission="'PRODUCT_SALE_ORG_SAVE'"
              type="button"
              class="yd-btn yd-btn--primary"
              :disabled="saleOrgSaving"
              @click="handleSaveSaleOrgs"
            >
              {{ saleOrgSaving ? '保存中…' : '保存可售机构' }}
            </button>
          </div>
        </div>

        <table class="yd-table">
          <thead>
            <tr>
              <th>机构编码</th>
              <th>机构名称</th>
              <th>排序</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(org, index) in saleOrgs" :key="index">
              <td>
                <input v-model="org.orgCode" class="yd-control" placeholder="机构编码" />
              </td>
              <td>
                <input v-model="org.orgName" class="yd-control" placeholder="机构名称" />
              </td>
              <td>
                <YdNumberInput v-model="org.sortNo" :min="0" :precision="0" placeholder="排序" />
              </td>
              <td class="yd-channel__row-actions">
                <button
                  v-permission="'PRODUCT_SALE_ORG_SAVE'"
                  type="button"
                  class="yd-btn yd-btn--text yd-btn--sm"
                  @click="removeSaleOrg(index)"
                >
                  删除
                </button>
              </td>
            </tr>
            <tr v-if="saleOrgs.length === 0">
              <td colspan="4" class="yd-channel__empty">暂无可售机构</td>
            </tr>
          </tbody>
        </table>
        <p class="yd-channel__hint">保存时按当前清单整体替换该产品的可售机构清单。</p>
      </section>
    </template>

    <section v-else class="yd-channel__placeholder">
      请选择需要维护渠道的产品；也可从产品台账或上下架管理入口进入。
    </section>

    <YdDialog v-model:visible="configVisible" title="渠道配置" :width="720" :show-footer="false">
      <StandardFormPage
        :groups="configGroups"
        :submitting="configSaving"
        :show-draft="false"
        :show-cancel="true"
        submit-text="保存渠道配置"
        @submit="handleSaveConfig"
        @cancel="configVisible = false"
      >
        <template #group-channels>
          <div class="yd-channel__config">
            <table class="yd-table">
              <thead>
                <tr>
                  <th>渠道编码</th>
                  <th>渠道名称</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(row, index) in configRows" :key="index">
                  <td>
                    <input v-model="row.channelCode" class="yd-control" placeholder="渠道编码" />
                  </td>
                  <td>
                    <input v-model="row.channelName" class="yd-control" placeholder="渠道名称" />
                  </td>
                  <td class="yd-channel__row-actions">
                    <button
                      type="button"
                      class="yd-btn yd-btn--text yd-btn--sm"
                      @click="removeConfigRow(index)"
                    >
                      删除
                    </button>
                  </td>
                </tr>
                <tr v-if="configRows.length === 0">
                  <td colspan="3" class="yd-channel__empty">暂无渠道，请新增渠道行</td>
                </tr>
              </tbody>
            </table>
            <div class="yd-channel__config-actions">
              <button type="button" class="yd-btn" @click="addConfigRow">新增渠道行</button>
            </div>
            <p class="yd-channel__hint">提交时按当前清单整体保存；移除渠道行即从该产品的渠道清单中删除对应渠道。</p>
          </div>
        </template>
      </StandardFormPage>
    </YdDialog>

    <YdConfirmDialog
      v-model:visible="confirmVisible"
      :title="confirmTitle"
      :content="confirmContent"
      :type="confirmDanger ? 'danger' : 'warning'"
      :loading="confirming"
      @confirm="handleConfirm"
    />
  </div>
</template>

<style scoped>
.yd-channel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-channel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
}

.yd-channel__title {
  font-size: 15px;
  font-weight: 600;
}

.yd-channel__desc {
  margin-top: 4px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-channel__selector {
  width: 280px;
}

.yd-channel__block {
  padding: 14px 16px;
}

.yd-channel__section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.yd-channel__section-title {
  font-size: 13px;
  font-weight: 600;
}

.yd-channel__actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.yd-channel__publish {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding: 10px 12px;
  margin-bottom: 10px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  background: var(--yd-bg-subtle);
}

.yd-channel__publish-field {
  flex: 1;
  min-width: 0;
}

.yd-channel__row-actions {
  white-space: nowrap;
}

.yd-channel__hint {
  margin-top: 8px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-channel__empty {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-channel__placeholder {
  padding: 40px;
  border: 1px dashed var(--yd-border);
  border-radius: var(--yd-radius-lg);
  color: var(--yd-text-tertiary);
  font-size: 13px;
  text-align: center;
}

.yd-channel__config {
  grid-column: 1 / -1;
}

.yd-channel__config-actions {
  margin-top: 10px;
}
</style>
