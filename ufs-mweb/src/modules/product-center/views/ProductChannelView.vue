<script setup lang="ts">
// [第 2 轮改造] 渠道发布
// 契约：每渠道展示 publishStatus + effectiveFrom/effectiveTo；
//       汇总用 state.channelPublishSummary；发布动作来自 state.allowedActions。
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useMessage } from '@/composables/useMessage'
import { useSubmit } from '@/composables/useSubmit'
import { useDict } from '@/composables/useDict'
import { useProductState } from '@/modules/product-center/composables/useProductState'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import { productApi, channelApi } from '@/modules/product-center/api/product-center'
import type { Channel, ChannelPublish, ChannelStatistic } from '@/modules/product-center/types/channel'
import type { Product } from '@/modules/product-center/types/product'
import type { AllowedAction } from '@/modules/product-center/types/v2'
import type { AppError } from '@/types/api'
import Modal from '@/components/Modal.vue'
import FormItem from '@/components/FormItem.vue'
import Loading from '@/components/Loading.vue'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag, { type StatusTheme } from '@/components/aurum/StatusTag.vue'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'

const router = useRouter()
const { success: toastSuccess, warning: toastWarning, error: toastError } = useMessage()
const { submitting, withSubmit } = useSubmit()
const channelTypeDict = useDict('CHANNEL_TYPE')
const publishStatusDict = useDict('CHANNEL_PUBLISH_STATUS')

/** 渠道发布行：publishStatus / 生效起止由后端下发 */
interface ChannelPublishRow extends ChannelPublish {
  publishStatus?: string
  effectiveFrom?: string
  effectiveTo?: string
}

/* ==================== 左侧：产品列表 ==================== */
interface LeftRow extends Product {
  published: number
  total: number
}

const leftRows = ref<LeftRow[]>([])
const leftTotal = ref(0)
const leftLoading = ref(false)
const leftQuery = reactive({
  pageNum: 1,
  pageSize: 20,
  keyword: '',
  filter: 'ALL' as 'ALL' | 'NONE' | 'PARTIAL' | 'FULL',
})

const leftStats = computed(() => {
  const rows = leftRows.value
  return {
    ALL: rows.length,
    NONE: rows.filter((r) => r.published === 0).length,
    PARTIAL: rows.filter((r) => r.published > 0 && r.published < r.total).length,
    FULL: rows.filter((r) => r.total > 0 && r.published === r.total).length,
  }
})

const filteredRows = computed(() => {
  const f = leftQuery.filter
  if (f === 'ALL') return leftRows.value
  if (f === 'NONE') return leftRows.value.filter((r) => r.published === 0)
  if (f === 'PARTIAL') return leftRows.value.filter((r) => r.published > 0 && r.published < r.total)
  return leftRows.value.filter((r) => r.total > 0 && r.published === r.total)
})

let searchTimer: ReturnType<typeof setTimeout> | null = null

async function loadLeft() {
  leftLoading.value = true
  try {
    const res = await productApi.page({
      pageNum: leftQuery.pageNum,
      pageSize: leftQuery.pageSize,
      productName: leftQuery.keyword || undefined,
    })
    const products = res.records ?? []
    leftTotal.value = Number(res.total)

    const ids = products.map((p) => p.id)
    let statsMap = new Map<string, ChannelStatistic>()
    if (ids.length > 0) {
      try {
        const statsRes = await channelApi.statistics(ids)
        statsMap = new Map((statsRes.data ?? []).map((s) => [s.productId, s]))
      } catch { }
    }

    leftRows.value = products.map((p) => {
      const s = statsMap.get(p.id)
      return { ...p, published: s?.published ?? 0, total: s?.total ?? 0 }
    })

    if (leftRows.value.length > 0 && !selectedProductId.value) {
      selectProduct(leftRows.value[0]!)
    }
  } catch (e) {
    toastError('加载产品列表失败')
  } finally {
    leftLoading.value = false
  }
}

function onSearchInput() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(() => {
    leftQuery.pageNum = 1
    void loadLeft()
  }, 300)
}

function changeFilter(f: 'ALL' | 'NONE' | 'PARTIAL' | 'FULL') {
  leftQuery.filter = f
}

function changeLeftPage(p: number) {
  leftQuery.pageNum = p
  void loadLeft()
}

/* ==================== 右侧：渠道配置 ==================== */
const selectedProductId = ref('')
const selectedProduct = ref<Product | null>(null)
const rightLoading = ref(false)
const rightError = ref<AppError | null>(null)

