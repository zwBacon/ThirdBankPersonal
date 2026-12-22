<script setup lang="ts">
// 销售文件与附件管理（1 份说明书 + 9 大附件）
// 契约：GET /v2/products/{id}/sale-files
//   1+9 汇总状态与计数全部来自后端 summary，前端只展示，不自行拼接缺失清单
//   行内动作统一走 POST /v2/products/{id}/actions/{actionCode}（清单 §2.4 / §3）
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useMessage } from '@/composables/useMessage'
import { productApi } from '@/modules/product-center/api/product-center'
import { useProductState } from '@/modules/product-center/composables/useProductState'
import { useProductAction } from '@/modules/product-center/composables/useProductAction'
import type { Product } from '@/modules/product-center/types/product'
import type {
  AllowedAction,
  SaleFileItem,
  SaleFileSummary,
} from '@/modules/product-center/types/v2'
import AttachmentItemTable from '@/modules/product-center/components/AttachmentItemTable.vue'
import GuardErrorAlert from '@/modules/product-center/components/GuardErrorAlert.vue'
import EmptyState from '@/components/EmptyState.vue'

const router = useRouter()
const { warning: toastWarning } = useMessage()

/* ==================== 产品选择 ==================== */
const productList = ref<Product[]>([])
const productLoading = ref(false)
const selectedProductId = ref('')

async function loadProducts() {
  productLoading.value = true
  try {
    const res = await productApi.page({ pageNum: 1, pageSize: 200 })
    productList.value = res.records ?? []
  } catch {
    productList.value = []
  } finally {
    productLoading.value = false
  }
}

/* ==================== 1+9 汇总（只读，来自后端） ==================== */
const summary = ref<SaleFileSummary | null>(null)

function onProductChange() {
  summary.value = null
}

/* 参数版本：本轮无版本选择入口，第三轮接入后由当前期次带入 */
const currentVersionId = ref<string | undefined>(undefined)

function onSummary(s: SaleFileSummary) {
  summary.value = s
}

/* ==================== 产品状态 + 统一动作 ==================== */
/** 产品状态只用于取 expectedVersion，动作入口只来自 allowedActions */
const { state, reload: reloadState } = useProductState(selectedProductId)
const { submitting, guardErrors, run } = useProductAction()

/** 附件表整表重载标记：动作成功后自增 key，触发组件重新拉取 1+9 文件 */
const attachmentReloadKey = ref(0)

async function onItemAction(payload: { item: SaleFileItem; action: AllowedAction }) {
  const productId = selectedProductId.value
  if (!productId) return
  const { item, action } = payload

  // verify-attachment：§3 要求 itemCode / fileId / result，result 合法取值清单未定义
  if (action.code === 'verify-attachment') {
    // TODO(第三轮：verify-attachment 的 result 取值待后端下发)
    toastWarning('校验结果取值待后端下发，暂无法提交')
    return
  }

  const params: Record<string, unknown> = { itemCode: item.itemCode }
  if (item.fileId) params.fileId = item.fileId

  // waive-attachment：原因（≥10 字）+ 审批引用必填
  let reason: string | undefined
  if (action.code === 'waive-attachment') {
    const reasonInput = window.prompt(`请填写「${item.itemName}」的豁免原因（不少于 10 字）`)
    if (reasonInput === null) return
    const reasonText = reasonInput.trim()
    if (reasonText.length < 10) {
      toastWarning('豁免原因不少于 10 字，已终止')
      return
    }
    const approvalRefInput = window.prompt('请填写审批引用 approvalRef（必填）')
    if (approvalRefInput === null) return
    const approvalRef = approvalRefInput.trim()
    if (!approvalRef) {
      toastWarning('审批引用 approvalRef 不能为空，已终止')
      return
    }
    reason = reasonText
    params.reason = reasonText
    params.approvalRef = approvalRef
  }

  const res = await run(productId, action, {
    expectedVersion: state.value?.version,
    params,
    reason,
  })
  if (!res.ok) return
  await reloadState()
  attachmentReloadKey.value += 1
}

/* ==================== 初始化 ==================== */
onMounted(() => {
  void loadProducts()
})
</script>

