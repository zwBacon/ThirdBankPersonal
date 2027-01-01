<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { dashboardApi, type DashboardVO } from '@/productservice/api/dashboard'
import { productStatusText, productStatusType } from '@/productservice/constant/product'
import { YdLoading, YdProgress, YdTag } from '@/common/components'
import { formatDateTime } from '@/common/utils/format'

/**
 * 产品看板（《产品中心》11.11）。
 * 指标、分布与最近操作动态均由后端汇总返回，前端只做展示与占比换算，不做业务判定与补值。
 */
const loading = ref(false)
const board = ref<DashboardVO | null>(null)

const statusSum = computed(() =>
  (board.value?.statusDistribution ?? []).reduce((sum, item) => sum + Number(item.total), 0),
)
const typeSum = computed(() =>
  (board.value?.typeDistribution ?? []).reduce((sum, item) => sum + Number(item.total), 0),
)

/** 指标卡：全部取自后端汇总值（后端 long 统一字符串化，仅展示） */
const metrics = computed<{ label: string; value: string }[]>(() => {
  const data = board.value
  if (!data) return []
  return [
    { label: '产品总数', value: data.totalCount },
    { label: '本期新增', value: data.newCount },
    { label: '待审批数量', value: data.pendingApprovalCount },
    { label: '即将到期数量', value: data.expiringCount },
  ]
})

/** 占比按分布总数换算（分布为空时进度为 0）：计数为字符串，归一为数字后参与计算 */
function percentage(total: string, sum: number): number {
  const count = Number(total)
  if (sum <= 0 || Number.isNaN(count)) return 0
  return Math.round((count / sum) * 100)
}

async function load() {
  loading.value = true
  try {
    board.value = await dashboardApi.board()
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="yd-board">
    <section class="yd-card yd-board__head">
      <div>
        <h2 class="yd-board__title">产品看板</h2>
        <p class="yd-board__desc">汇总产品总量、状态与类型分布、待审批与到期情况，并展示最近操作动态。</p>
      </div>
      <button type="button" class="yd-btn" :disabled="loading" @click="load">
        {{ loading ? '刷新中…' : '刷新' }}
      </button>
    </section>

    <YdLoading :loading="loading">
      <template v-if="board">
        <section class="yd-board__metrics">
          <article v-for="metric in metrics" :key="metric.label" class="yd-card yd-board__metric">
            <p class="yd-board__metric-label">{{ metric.label }}</p>
            <p class="yd-board__metric-value">{{ metric.value }}</p>
          </article>
        </section>
        <p class="yd-board__stat">统计时间：{{ formatDateTime(board.statTime) }}</p>

        <section class="yd-board__dist">
          <article class="yd-card yd-board__panel">
            <h3 class="yd-board__panel-title">状态分布</h3>
            <ul class="yd-board__dist-list">
              <li v-for="item in board.statusDistribution" :key="item.name">
                <div class="yd-board__dist-head">
                  <YdTag :text="productStatusText(item.name)" :type="productStatusType(item.name)" />
                  <span class="yd-board__dist-count">{{ item.total }}</span>
                </div>
                <YdProgress
                  :percentage="percentage(item.total, statusSum)"
                  :status="productStatusType(item.name)"
                  :stroke-width="6"
                />
              </li>
            </ul>
            <p v-if="board.statusDistribution.length === 0" class="yd-board__empty">暂无状态分布数据</p>
          </article>

          <article class="yd-card yd-board__panel">
            <h3 class="yd-board__panel-title">类型分布</h3>
            <ul class="yd-board__dist-list">
              <li v-for="item in board.typeDistribution" :key="item.name">
                <div class="yd-board__dist-head">
                  <span class="yd-board__dist-name">{{ item.name }}</span>
                  <span class="yd-board__dist-count">{{ item.total }}</span>
                </div>
                <YdProgress
                  :percentage="percentage(item.total, typeSum)"
                  status="primary"
                  :stroke-width="6"
                />
              </li>
            </ul>
            <p v-if="board.typeDistribution.length === 0" class="yd-board__empty">暂无类型分布数据</p>
          </article>
        </section>

        <section class="yd-card yd-board__ops">
          <h3 class="yd-board__panel-title">最近操作动态</h3>
          <table class="yd-table">
            <thead>
              <tr>
                <th>操作类型</th>
                <th>操作对象</th>
                <th>操作人 ID</th>
                <th>操作时间</th>
                <th>备注</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="log in board.recentOperations" :key="log.id">
                <td>{{ log.operateType ?? '—' }}</td>
                <td>
                  <div class="yd-board__target">
                    <span>{{ log.targetName ?? '—' }}</span>
                    <span class="yd-board__target-meta">
                      {{ log.targetType ?? '—' }} / {{ log.targetId ?? '—' }}
                    </span>
                  </div>
                </td>
                <td>{{ log.operatorId ?? '—' }}</td>
                <td>{{ formatDateTime(log.operateTime) }}</td>
                <td>{{ log.remark ?? '—' }}</td>
              </tr>
              <tr v-if="board.recentOperations.length === 0">
                <td colspan="5" class="yd-board__empty">暂无操作动态</td>
              </tr>
            </tbody>
          </table>
        </section>

        <footer class="yd-board__footer">统计时间：{{ formatDateTime(board.statTime) }}</footer>
      </template>
    </YdLoading>
  </div>
</template>

<style scoped>
.yd-board {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.yd-board__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
}

.yd-board__title {
  font-size: 15px;
  font-weight: 600;
}

.yd-board__desc {
  margin-top: 4px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-board__metrics {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
}

.yd-board__metric {
  padding: 14px 16px;
}

.yd-board__metric-label {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-board__metric-value {
  margin-top: 6px;
  font-size: 22px;
  font-weight: 600;
}

.yd-board__stat {
  margin-top: 8px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: right;
}

.yd-board__dist {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 12px;
}

.yd-board__panel {
  padding: 14px 16px;
}

.yd-board__panel-title {
  margin-bottom: 12px;
  font-size: 13px;
  font-weight: 600;
}

.yd-board__dist-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.yd-board__dist-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 4px;
  font-size: 12px;
}

.yd-board__dist-name {
  color: var(--yd-text-secondary);
}

.yd-board__dist-count {
  color: var(--yd-text-primary);
  font-weight: 600;
}

.yd-board__ops {
  padding: 14px 16px;
  overflow-x: auto;
}

.yd-board__target {
  display: flex;
  flex-direction: column;
}

.yd-board__target-meta {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-board__empty {
  padding: 24px 0;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: center;
}

.yd-board__footer {
  margin-top: 4px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
  text-align: right;
}
</style>