const allChannels = ref<Channel[]>([])
/** 仅按 channelCode 查单渠道发布行，前端不做发布状态聚合 */
const publishRows = ref<Map<string, ChannelPublishRow>>(new Map())
const expandedGroups = ref<Set<string>>(new Set())
// 分组默认展开：分组键取自 CHANNEL_TYPE 字典，前端不写死渠道类型
watch(
  () => channelTypeDict.items.value,
  (items) => {
    if (!items.length || expandedGroups.value.size) return
    expandedGroups.value = new Set(items.map((i) => i.value))
  },
  { immediate: true },
)
const GROUP_DEFAULT_SHOW = 8

const { state: productState, reload: reloadState } = useProductState(selectedProductId, { withChannel: 1 })
const { submitting: actionSubmitting, guardErrors, run } = useProductAction()

/** 发布按钮：动作、可用性、禁用原因全部来自后端 allowedActions */
const stateActions = computed<AllowedAction[]>(() => productState.value?.allowedActions ?? [])
/** 汇总：published / total 由后端 channelPublishSummary 下发 */
const channelSummary = computed(() => productState.value?.channelPublishSummary ?? null)

/** 渠道维度动作（publish-channel 等）：按格触发，必须携带 channelCode */
function isChannelScoped(action: AllowedAction): boolean {
  return action.code === 'publish-channel' || (action.requiredParams ?? []).includes('channelCode')
}
/** 顶部产品级动作：不消费渠道编码 */
const headerActions = computed(() => stateActions.value.filter((a) => !isChannelScoped(a)))
/** 渠道行内动作 */
const channelActions = computed(() => stateActions.value.filter(isChannelScoped))

/**
 * 统一动作：POST /v2/products/{productId}/actions/{action.code}
 * 动作对象只能来自 allowedActions，expectedVersion 取当前 state.version
 */
async function onAction(productId: string, action: AllowedAction, channelCode?: string) {
  const params: Record<string, unknown> = {}
  if (channelCode) params.channelCode = channelCode
  if (action.code === 'publish-channel' && channelCode) {
    // 保留该渠道已保存的展示标签，避免发布时被清空
    const tag = publishRowOf(channelCode)?.displayTag
    if (tag) params.displayTag = tag
  }

  const res = await run(productId, action, {
    expectedVersion: productState.value?.version ?? productState.value?.actionsVersion,
    params,
  })
  if (!res.ok) return

  // 成功后刷新 state（含 channelPublishSummary）与渠道发布行、左侧列表统计
  await reloadState()
  await loadRight()
  await loadLeft()
}

interface ChannelGroup {
  type: string
  label: string
  channels: Channel[]
}

const groups = computed<ChannelGroup[]>(() => {
  const out: ChannelGroup[] = []
  const byType = new Map<string, Channel[]>()
  for (const c of allChannels.value) {
    const t = c.channelType || 'OTHER'
    if (!byType.has(t)) byType.set(t, [])
    byType.get(t)!.push(c)
  }
  for (const [type, list] of byType.entries()) {
    out.push({
      type,
      label: channelTypeDict.labelOf(type) || type,
      channels: list,
    })
  }
  return out
})

function publishRowOf(channelCode: string): ChannelPublishRow | undefined {
  return publishRows.value.get(channelCode)
}

async function loadRight() {
  if (!selectedProductId.value) return
  rightLoading.value = true
  rightError.value = null
  try {
    if (allChannels.value.length === 0) {
      const chRes = await channelApi.page({ pageNum: '1', pageSize: '200' })
      allChannels.value = (chRes.records ?? []).filter((c) => c.enabledFlag === 'TRUE')
    }
    const pubRes = await channelApi.publishedByProduct(selectedProductId.value)
    const map = new Map<string, ChannelPublishRow>()
    for (const p of (pubRes.data ?? []) as ChannelPublishRow[]) map.set(p.channelCode, p)
    publishRows.value = map
  } catch (e) {
    rightError.value = e as AppError
  } finally {
    rightLoading.value = false
  }
}

function selectProduct(row: LeftRow | Product) {
  if (selectedProductId.value === row.id) return
  selectedProductId.value = row.id
  selectedProduct.value = row as Product
  publishRows.value = new Map()
  void loadRight()
}

function toggleGroupExpand(type: string) {
  const s = new Set(expandedGroups.value)
  if (s.has(type)) s.delete(type)
  else s.add(type)
  expandedGroups.value = s
}