<template>
  <div class="au-page sale-file-view">
    <header class="au-page-header">
      <nav class="au-breadcrumb">
        <a class="au-breadcrumb-link" @click="router.push({ name: 'product-board' })">产品中心</a>
        <span class="au-breadcrumb-sep">›</span>
        <span class="au-breadcrumb-current">销售文件与附件</span>
        <span class="au-breadcrumb-meta">共 {{ summary?.total ?? 0 }} 项</span>
      </nav>
      <div class="au-actions">
        <!-- TODO(第三轮：整包动作接口) sale-files 的 summary 未返回整包 allowedActions，页面没有合法动作来源，按钮保持置灰 -->
        <button class="au-btn-ghost" type="button" disabled>完整性校验</button>
        <button class="au-btn-ghost" type="button" disabled>上传补充附件</button>
        <button class="au-btn-primary" type="button" disabled>生成说明书 / 附件</button>
      </div>
    </header>

    <form class="filter-bar" @submit.prevent>
      <div class="filter-bar__field filter-bar__field--grow">
        <select v-model="selectedProductId" class="filter-input filter-select" @change="onProductChange">
          <option value="">请选择产品</option>
          <option v-for="p in productList" :key="p.id" :value="p.id">
            {{ p.productCode }} · {{ p.productName }}
          </option>
        </select>
      </div>
      <span v-if="productLoading" class="loading-hint">产品加载中…</span>
    </form>

    <div v-if="!selectedProductId" class="table-wrap">
      <EmptyState title="请先选择产品" description="选择产品后可查看 1+9 文件与逐项校验状态" />
    </div>

    <template v-else>
      <div v-if="summary" class="summary-bar">
        <span class="summary-bar__label">汇总（后端返回）</span>
        <span class="summary-bar__item">总数 {{ summary.total }}</span>
        <span class="summary-bar__item">通过 {{ summary.passed }}</span>
        <span class="summary-bar__item">未通过 {{ summary.failed }}</span>
        <span class="summary-bar__item">豁免 {{ summary.waived }}</span>
        <span class="summary-bar__item">待处理 {{ summary.pending }}</span>
      </div>

      <GuardErrorAlert v-if="guardErrors.length" :errors="guardErrors" title="动作前置条件未满足"
        class="sale-file-view__guard" />

      <div class="table-wrap">
        <AttachmentItemTable :key="attachmentReloadKey" :product-id="selectedProductId"
          :param-version-id="currentVersionId" :readonly="submitting" @action="onItemAction"
          @loaded="onSummary" />
      </div>
    </template>
  </div>
</template>

<style scoped>
.sale-file-view {
  padding: 32px 36px 40px;
  max-width: 1440px;
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  margin-bottom: 12px;
}

.filter-bar__field {
  flex: 0 0 auto;
}

.filter-bar__field--grow {
  flex: 1 1 320px;
  min-width: 260px;
}

.filter-input {
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  border-radius: 6px;
  background: var(--bg-panel, #fff);
  font-size: 13px;
  color: var(--text-primary, #23202e);
  outline: none;
  min-width: 140px;
  font-family: inherit;
}

.filter-input:focus {
  border-color: var(--primary, #6c5ce7);
  box-shadow: 0 0 0 3px var(--primary-ring, rgba(108, 92, 231, 0.12));
}

.filter-select {
  min-width: 220px;
  padding-right: 28px;
  cursor: pointer;
}

.loading-hint {
  font-size: 12px;
  color: var(--text-tertiary, #8a8699);
}

.au-actions .au-btn-ghost:disabled,
.au-actions .au-btn-primary:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.summary-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  padding: 10px 14px;
  margin-bottom: 12px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
  background: var(--bg-subtle, rgba(124, 92, 220, 0.03));
  font-size: 12.5px;
}

.summary-bar__label {
  color: var(--text-tertiary, #8a8699);
}

.summary-bar__item {
  color: var(--text-secondary, #5f5b70);
}

.table-wrap {
  margin-top: 4px;
}

.sale-file-view__guard {
  margin-bottom: 12px;
}
</style>
