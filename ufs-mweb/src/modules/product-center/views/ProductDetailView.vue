<script setup lang="ts">
// [重写] P4 产品详情 · 8 Tab（PAGE_SPEC v1.0.2 P4）
// 变更（v2.0.0）：
//   ① 6 Tab → 8 Tab（basic/compliance/deposit/pricing/fee/issue-shelf/lifecycle/versions）
//   ② 顶部特性集补录按钮（若任一特性集缺失）
//   ③ 顶部按钮由 allowedActions 驱动
//   ④ 导出模板列通过 exportTemplate 拉取
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useMessage } from '@/composables/useMessage'
import { useDict } from '@/composables/useDict'
import { normalizeFlags } from '@/utils/flag'
import { useProductState } from '@/modules/product-center/composables/useProductState'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import {
  productApi,
  rateApi,
  feeApi,
  versionApi,
} from '@/modules/product-center/api/product-center'
import type {
  ProductFullDetail,
  ProductRateDetail,
  ProductFeeConfig,
  ProductVersion,
} from '@/modules/product-center/types'
import type { AllowedAction } from '@/modules/product-center/types/v2'
import { formatAmount, formatDateTime, formatRate, formatTerm } from '@/utils/format'
import Loading from '@/components/Loading.vue'
import ErrorState from '@/components/ErrorState.vue'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag from '@/components/aurum/StatusTag.vue'
import Tabs from '@/components/Tabs.vue'
import ProductStateCell from '@/modules/product-center/components/ProductStateCell.vue'
import LifecycleTimeline from '@/modules/product-center/components/LifecycleTimeline.vue'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'
import type { AppError } from '@/types/api'

const route = useRoute()
const router = useRouter()
const { success: toastSuccess, error: toastError } = useMessage()

const productId = computed(() => String(route.params.id || ''))

/* ==================== 顶部状态卡（状态由接口给出，动作走统一动作接口） ==================== */
const { state, loading: stateLoading, enabledActions, reload: reloadState } = useProductState(productId)
const { submitting: actionSubmitting, guardErrors, run } = useProductAction()

/**
 * 统一动作分发：POST /v2/products/{id}/actions/{code}
 * 入口只来自 allowedActions，不判断阶段
 */
async function onAction(action: AllowedAction) {
  if (action.code === 'initiate-correction') {
    router.push({ name: 'product-correction', params: { id: productId.value } })
    return
  }
  if (action.code === 'initiate-change') {
    router.push({ name: 'product-change' })
    return
  }
  const res = await run(productId.value, action, { expectedVersion: state.value?.version })
  if (!res.ok) return
  await reloadState()
  await loadDetail()
}

/* ==================== 编辑草稿 ==================== */
function goEditDraft() {
  router.push({ name: 'product-create', query: { id: productId.value } })
}

/** 是否草稿产品（后端 approvalStatus=DRAFT 时可续编） */
const isDraft = computed(() => String(detail.value?.basic?.approvalStatus ?? '') === 'DRAFT')

/* ==================== 主数据 ==================== */
const loading = ref(false)
const error = ref<AppError | null>(null)
const detail = ref<ProductFullDetail | null>(null)

/* ==================== Tab 懒加载数据 ==================== */
const activeTab = ref('basic')
const rateDetail = ref<ProductRateDetail | null>(null)
const feeConfig = ref<ProductFeeConfig | null>(null)
const versions = ref<ProductVersion[]>([])
const tabLoading = ref<Record<string, boolean>>({
  basic: false,
  compliance: false,
  deposit: false,
  pricing: false,
  fee: false,
  'issue-shelf': false,
  versions: false,
})

/* ==================== 状态机动作 ==================== */
// 动作按钮只来自 state.allowedActions，前端不维护动作码

/* ==================== 8 Tab 定义 ==================== */
const tabs = [
  { key: 'basic', label: '基础信息' },
  { key: 'compliance', label: '合规风险' },
  { key: 'deposit', label: '存款要素' },
  { key: 'pricing', label: '利率定价' },
  { key: 'fee', label: '费用配置' },
  { key: 'issue-shelf', label: '发行与上下架' },
  { key: 'lifecycle', label: '生命周期时间线' },
  { key: 'versions', label: '版本记录' },
]

/* ==================== 加载主详情 ==================== */
async function loadDetail() {
  loading.value = true
  error.value = null
  try {
    const res = await productApi.fullDetail(productId.value)
    // v1 布尔字段为 'TRUE'/'FALSE' 字符串，统一归一化，模板可直接布尔判断
    detail.value = res.data ? normalizeFlags(res.data) : null
  } catch (e) {
    error.value = e as AppError
    detail.value = null
  } finally {
    loading.value = false
  }
}