function visibleChannels(group: ChannelGroup): Channel[] {
  if (expandedGroups.value.has(group.type)) return group.channels
  return group.channels.slice(0, GROUP_DEFAULT_SHOW)
}

/* ==================== 标签配置 ==================== */
interface TagOption {
  value: string
  label: string
  color: string
}
const TAG_OPTIONS: TagOption[] = [
  { value: 'HOT', label: '热门', color: '#f56c6c' },
  { value: 'NEW', label: '新品', color: '#409eff' },
  { value: 'RECOMMEND', label: '推荐', color: '#67c23a' },
  { value: 'LIMITED', label: '限量', color: '#e6a23c' },
]

const showTagModal = ref(false)
const tagTarget = ref<{ productId: string; channelCode: string; channelName: string } | null>(null)
const tagForm = reactive({
  selectedTags: [] as string[],
  pinnedFlag: 'FALSE' as 'TRUE' | 'FALSE',
})

function openTagModal(productId: string, channelCode: string, channelName: string) {
  tagTarget.value = { productId, channelCode, channelName }
  const row = publishRowOf(channelCode)
  const existingTags = row?.displayTag ? row.displayTag.split(',') : []
  tagForm.selectedTags = existingTags.filter((t) => t)
  tagForm.pinnedFlag = (row?.pinnedFlag as 'TRUE' | 'FALSE') || 'FALSE'
  showTagModal.value = true
}

function toggleTagSelection(tag: string) {
  const idx = tagForm.selectedTags.indexOf(tag)
  if (idx >= 0) tagForm.selectedTags.splice(idx, 1)
  else tagForm.selectedTags.push(tag)
}

async function handleSaveTag() {
  if (!tagTarget.value) return
  // TODO(第三轮：渠道展示标签保存动作码待后端补充)
  // 无对应动作码，不本地写入、不伪装成功：提示后保留弹窗
  toastWarning('渠道展示标签保存动作码待后端补充，本次未提交')
}

// 左侧列表快捷打开标签配置
function openLeftTagModal(row: LeftRow) {
  // 因为左侧没有渠道信息，我们可以直接打开该产品的“批量标签”配置
  // 但为了方便，这里我们直接把它作为当前选中产品
  selectProduct(row)
  toastWarning('请在右侧渠道列表中点击 🏷 图标进行配置')
}

/* ==================== 弹窗：货架/白名单 (保留原有) ==================== */
const showConfigModal = ref(false)
const configChannelCode = ref('')
const configData = reactive({
  channelCode: '',
  recommendSlots: 6,
  sortBy: 'SALES_DESC',
  tagRules: [] as { tag: string; label: string; enabled: boolean; slots: number }[],
})

async function openConfig(channelCode: string) {
  configChannelCode.value = channelCode
  try {
    const res = await channelApi.getConfig(channelCode)
    configData.channelCode = channelCode
    configData.recommendSlots = Number(res.data?.recommendSlots) || 6
    configData.sortBy = res.data?.sortBy || 'SALES_DESC'
    let rules = []
    try {
      if (res.data?.tagRules) rules = JSON.parse(res.data.tagRules)
    } catch { }
    if (rules.length === 0) {
      rules = [
        { tag: 'HOT', label: '🔥 热门', enabled: false, slots: 2 },
        { tag: 'NEW', label: '✨ 新品', enabled: false, slots: 1 },
      ]
    }
    configData.tagRules = rules
  } catch {
    configData.channelCode = channelCode
    configData.recommendSlots = 6
    configData.sortBy = 'SALES_DESC'
    configData.tagRules = [
      { tag: 'HOT', label: '🔥 热门', enabled: false, slots: 2 },
    ]
  }
  showConfigModal.value = true
}

async function handleSaveConfig() {
  await withSubmit(async () => {
    await channelApi.saveConfig({
      channelCode: configChannelCode.value,
      recommendSlots: String(configData.recommendSlots),
      tagRules: JSON.stringify(configData.tagRules.filter((r) => r.enabled)),
      sortBy: configData.sortBy,
    })
    toastSuccess('货架配置保存成功')
    showConfigModal.value = false
  })
}

const showWhitelistModal = ref(false)
const whitelistChannelCode = ref('')
const whitelistData = reactive({
  channelCode: '',
  allowedFlag: 'TRUE' as 'TRUE' | 'FALSE',
  requireVipFlag: 'FALSE' as 'TRUE' | 'FALSE',
  regionLimit: [] as string[],
})

