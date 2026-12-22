<script setup lang="ts">
import { useMessage } from '@/composables/useMessage'
const { info: showToast } = useMessage()
</script>

<template>
  <section class="table-section">
    <div class="section-head">
      <h3 class="section-title">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
          <path d="M4 6h16M4 12h16M4 18h10" />
        </svg>
        最新交易流水
      </h3>
      <button class="section-more" @click="showToast('打开完整流水')">
        查看全部 <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <path d="M9 6l6 6-6 6" />
        </svg>
      </button>
    </div>
    <table class="data-table">
      <thead>
        <tr>
          <th>时间</th>
          <th>客户</th>
          <th>产品</th>
          <th>金额</th>
          <th>状态</th>
        </tr>
      </thead>
      <tbody>
        <tr>
          <td class="num">14:32</td>
          <td>恒信集团</td>
          <td>大额存单 3Y</td>
          <td class="amount num">¥12,800,000</td>
          <td><span class="tag tag-success">成功</span></td>
        </tr>
        <tr>
          <td class="num">13:17</td>
          <td>张明慧</td>
          <td>定期存款 1Y</td>
          <td class="amount num">¥520,000</td>
          <td><span class="tag tag-success">成功</span></td>
        </tr>
        <tr>
          <td class="num">11:45</td>
          <td>创投资本</td>
          <td>结构性存款</td>
          <td class="amount num">¥8,350,000</td>
          <td><span class="tag tag-pending">处理中</span></td>
        </tr>
        <tr>
          <td class="num">10:08</td>
          <td>李婉</td>
          <td>活期存款</td>
          <td class="amount num">¥128,000</td>
          <td><span class="tag tag-success">成功</span></td>
        </tr>
        <tr>
          <td class="num">09:52</td>
          <td>瑞丰科技</td>
          <td>大额存单 5Y</td>
          <td class="amount num">¥25,600,000</td>
          <td><span class="tag tag-danger">失败</span></td>
        </tr>
      </tbody>
    </table>
  </section>
</template>

<style scoped>
.table-section {
  margin-bottom: 24px;
  padding: 4px 0 10px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  padding: 0 2px;
}

.section-title {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-primary);
  display: flex;
  align-items: center;
  gap: 7px;
}

.section-title svg {
  width: 13px;
  height: 13px;
  color: var(--primary);
}

.section-more {
  font-size: 11px;
  color: var(--primary);
  font-weight: 500;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  transition: opacity .2s;
  background: none;
  border: none;
}

.section-more:hover {
  opacity: .7;
}

.section-more svg {
  width: 9px;
  height: 9px;
}

.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 11.5px;
}

.data-table th {
  text-align: left;
  padding: 8px 10px;
  font-weight: 600;
  color: var(--text-tertiary);
  font-size: 10px;
  text-transform: uppercase;
  letter-spacing: .4px;
  border-bottom: 1px solid var(--border-strong);
}

.data-table td {
  padding: 10px;
  border-bottom: 1px solid var(--border);
  color: var(--text-primary);
}

.data-table tr:last-child td {
  border-bottom: none;
}

.data-table tr:hover td {
  background: rgba(107, 63, 191, 0.04);
}

.num {
  font-variant-numeric: tabular-nums;
}

.amount {
  font-weight: 600;
  font-family: 'Inter', monospace;
}

.tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 10px;
  font-weight: 600;
}

.tag-success {
  background: var(--success-soft);
  color: var(--success);
}

.tag-pending {
  background: var(--warning-soft);
  color: var(--warning);
}

.tag-danger {
  background: var(--danger-soft);
  color: var(--danger);
}
</style>