/* ==================== Tab 懒加载 ==================== */
async function loadTabData(tab: string) {
  if (!productId.value) return
  if (tab === 'pricing' && !rateDetail.value && !tabLoading.value.pricing) {
    tabLoading.value.pricing = true
    try {
      const res = await rateApi.getByProduct(productId.value)
      rateDetail.value = res.data ?? null
    } catch {
      rateDetail.value = null
    } finally {
      tabLoading.value.pricing = false
    }
  } else if (tab === 'fee' && !feeConfig.value && !tabLoading.value.fee) {
    tabLoading.value.fee = true
    try {
      const res = await feeApi.getByProduct(productId.value)
      feeConfig.value = res.data ?? null
    } catch {
      feeConfig.value = null
    } finally {
      tabLoading.value.fee = false
    }
  } else if (tab === 'versions' && versions.value.length === 0 && !tabLoading.value.versions) {
    tabLoading.value.versions = true
    try {
      const res = await versionApi.listByProduct(productId.value)
      versions.value = res.data ?? []
    } catch {
      versions.value = []
    } finally {
      tabLoading.value.versions = false
    }
  }
}

function onTabChange(tab: string) {
  activeTab.value = tab
  void loadTabData(tab)
}

/* ==================== 字典（文案统一来自后端） ==================== */
const productTypeDict = useDict('PRODUCT_TYPE')
const riskLevelDict = useDict('RISK_LEVEL')

/* ==================== 产品参数入口（替代原特性集补录）==================== */
function goProductParam() {
  router.push({ name: 'product-param' })
}


/* ==================== 初始化 ==================== */
onMounted(() => {
  void loadDetail()
})
</script>