const regionOptions = ['华东', '华南', '华北', '华中', '西南', '西北', '东北']
const showRegionDropdown = ref(false)

async function openWhitelist(channelCode: string) {
  whitelistChannelCode.value = channelCode
  try {
    const res = await channelApi.getWhitelist(channelCode)
    whitelistData.channelCode = channelCode
    whitelistData.allowedFlag = (res.data?.allowedFlag as 'TRUE' | 'FALSE') || 'TRUE'
    whitelistData.requireVipFlag = (res.data?.requireVipFlag as 'TRUE' | 'FALSE') || 'FALSE'
    whitelistData.regionLimit = res.data?.regionLimit ? res.data.regionLimit.split(',') : []
  } catch {
    whitelistData.channelCode = channelCode
    whitelistData.allowedFlag = 'TRUE'
    whitelistData.requireVipFlag = 'FALSE'
    whitelistData.regionLimit = []
  }
  showRegionDropdown.value = false
  showWhitelistModal.value = true
}

function toggleRegion(region: string) {
  const idx = whitelistData.regionLimit.indexOf(region)
  if (idx >= 0) whitelistData.regionLimit.splice(idx, 1)
  else whitelistData.regionLimit.push(region)
}

async function handleSaveWhitelist() {
  await withSubmit(async () => {
    await channelApi.saveWhitelist({
      channelCode: whitelistChannelCode.value,
      allowedFlag: whitelistData.allowedFlag,
      requireVipFlag: whitelistData.requireVipFlag,
      regionLimit: whitelistData.regionLimit.join(','),
    })
    toastSuccess('白名单保存成功')
    showWhitelistModal.value = false
  })
}

onMounted(() => {
  void loadLeft()
})
</script>

<template>
  <div class="au-page channel-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">渠道发布</span>
        <span class="au-breadcrumb-meta">按产品分组管理渠道上架状态</span>
      </nav>
    </header>

    <p class="rule-note">
      渠道发布状态、生效起止与可发布动作均由后端下发；前端不做本地聚合。
      渠道未发布不代表产品全局下架。
    </p>

    <div class="layout">
      <!-- 左侧列表 -->
      <aside class="left-pane">
        <div class="left-search">
          <input v-model="leftQuery.keyword" class="search-input" placeholder="搜索产品名称 / 编码" @input="onSearchInput" />
        </div>
        <div class="left-filters">
          <button class="chip-filter" :class="{ active: leftQuery.filter === 'ALL' }" @click="changeFilter('ALL')">
            全部 <span class="chip-count">{{ leftStats.ALL }}</span>
          </button>
          <button class="chip-filter" :class="{ active: leftQuery.filter === 'NONE' }" @click="changeFilter('NONE')">
            未上架 <span class="chip-count">{{ leftStats.NONE }}</span>
          </button>
          <button class="chip-filter" :class="{ active: leftQuery.filter === 'PARTIAL' }"
            @click="changeFilter('PARTIAL')">
            部分 <span class="chip-count">{{ leftStats.PARTIAL }}</span>
          </button>
          <button class="chip-filter" :class="{ active: leftQuery.filter === 'FULL' }" @click="changeFilter('FULL')">
            已全发 <span class="chip-count">{{ leftStats.FULL }}</span>
          </button>
        </div>

        <div class="left-list">
          <Loading v-if="leftLoading" text="加载产品列表…" />
          <EmptyState v-else-if="filteredRows.length === 0" title="暂无产品" />
          <template v-else>
            <div v-for="row in filteredRows" :key="row.id" class="prod-row"
              :class="{ active: row.id === selectedProductId }" @click="selectProduct(row)">
              <div class="prod-row__head">
                <span class="prod-row__name">{{ row.productName }}</span>
                <div class="prod-row__ops">
                  <button class="mini-icon-btn" title="配置标签" @click.stop="openLeftTagModal(row)">🏷</button>
                </div>
              </div>
              <div class="prod-row__meta">
                <div class="prod-row__bar">
                  <div class="prod-row__bar-fill" :class="row.published === row.total ? 'is-full' : ''"
                    :style="{ width: row.total > 0 ? `${(row.published / row.total) * 100}%` : '0%' }" />
                </div>
                <span class="prod-row__count"
                  :class="{ 'is-full': row.total > 0 && row.published === row.total, 'is-zero': row.published === 0 }">
                  {{ row.published }}/{{ row.total }}
                </span>
              </div>
            </div>
          </template>
        </div>

        <div class="left-pager">
          <span class="left-pager__info">共 {{ leftTotal }} 个</span>
          <div class="left-pager__btns">
            <button class="pager-btn" :disabled="leftQuery.pageNum <= 1"
              @click="changeLeftPage(leftQuery.pageNum - 1)">‹</button>
            <span class="pager-current">{{ leftQuery.pageNum }} / {{ Math.ceil(leftTotal / leftQuery.pageSize) || 1
              }}</span>
            <button class="pager-btn" :disabled="leftQuery.pageNum >= Math.ceil(leftTotal / leftQuery.pageSize)"
              @click="changeLeftPage(leftQuery.pageNum + 1)">›</button>
          </div>
        </div>
      </aside>

      <!-- 右侧配置 -->
      <main class="right-pane">
        <Loading v-if="rightLoading" text="加载渠道配置…" />
        <template v-else-if="selectedProduct">
          <div class="prod-header">
            <div class="prod-header__main">
              <div class="prod-header__title">{{ selectedProduct.productName }}</div>
              <div class="prod-header__code">{{ selectedProduct.productCode }} · {{ selectedProduct.productType }}</div>
            </div>
            <div class="prod-header__stats">
              <div class="stat-item">
                <div class="stat-item__label">已发布渠道</div>
                <div class="stat-item__value">
                  {{ channelSummary?.published ?? '—' }}
                  <span class="stat-item__sub">/ {{ channelSummary?.total ?? '—' }}</span>
                </div>
              </div>
              <div class="prod-header__actions">
                <button v-for="a in headerActions" :key="a.code" class="mini-btn" type="button"
                  :disabled="!a.enabled || actionSubmitting" :title="a.enabled ? '' : (a.message || a.reasonCode || '')"
                  @click="onAction(selectedProductId, a)">
                  {{ a.label }}
                </button>
              </div>
            </div>
          </div>

          <GuardErrorAlert v-if="guardErrors.length" :errors="guardErrors" title="动作前置条件未满足"
            class="channel-guard" />

          <section v-for="group in groups" :key="group.type" class="channel-group">
            <div class="group-head">
              <button class="group-head__chev" :class="{ open: expandedGroups.has(group.type) }"
                @click="toggleGroupExpand(group.type)">▶</button>
              <span class="group-head__title">{{ group.label }}</span>
              <span class="group-head__count">共 {{ group.channels.length }} 个渠道</span>
            </div>

            <div class="channels-grid">
              <div v-for="channel in visibleChannels(group)" :key="channel.channelCode" class="channel-item">
                <div class="channel-item__main">
                  <span class="channel-item__name">{{ channel.channelName }}</span>
                  <div class="channel-item__meta">
                    <StatusTag v-if="publishRowOf(channel.channelCode)?.publishStatus"
                      :theme="publishStatusDict.themeOf(publishRowOf(channel.channelCode)?.publishStatus) as StatusTheme">
                      {{ publishStatusDict.labelOf(publishRowOf(channel.channelCode)?.publishStatus) }}
                    </StatusTag>
                    <span v-else class="channel-item__empty">—</span>
                    <span class="channel-item__dates">
                      {{ publishRowOf(channel.channelCode)?.effectiveFrom || '—' }}
                      ~ {{ publishRowOf(channel.channelCode)?.effectiveTo || '—' }}
                    </span>
                  </div>
                </div>
                <div class="channel-item__ops">
                  <button v-for="a in channelActions" :key="a.code" class="mini-btn" type="button"
                    :disabled="!a.enabled || actionSubmitting"
                    :title="a.enabled ? '' : (a.message || a.reasonCode || '')"
                    @click.stop="onAction(selectedProductId, a, channel.channelCode)">
                    {{ a.label }}
                  </button>
                  <button class="mini-icon-btn" title="产品标签"
                    @click.stop="openTagModal(selectedProductId, channel.channelCode, channel.channelName)">🏷</button>
                  <button class="mini-icon-btn" title="货架配置" @click.stop="openConfig(channel.channelCode)">⚙</button>
                  <button class="mini-icon-btn" title="白名单" @click.stop="openWhitelist(channel.channelCode)">🛡</button>
                </div>
              </div>
            </div>
          </section>
        </template>
      </main>
    </div>

    <!-- 标签配置弹窗 -->
    <Modal v-model:open="showTagModal" :title="`标签配置 · ${tagTarget?.channelName}`" width="440px">
      <div class="modal-hint">为产品在该渠道配置展示标签（可多选）</div>
      <FormItem label="展示标签">
        <div class="tag-checkbox-group">
          <label v-for="opt in TAG_OPTIONS" :key="opt.value" class="tag-checkbox-item"
            :class="{ 'is-active': tagForm.selectedTags.includes(opt.value) }">
            <input type="checkbox" :value="opt.value" :checked="tagForm.selectedTags.includes(opt.value)"
              @change="toggleTagSelection(opt.value)" />
            <span class="tag-dot" :style="{ background: opt.color }"></span>
            {{ opt.label }}
          </label>
        </div>
      </FormItem>
      <FormItem label="是否置顶">
        <label class="au-switch">
          <input type="checkbox" :checked="tagForm.pinnedFlag === 'TRUE'"
            @change="(e) => tagForm.pinnedFlag = (e.target as HTMLInputElement).checked ? 'TRUE' : 'FALSE'">
          <span class="au-switch__slider"></span>
        </label>
      </FormItem>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showTagModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSaveTag">保存配置</button>
      </template>
    </Modal>

    <!-- 货架配置弹窗 -->
    <Modal v-model:open="showConfigModal" :title="`货架配置 · ${configChannelCode}`" width="520px">
      <div class="form-row">
        <label class="form-label">推荐位总数量</label>
        <div style="display:flex; align-items:center; gap:8px;">
          <input v-model.number="configData.recommendSlots" type="number" class="modal-input" style="width: 80px;" />
          <span class="form-hint">个</span>
        </div>
      </div>
      <div class="form-row">
        <label class="form-label">默认商品排序</label>
        <select v-model="configData.sortBy" class="modal-input" style="width: 160px;">
          <option value="SALES_DESC">销量降序</option>
          <option value="RATE_DESC">利率降序</option>
          <option value="TIME_DESC">上架时间降序</option>
        </select>
      </div>
      <div class="form-divider">打标规则配置</div>
      <div class="tag-rule-list">
        <div v-for="(rule, idx) in configData.tagRules" :key="rule.tag" class="tag-rule-item"
          :class="{ active: rule.enabled }">
          <label class="tag-checkbox">
            <input type="checkbox" v-model="rule.enabled">
            <span>{{ rule.label }}</span>
          </label>
          <div style="display:flex; align-items:center; gap:6px;">
            <span class="form-hint">占用</span>
            <input v-model.number="rule.slots" type="number" class="tag-num-input" :disabled="!rule.enabled" />
            <span class="form-hint">个推荐位</span>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showConfigModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSaveConfig">保存</button>
      </template>
    </Modal>

    <!-- 白名单弹窗 -->
    <Modal v-model:open="showWhitelistModal" :title="`白名单 · ${whitelistChannelCode}`" width="520px">
      <div class="form-row">
        <div>
          <div class="form-label">允许发布</div>
        </div>
        <label class="au-switch">
          <input type="checkbox" :checked="whitelistData.allowedFlag === 'TRUE'"
            @change="(e) => whitelistData.allowedFlag = (e.target as HTMLInputElement).checked ? 'TRUE' : 'FALSE'">
          <span class="au-switch__slider"></span>
        </label>
      </div>
      <div class="form-row" style="margin-top: 16px;">
        <div>
          <div class="form-label">仅限 VIP 客户</div>
        </div>
        <label class="au-switch">
          <input type="checkbox" :checked="whitelistData.requireVipFlag === 'TRUE'"
            @change="(e) => whitelistData.requireVipFlag = (e.target as HTMLInputElement).checked ? 'TRUE' : 'FALSE'">
          <span class="au-switch__slider"></span>
        </label>
      </div>
      <div class="form-row column" style="margin-top: 20px; position: relative;">
        <div class="form-label">地域限制</div>
        <div class="region-selector">
          <span v-for="r in whitelistData.regionLimit" :key="r" class="region-tag">
            {{ r }} <span class="close" @click="toggleRegion(r)">×</span>
          </span>
          <button type="button" class="region-picker-btn" @click="showRegionDropdown = !showRegionDropdown">+
            添加地域</button>
        </div>
        <div v-if="showRegionDropdown" class="region-dropdown">
          <div class="form-hint" style="margin-bottom: 8px;">选择国内大区 (点击切换)</div>
          <div class="region-group">
            <div v-for="r in regionOptions" :key="r" class="region-option"
              :class="{ selected: whitelistData.regionLimit.includes(r) }" @click="toggleRegion(r)">
              {{ r }}
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="au-btn-ghost" type="button" @click="showWhitelistModal = false">取消</button>
        <button class="au-btn-primary" type="button" :disabled="submitting" @click="handleSaveWhitelist">保存</button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