<template>
  <div class="au-page detail-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-list' })">产品列表</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">{{ detail?.basic.productName ?? '产品详情' }}</span>
      </nav>
      <div class="au-actions">
        <button class="au-btn-ghost" type="button" @click="goProductParam">
          产品参数
        </button>
        <button v-if="isDraft" class="au-btn-ghost" type="button"
          @click="goEditDraft">
          编辑草稿
        </button>
        <!-- 动作由后端 allowedActions 下发，统一走 POST /v2/products/{id}/actions/{code} -->
        <button v-for="a in enabledActions" :key="a.code" class="au-btn-ghost" type="button"
          :disabled="actionSubmitting" :title="a.message || a.reasonCode || ''" @click="onAction(a)">
          {{ a.label }}
        </button>
      </div>
    </header>

    <Loading v-if="loading" text="加载产品详情…" />
    <ErrorState v-else-if="error" :error="error" @retry="loadDetail" />
    <template v-else-if="detail">
      <!-- 顶部摘要条 -->
      <section class="summary">
        <div class="summary__main">
          <h1 class="summary__title">{{ detail.basic.productName }}</h1>
          <div class="summary__meta">
            <span class="summary__code">{{ detail.basic.productCode }}</span>
            <StatusTag theme="info">
              {{ productTypeDict.labelOf(detail.basic.productType) }}
            </StatusTag>
          </div>
        </div>
        <div class="summary__kpi">
          <div class="summary__kpi-item">
            <span class="summary__kpi-label">风险等级</span>
            <span class="summary__kpi-value">
              {{ detail.basic.riskLevel }} · {{ riskLevelDict.labelOf(detail.basic.riskLevel) }}
            </span>
          </div>
          <div class="summary__kpi-item">
            <span class="summary__kpi-label">期限</span>
            <span class="summary__kpi-value">
              {{ formatTerm(detail.basic.termValue, detail.basic.termUnit) }}
            </span>
          </div>
          <div class="summary__kpi-item">
            <span class="summary__kpi-label">起存金额</span>
            <span class="summary__kpi-value">{{ formatAmount(detail.basic.minAmount) }}</span>
          </div>
        </div>
      </section>

      <!-- 状态卡：生命周期 / 审批 / 上下架 / 渠道 / 期次 / 额度 -->
      <section class="state-card">
        <ProductStateCell
          :state="state"
          :loading="stateLoading"
          show-blocking
          @action="onAction"
        />
        <GuardErrorAlert
          v-if="guardErrors.length"
          :errors="guardErrors"
          title="动作前置条件未满足"
          class="state-card__guard"
        />
      </section>

      <!-- Tab 切换 -->
      <Tabs :model-value="activeTab" :tabs="tabs" @change="onTabChange" />

      <!-- ============ Tab 1：基础信息 ============ -->
      <div v-if="activeTab === 'basic'" class="tab-pane">
        <h2 class="pane-title">基础信息</h2>
        <div class="info-grid">
          <div class="info-item"><span>产品编码</span><b>{{ detail.basic.productCode }}</b></div>
          <div class="info-item"><span>产品全称</span><b>{{ detail.basic.productName }}</b></div>
          <div class="info-item"><span>产品简称</span><b>{{ detail.basic.productShortName || '-' }}</b></div>
          <div class="info-item"><span>英文名称</span><b>{{ detail.basic.productNameEn || '-' }}</b></div>
          <div class="info-item"><span>产品大类</span><b>{{ detail.basic.productCategory }}</b></div>
          <div class="info-item">
            <span>产品子类</span>
            <b>{{ productTypeDict.labelOf(detail.basic.productType) }}</b>
          </div>
          <div class="info-item"><span>币种</span><b>{{ detail.basic.currencyCode }}</b></div>
          <div class="info-item"><span>销售区域</span><b>{{ detail.basic.salesRegion || '-' }}</b></div>
          <div class="info-item"><span>客群定位</span><b>{{ detail.basic.customerSegment || '-' }}</b></div>
          <div class="info-item">
            <span>是否保本</span>
            <b>{{ detail.basic.isCapitalGuaranteed ? '保本' : '非保本' }}</b>
          </div>
          <div class="info-item">
            <span>是否热门</span>
            <b>{{ detail.basic.isHot ? '是' : '否' }}</b>
          </div>
          <div class="info-item">
            <span>是否推荐</span>
            <b>{{ detail.basic.isRecommended ? '是' : '否' }}</b>
          </div>
          <div class="info-item full"><span>产品摘要</span><b>{{ detail.basic.summary || '-' }}</b></div>
          <div class="info-item full"><span>产品详情</span><b class="multiline">{{ detail.basic.detailText || '-' }}</b>
          </div>
          <div class="info-item"><span>来源模板</span><b>{{ detail.basic.templateName || '-' }}</b></div>
          <div class="info-item"><span>审批流编码</span><b>{{ detail.basic.approvalFlowCode || '-' }}</b></div>
          <div class="info-item"><span>创建时间</span><b>{{ formatDateTime(detail.basic.createdAt) }}</b></div>
          <div class="info-item"><span>更新时间</span><b>{{ formatDateTime(detail.basic.updatedAt) }}</b></div>
        </div>

        <!-- 生命周期时间线（只读，来自事件接口） -->
        <LifecycleTimeline class="basic-lifecycle" :product-id="productId" />
      </div>

      <!-- ============ Tab 2：合规风险 ============ -->
      <div v-else-if="activeTab === 'compliance'" class="tab-pane">
        <h2 class="pane-title">合规风险</h2>
        <EmptyState v-if="!detail.compliance" title="合规风险特性集未填写" />
        <div v-else class="info-grid">
          <div class="info-item">
            <span>现金管理类</span><b>{{ detail.compliance.isCashManagement ? '是' : '否' }}</b>
          </div>
          <div class="info-item">
            <span>净值型</span><b>{{ detail.compliance.isNavBased ? '是' : '否' }}</b>
          </div>
          <div class="info-item"><span>风险评定日期</span><b>{{ detail.compliance.riskAssessDate || '-' }}</b></div>
          <div class="info-item">
            <span>私行专属</span><b>{{ detail.compliance.isPrivateBankOnly ? '是' : '否' }}</b>
          </div>
          <div class="info-item"><span>会计核算类别</span><b>{{ detail.compliance.accountingCategoryCode || '-' }}</b></div>
          <div class="info-item">
            <span>表内核算</span><b>{{ detail.compliance.isOnBalanceSheet ? '是' : '否' }}</b>
          </div>
          <div class="info-item"><span>信息披露频率</span><b>{{ detail.compliance.disclosureFrequency || '-' }}</b></div>
          <div class="info-item"><span>反洗钱风险</span><b>{{ detail.compliance.amlRiskLevel || '-' }}</b></div>
          <div class="info-item">
            <span>纳入存款保险</span><b>{{ detail.compliance.isDepositInsurance ? '是' : '否' }}</b>
          </div>
          <div class="info-item">
            <span>纳入理财登记</span><b>{{ detail.compliance.isWealthRegistration ? '是' : '否' }}</b>
          </div>
          <div class="info-item">
            <span>业务有效</span><b>{{ detail.compliance.productActiveFlag ? '是' : '否' }}</b>
          </div>
          <div class="info-item"><span>投资方向</span><b>{{ detail.compliance.investmentDirection || '-' }}</b></div>
          <div class="info-item"><span>投资范围</span><b>{{ detail.compliance.investmentScope || '-' }}</b></div>
          <div class="info-item"><span>结构复杂性</span><b>{{ detail.compliance.structureComplexity || '-' }}</b></div>
          <div class="info-item"><span>合规负责人</span><b>{{ detail.compliance.complianceOfficerName || '-' }}</b></div>
          <div class="info-item"><span>业务风险等级</span><b>{{ detail.compliance.riskLevelBiz || '-' }}</b></div>
          <div class="info-item">
            <span>需双人复核</span><b>{{ detail.compliance.requireDoubleReview ? '是' : '否' }}</b>
          </div>
          <div class="info-item"><span>监管报送类型</span><b>{{ detail.compliance.regulatoryReportType || '-' }}</b></div>
          <div class="info-item">
            <span>需适当性评估</span><b>{{ detail.compliance.needSuitabilityAssessment ? '是' : '否' }}</b>
          </div>
          <div class="info-item full"><span>风险揭示</span><b class="multiline">{{ detail.compliance.riskStatement || '-'
          }}</b></div>
          <div class="info-item full"><span>特别说明</span><b class="multiline">{{ detail.compliance.specialNote || '-'
          }}</b></div>
        </div>
      </div>

      <!-- ============ Tab 3：存款要素 ============ -->
      <div v-else-if="activeTab === 'deposit'" class="tab-pane">
        <h2 class="pane-title">存款要素</h2>
        <EmptyState v-if="!detail.deposit" title="存款要素特性集未填写" />
        <div v-else class="info-grid">
          <div class="info-item"><span>存款类型</span><b>{{ detail.deposit.depositType || '-' }}</b></div>
          <div class="info-item"><span>期限品种</span><b>{{ detail.deposit.depositTermVariety || '-' }}</b></div>
          <div class="info-item"><span>利率类型</span><b>{{ detail.deposit.rateType || '-' }}</b></div>
          <div class="info-item"><span>执行利率</span><b>{{ formatRate(detail.deposit.execRate) }}</b></div>
          <div class="info-item"><span>计息方式</span><b>{{ detail.deposit.interestCalcMode || '-' }}</b></div>
          <div class="info-item"><span>付息方式</span><b>{{ detail.deposit.interestPayMode || '-' }}</b></div>
          <div class="info-item"><span>提前支取规则</span><b>{{ detail.deposit.earlyWithdrawRule || '-' }}</b></div>
          <div class="info-item"><span>凭证类型</span><b>{{ detail.deposit.certificateType || '-' }}</b></div>
          <div class="info-item">
            <span>可提前支取</span><b>{{ detail.deposit.isEarlyWithdraw ? '是' : '否' }}</b>
          </div>
          <div class="info-item">
            <span>可部分支取</span><b>{{ detail.deposit.isPartialWithdraw ? '是' : '否' }}</b>
          </div>
          <div class="info-item">
            <span>可转让</span><b>{{ detail.deposit.isTransferable ? '是' : '否' }}</b>
          </div>
          <div class="info-item">
            <span>可质押</span><b>{{ detail.deposit.isPledgeable ? '是' : '否' }}</b>
          </div>
          <div class="info-item">
            <span>自动转存</span><b>{{ detail.deposit.isAutoRenew ? '是' : '否' }}</b>
          </div>
          <div class="info-item">
            <span>大额存单</span><b>{{ detail.deposit.isLargeCertificate ? '是' : '否' }}</b>
          </div>
          <div class="info-item"><span>外汇账户类型</span><b>{{ detail.deposit.fxAccountType || '-' }}</b></div>
        </div>
      </div>

      <!-- ============ Tab 4：利率定价 ============ -->
      <div v-else-if="activeTab === 'pricing'" class="tab-pane">
        <h2 class="pane-title">利率定价</h2>
        <Loading v-if="tabLoading.pricing" />
        <EmptyState v-else-if="!rateDetail?.rateConfig" title="利率配置未设置" />
        <template v-else>
          <div class="info-grid">
            <div class="info-item"><span>利率类型</span><b>{{ rateDetail.rateConfig.rateType }}</b></div>
            <div class="info-item"><span>基础利率</span><b>{{ formatRate(rateDetail.rateConfig.baseRate) }}</b></div>
            <div class="info-item"><span>计息方式</span><b>{{ rateDetail.rateConfig.interestCalcMode }}</b></div>
            <div class="info-item"><span>计息基础天数</span><b>{{ rateDetail.rateConfig.interestBaseDays }}</b></div>
            <div class="info-item"><span>资产收益率</span><b>{{ formatRate(rateDetail.rateConfig.assetYieldRate) }}</b></div>
            <div class="info-item"><span>审批状态</span><b>{{ rateDetail.rateConfig.approvalStatus }}</b></div>
          </div>

          <h3 class="sub-title">阶梯利率</h3>
          <table v-if="rateDetail.tiers.length > 0" class="data-table">
            <thead>
              <tr>
                <th>期限</th>
                <th>金额区间</th>
                <th>执行利率</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="t in rateDetail.tiers" :key="t.id">
                <td>{{ t.termLabel || t.termKey }}</td>
                <td>{{ t.amountMin }} ~ {{ t.amountMax || '不封顶' }}</td>
                <td>{{ formatRate(t.rate) }}</td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-else title="无阶梯利率" />

          <h3 class="sub-title">定价策略</h3>
          <table v-if="rateDetail.strategies.length > 0" class="data-table">
            <thead>
              <tr>
                <th>策略</th>
                <th>调整方式</th>
                <th>调整值</th>
                <th>启用</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="s in rateDetail.strategies" :key="s.id">
                <td>{{ s.strategyName }}</td>
                <td>{{ s.adjustType === 'ADD' ? '加息' : '减息' }}</td>
                <td>{{ s.adjustValue }}</td>
                <td>{{ s.enabledFlag ? '是' : '否' }}</td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-else title="无定价策略" />
        </template>
      </div>

      <!-- ============ Tab 5：费用配置 ============ -->
      <div v-else-if="activeTab === 'fee'" class="tab-pane">
        <h2 class="pane-title">费用配置</h2>
        <Loading v-if="tabLoading.fee" />
        <template v-else>
          <h3 class="sub-title">费用项</h3>
          <table v-if="feeConfig?.items && feeConfig.items.length > 0" class="data-table">
            <thead>
              <tr>
                <th>费用名称</th>
                <th>收费方式</th>
                <th>数值</th>
                <th>启用</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="f in feeConfig.items" :key="f.id">
                <td>{{ f.feeName }}</td>
                <td>{{ f.feeMode === 'FIXED' ? '固定金额' : '按比例' }}</td>
                <td>{{ f.feeValue }}</td>
                <td>{{ f.enabledFlag ? '是' : '否' }}</td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-else title="无费用项" />

          <h3 class="sub-title">费用减免</h3>
          <table v-if="feeConfig?.waivers && feeConfig.waivers.length > 0" class="data-table">
            <thead>
              <tr>
                <th>减免名称</th>
                <th>适用范围</th>
                <th>折扣比例</th>
                <th>启用</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="w in feeConfig.waivers" :key="w.id">
                <td>{{ w.waiverName }}</td>
                <td>{{ w.applyScope }}</td>
                <td>{{ w.discountRatio }}</td>
                <td>{{ w.enabledFlag ? '是' : '否' }}</td>
              </tr>
            </tbody>
          </table>
          <EmptyState v-else title="无费用减免" />

          <h3 class="sub-title">费用上限</h3>
          <EmptyState v-if="!feeConfig?.cap" title="未设置费用上限" />
          <div v-else class="info-grid">
            <div class="info-item">
              <span>单笔上限</span>
              <b>{{ feeConfig.cap.singleMaxEnabled ? feeConfig.cap.singleMax : '未限制' }}</b>
            </div>
            <div class="info-item">
              <span>年度上限</span>
              <b>{{ feeConfig.cap.yearMaxEnabled ? feeConfig.cap.yearMax : '未限制' }}</b>
            </div>
            <div class="info-item">
              <span>客户上限</span>
              <b>{{ feeConfig.cap.customerMaxEnabled ? feeConfig.cap.customerMax : '未限制' }}</b>
            </div>
          </div>
        </template>
      </div>

      <!-- ============ Tab 6：发行与上下架 ============ -->
      <div v-else-if="activeTab === 'issue-shelf'" class="tab-pane">
        <h2 class="pane-title">发行与上下架</h2>
        <h3 class="sub-title">发行批次</h3>
        <table v-if="detail.issueAndShelf.issues.length > 0" class="data-table">
          <thead>
            <tr>
              <th>批次编码</th>
              <th>批次名称</th>
              <th>发行金额</th>
              <th>已认购</th>
              <th>发行状态</th>
              <th>募集期</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="iss in detail.issueAndShelf.issues" :key="iss.id">
              <td>{{ iss.issueCode }}</td>
              <td>{{ iss.issueName }}</td>
              <td>{{ formatAmount(iss.issueAmount) }}</td>
              <td>{{ formatAmount(iss.subscribedAmount) }}</td>
              <td>{{ iss.issueStatus }}</td>
              <td>{{ iss.raiseStartDate }} ~ {{ iss.raiseEndDate }}</td>
            </tr>
          </tbody>
        </table>
        <EmptyState v-else title="无发行批次" />

        <h3 class="sub-title">上下架记录</h3>
        <table v-if="detail.issueAndShelf.shelfLogs.length > 0" class="data-table">
          <thead>
            <tr>
              <th>动作</th>
              <th>渠道</th>
              <th>操作人</th>
              <th>执行时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="log in detail.issueAndShelf.shelfLogs" :key="log.id">
              <td>{{ log.actionType === 'ON_SHELF' ? '上架' : '下架' }}</td>
              <td>{{ log.channels }}</td>
              <td>{{ log.operatorName }}</td>
              <td>{{ formatDateTime(log.executedAt) }}</td>
            </tr>
          </tbody>
        </table>
        <EmptyState v-else title="无上下架记录" />
      </div>

      <!-- ============ Tab 7：生命周期（只读，来自事件接口） ============ -->
      <div v-else-if="activeTab === 'lifecycle'" class="tab-pane">
        <LifecycleTimeline :product-id="productId" />
      </div>

      <!-- ============ Tab 8：版本记录 ============ -->
      <div v-else-if="activeTab === 'versions'" class="tab-pane">
        <h2 class="pane-title">版本记录</h2>
        <Loading v-if="tabLoading.versions" />
        <EmptyState v-else-if="versions.length === 0" title="暂无版本记录" />
        <table v-else class="data-table">
          <thead>
            <tr>
              <th>版本号</th>
              <th>描述</th>
              <th>关联变更</th>
              <th>创建人</th>
              <th>创建时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="v in versions" :key="v.id">
              <td>{{ v.versionNo }}</td>
              <td>{{ v.versionDesc || '-' }}</td>
              <td>{{ v.changeId || '-' }}</td>
              <td>{{ v.createdBy }}</td>
              <td>{{ formatDateTime(v.createdAt) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </template>
  </div>
</template>

<style scoped>
.detail-view {
  padding: 32px 36px 48px;
}

/* 顶部摘要条 */
.summary {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  padding-bottom: 20px;
  margin-bottom: 20px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  flex-wrap: wrap;
}

.summary__main {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.summary__title {
  margin: 0;
  font-size: 22px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.summary__meta {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.summary__code {
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
  font-variant-numeric: tabular-nums;
}

.summary__kpi {
  display: flex;
  gap: 28px;
}

.summary__kpi-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.summary__kpi-label {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}

.summary__kpi-value {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

/* Tab 内容 */
.tab-pane {
  padding: 20px 0;
}

.pane-title {
  margin: 0 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary, #23202e);
}

.sub-title {
  margin: 20px 0 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary, #5a5a7a);
}

/* 信息网格 */
.info-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px 20px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 0;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.08));
}

.info-item.full {
  grid-column: 1 / -1;
}

.info-item span {
  font-size: 11px;
  color: var(--text-tertiary, #8a8699);
}

.info-item b {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.info-item b.multiline {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.55;
}

/* 数据表 */
.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

.data-table th {
  text-align: left;
  padding: 8px 10px;
  font-size: 11px;
  font-weight: 600;
  color: var(--text-tertiary, #8a8699);
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
}

.data-table td {
  padding: 8px 10px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.06));
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.data-table tbody tr:hover td {
  background: rgba(124, 92, 220, 0.02);
}

/* 状态卡 */
.state-card {
  padding: 14px 16px;
  margin-bottom: 16px;
  background: var(--bg-surface);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 6px;
}

/* 基础信息下方的生命周期时间线 */
.basic-lifecycle {
  margin-top: 20px;
}

@media (max-width: 900px) {
  .info-grid {
    grid-template-columns: 1fr;
  }

  .summary__kpi {
    flex-wrap: wrap;
    gap: 16px;
  }
}
</style>