/* 原有样式 + 标签多选样式 */
.channel-view {
  padding: 24px 0 24px 28px;
  height: calc(100vh - 60px);
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}

.au-page-header {
  flex-shrink: 0;
  padding-bottom: 16px;
  padding-right: 28px;
  margin-bottom: 16px;
  border-bottom: 1px solid var(--border, #eae7f0);
}

.rule-note {
  flex-shrink: 0;
  margin: 0 28px 12px 0;
  padding: 9px 14px;
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--text-secondary, #5a5a7a);
  background: rgba(108, 92, 231, 0.05);
  border-left: 3px solid #6c5ce7;
  border-radius: 4px;
}

.rule-note b {
  color: var(--text-primary, #23202e);
}

.layout {
  flex: 1;
  display: flex;
  min-height: 0;
}

.left-pane {
  width: 340px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  border-right: 1px solid var(--border, #eae7f0);
}

.left-search {
  padding: 0 20px 12px 0;
}

.search-input {
  width: 100%;
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--border-strong);
  border-radius: 6px;
  font-size: 13px;
  outline: none;
  box-sizing: border-box;
}

.left-filters {
  padding: 0 20px 12px 0;
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.chip-filter {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 26px;
  padding: 0 10px;
  border-radius: 13px;
  border: 1px solid transparent;
  background: transparent;
  font-size: 11.5px;
  color: var(--text-secondary);
  cursor: pointer;
}

.chip-filter.active {
  background: var(--primary-soft);
  color: var(--primary);
  font-weight: 600;
}

.left-list {
  flex: 1;
  overflow-y: auto;
  padding-right: 20px;
}

.prod-row {
  padding: 12px 0;
  border-bottom: 1px dashed var(--border);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.prod-row.active {
  background: rgba(108, 92, 231, 0.06);
  border-left: 2px solid var(--primary);
  padding-left: 8px;
}

.prod-row__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.prod-row__name {
  font-size: 13px;
  font-weight: 600;
}

.prod-row__ops {
  opacity: 0;
  transition: opacity 0.15s;
}

.prod-row:hover .prod-row__ops {
  opacity: 1;
}

.prod-row__meta {
  display: flex;
  align-items: center;
  gap: 8px;
}

.prod-row__bar {
  flex: 1;
  height: 3px;
  background: #f0ecf8;
  border-radius: 2px;
}

.prod-row__bar-fill {
  height: 100%;
  background: #3e9c77;
  transition: width 0.3s;
}

.prod-row__count {
  font-size: 11px;
}

.left-pager {
  padding: 12px 20px 12px 0;
  border-top: 1px solid var(--border);
  display: flex;
  justify-content: space-between;
}

.pager-btn {
  background: none;
  border: none;
  cursor: pointer;
  color: var(--text-secondary);
}

.right-pane {
  flex: 1;
  overflow-y: auto;
  padding: 0 28px 24px 32px;
}

.prod-header {
  padding-bottom: 20px;
  border-bottom: 1px solid var(--border);
  margin-bottom: 24px;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.prod-header__title {
  font-size: 20px;
  font-weight: 700;
  margin-bottom: 6px;
}

.prod-header__code {
  font-size: 12px;
  color: var(--text-tertiary);
  font-family: monospace;
}

.prod-header__stats {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.prod-header__actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.mini-btn {
  height: 26px;
  padding: 0 10px;
  border: 1px solid var(--border-strong);
  border-radius: 4px;
  background: var(--bg-panel, #fff);
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;
  font-family: inherit;
}

.mini-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.stat-item__label {
  font-size: 12px;
  color: var(--text-tertiary);
}

.stat-item__value {
  font-size: 22px;
  font-weight: 700;
  color: #3e9c77;
}

.channel-group {
  margin-bottom: 32px;
  border-top: 1px dashed var(--border);
  padding-top: 16px;
}

.channel-guard {
  margin-bottom: 16px;
}

.group-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 12px;
}

.group-head__chev {
  border: none;
  background: none;
  cursor: pointer;
  font-size: 10px;
  transition: transform 0.2s;
}

.group-head__chev.open {
  transform: rotate(90deg);
}

.group-head__title {
  font-size: 14px;
  font-weight: 700;
  flex: 1;
}

.group-head__count {
  font-size: 12px;
  color: var(--text-tertiary);
}

.channels-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 0;
}

.channel-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px 12px 0;
  border-bottom: 1px solid var(--border-soft);
}

.channel-item__main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.channel-item__name {
  font-size: 13px;
}

.channel-item__meta {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.channel-item__empty {
  font-size: 12px;
  color: var(--text-tertiary);
}

.channel-item__dates {
  font-size: 11px;
  color: var(--text-tertiary);
  font-variant-numeric: tabular-nums;
}

.channel-item__ops {
  display: flex;
  gap: 4px;
  opacity: 0;
  transition: opacity 0.15s;
}

.channel-item:hover .channel-item__ops {
  opacity: 1;
}

.mini-icon-btn {
  border: none;
  background: transparent;
  cursor: pointer;
  font-size: 12px;
  color: var(--text-tertiary);
}

.mini-icon-btn:hover {
  color: var(--primary);
}

/* 弹窗样式 */
.modal-input {
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--border-strong);
  border-radius: 6px;
  font-size: 13px;
  outline: none;
}

.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.form-row.column {
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
}

.form-label {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
}

.form-hint {
  font-size: 11.5px;
  color: var(--text-tertiary);
}

.modal-hint {
  padding: 8px 12px;
  background: rgba(108, 92, 231, 0.05);
  color: var(--text-secondary);
  font-size: 12px;
  border-radius: 6px;
  margin-bottom: 16px;
}

.form-divider {
  display: flex;
  align-items: center;
  margin: 24px 0 16px;
  font-size: 11px;
  font-weight: 600;
  color: var(--text-tertiary);
}

.form-divider::before,
.form-divider::after {
  content: "";
  flex: 1;
  height: 1px;
  background: var(--border);
}

.tag-rule-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.tag-rule-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  border: 1px solid var(--border);
  border-radius: 6px;
  background: var(--bg-base);
}

.tag-rule-item.active {
  background: var(--primary-soft);
  border-color: var(--primary);
}

.tag-checkbox {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-weight: 500;
  font-size: 13px;
}

.tag-num-input {
  width: 50px;
  text-align: center;
  height: 28px;
}

.tag-checkbox-group {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.tag-checkbox-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: 1px solid var(--border-strong);
  border-radius: 6px;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.15s;
}

.tag-checkbox-item input {
  display: none;
}

.tag-checkbox-item.is-active {
  border-color: var(--primary);
  background: var(--primary-soft);
  color: var(--primary);
  font-weight: 600;
}

.tag-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.region-selector {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 8px;
  border: 1px solid var(--border-strong);
  border-radius: 6px;
  min-height: 42px;
  background: #fff;
  width: 100%;
  box-sizing: border-box;
  align-items: center;
}

.region-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  background: var(--primary-soft);
  color: var(--primary);
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.region-tag .close {
  cursor: pointer;
  font-size: 14px;
  opacity: 0.6;
}

.region-picker-btn {
  border: none;
  background: none;
  color: var(--text-tertiary);
  cursor: pointer;
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 4px;
}

.region-dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  background: #fff;
  border: 1px solid var(--border-strong);
  border-radius: 6px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  padding: 12px;
  width: 100%;
  z-index: 10;
  box-sizing: border-box;
  margin-top: 4px;
}

.region-group {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.region-option {
  padding: 4px 12px;
  border: 1px solid var(--border);
  border-radius: 14px;
  font-size: 12px;
  cursor: pointer;
}

.region-option.selected {
  background: var(--primary);
  color: #fff;
  border-color: var(--primary);
}

.au-switch {
  position: relative;
  display: inline-block;
  width: 36px;
  height: 20px;
}

.au-switch input {
  opacity: 0;
  width: 0;
  height: 0;
}

.au-switch__slider {
  position: absolute;
  cursor: pointer;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: var(--border-strong);
  transition: .2s;
  border-radius: 20px;
}

.au-switch__slider:before {
  position: absolute;
  content: "";
  height: 16px;
  width: 16px;
  left: 2px;
  bottom: 2px;
  background-color: white;
  transition: .2s;
  border-radius: 50%;
}

.au-switch input:checked+.au-switch__slider {
  background-color: #3e9c77;
}

.au-switch input:checked+.au-switch__slider:before {
  transform: translateX(16px);
}
</style>
