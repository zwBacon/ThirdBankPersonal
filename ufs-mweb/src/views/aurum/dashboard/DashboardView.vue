<script setup lang="ts">
import { onMounted } from 'vue'
import { useMessage } from '@/composables/useMessage'
import TrendChart from './components/TrendChart.vue'
import PieChart from './components/PieChart.vue'
import TransactionTable from './components/TransactionTable.vue'
import SystemStatus from './components/SystemStatus.vue'
import TodoList from './components/TodoList.vue'
import QuickActions from './components/QuickActions.vue'

const { info: showToast } = useMessage()

function animateNumbers() {
  const els = document.querySelectorAll('.dashboard-view [data-count]')
  els.forEach((el) => {
    const target = parseFloat(el.getAttribute('data-count') || '0')
    const dec = parseInt(el.getAttribute('data-decimals') || '0', 10)
    const pre = el.getAttribute('data-prefix') || ''
    const suf = el.getAttribute('data-suffix') || ''
    if (isNaN(target)) return

    const dur = 900
    let start: number | null = null
    const fmt = (v: number) => v.toLocaleString('en-US', { minimumFractionDigits: dec, maximumFractionDigits: dec })

    function step(ts: number) {
      if (start === null) start = ts
      const p = Math.min(1, (ts - start) / dur)
      const e = 1 - Math.pow(1 - p, 3)
      el.textContent = pre + fmt(target * e) + suf
      if (p < 1) requestAnimationFrame(step)
    }
    requestAnimationFrame(step)
  })
}

onMounted(() => {
  setTimeout(animateNumbers, 300)
})
</script>

<template>
  <div class="dashboard-view">
    <div class="dash-header">
      <div>
        <h1 class="page-title">经营驾驶舱</h1>
        <p class="page-sub">早上好，张三 · 今天是 2026年8月30日 星期日</p>
      </div>
      <div class="view-switcher" role="tablist">
        <button class="vs-btn active" @click="showToast('已切换至「数据总览」视图')">总览</button>
        <button class="vs-btn" @click="showToast('已切换至「趋势分析」视图')">趋势分析</button>
        <button class="vs-btn" @click="showToast('已切换至「风险预警」视图')">风险预警 <span class="badge alert">2</span></button>
        <button class="vs-btn" @click="showToast('已切换至「待办任务」视图')">待办任务 <span class="badge warn">5</span></button>
        <button class="vs-btn" @click="showToast('已切换至「系统监控」视图')">系统监控</button>
      </div>
    </div>

    <section class="kpi-row" aria-label="核心经营指标">
      <div class="kpi-item">
        <div class="kpi-label"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
            stroke-linecap="round">
            <path d="M3 7h18M3 12h18M3 17h18" />
          </svg>总存款规模</div>
        <div class="kpi-value num" data-count="1286.5" data-decimals="1" data-prefix="¥ " data-suffix="亿">¥ 1,286.5亿
        </div>
        <div class="kpi-sub-row"><span class="kpi-change up"><svg viewBox="0 0 8 8">
              <path d="M4 1.2l3.2 5.4H.8z" fill="currentColor" />
            </svg>12.8%</span><span class="kpi-sub">较上月</span></div>
      </div>
      <div class="kpi-item">
        <div class="kpi-label"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
            stroke-linecap="round">
            <circle cx="9" cy="8" r="3.6" />
            <path d="M3 19a6 6 0 0 1 12 0" />
          </svg>活跃客户数</div>
        <div class="kpi-value num" data-count="368942" data-decimals="0">368,942</div>
        <div class="kpi-sub-row"><span class="kpi-change up"><svg viewBox="0 0 8 8">
              <path d="M4 1.2l3.2 5.4H.8z" fill="currentColor" />
            </svg>8.3%</span><span class="kpi-sub">较上月</span></div>
      </div>
      <div class="kpi-item">
        <div class="kpi-label"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
            stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 3l7.5 4.3v9.4L12 21l-7.5-4.3V7.3L12 3z" />
          </svg>在售产品数</div>
        <div class="kpi-value num" data-count="1286" data-decimals="0">1,286</div>
        <div class="kpi-sub-row"><span class="kpi-change up"><svg viewBox="0 0 8 8">
              <path d="M4 1.2l3.2 5.4H.8z" fill="currentColor" />
            </svg>5.2%</span><span class="kpi-sub">较上月</span></div>
      </div>
      <div class="kpi-item">
        <div class="kpi-label"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
            stroke-linecap="round">
            <path d="M4 4v15.2h15.6" />
            <path d="M7.4 14.6l3.4-4.2 2.9 2.4 4.5-5.6" />
          </svg>今日交易额</div>
        <div class="kpi-value num" data-count="87.6" data-decimals="1" data-prefix="¥ " data-suffix="亿">¥ 87.6亿</div>
        <div class="kpi-sub-row"><span class="kpi-change up"><svg viewBox="0 0 8 8">
              <path d="M4 1.2l3.2 5.4H.8z" fill="currentColor" />
            </svg>3.7%</span><span class="kpi-sub">较昨日</span></div>
      </div>
    </section>

    <section class="charts-row">
      <TrendChart />
      <PieChart />
    </section>

    <TransactionTable />

    <section class="helper-grid">
      <SystemStatus />
      <TodoList />
      <QuickActions />
    </section>

    <footer class="footer">
      <p>© 2026 AURUM 云盾银行管理系统 · 金融科技部</p>
      <div class="certs">
        <span class="cert"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
            stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 3.2l6.8 2.9v4.8c0 4.3-2.9 7.3-6.8 8.7-3.9-1.4-6.8-4.4-6.8-8.7V6.1l6.8-2.9z" />
            <path d="M9.3 11.9l2 2 3.4-3.7" />
          </svg>PCI DSS</span>
        <span class="cert"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"
            stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 3.2l6.8 2.9v4.8c0 4.3-2.9 7.3-6.8 8.7-3.9-1.4-6.8-4.4-6.8-8.7V6.1l6.8-2.9z" />
            <path d="M9.3 11.9l2 2 3.4-3.7" />
          </svg>ISO 27001</span>
      </div>
    </footer>
  </div>
</template>

<style scoped>
/* 方案 B §7：仅驾驶舱用 32px 网格背景；用 ::before + isolation 不影响 DOM */
.dashboard-view {
  width: 100%;
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px 0;
  position: relative;
  isolation: isolate;
}

.dashboard-view::before {
  content: '';
  position: absolute;
  inset: 0;
  z-index: -1;
  pointer-events: none;
  background-image:
    repeating-linear-gradient(0deg, transparent, transparent 31px, rgba(107, 63, 191, 0.04) 31px, rgba(107, 63, 191, 0.04) 32px),
    repeating-linear-gradient(90deg, transparent, transparent 31px, rgba(107, 63, 191, 0.04) 31px, rgba(107, 63, 191, 0.04) 32px);
  border-radius: 12px;
  mask-image: radial-gradient(ellipse at 50% 0%, #000 30%, transparent 85%);
  -webkit-mask-image: radial-gradient(ellipse at 50% 0%, #000 30%, transparent 85%);
}

.dash-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  flex-wrap: wrap;
  gap: 14px;
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: -.02em;
  line-height: 1.2;
  color: var(--text-primary);
}

/* 方案 B §7：驾驶舱标题旁 120px × 2px 紫金渐变科技线（伪元素，不改 DOM） */
.page-title::after {
  content: '';
  display: inline-block;
  vertical-align: middle;
  width: 120px;
  height: 2px;
  margin-left: 16px;
  background: linear-gradient(90deg, var(--accent-gold), var(--primary), transparent);
  border-radius: 1px;
}

.page-sub {
  font-size: 12px;
  color: var(--text-secondary);
  margin-top: 3px;
}

/* 视图切换：去玻璃态，用 subtle + border；active 用面板色 + 去阴影 */
.view-switcher {
  display: flex;
  gap: 3px;
  padding: 3px;
  border-radius: 10px;
  background: var(--bg-subtle);
  border: 1px solid var(--border);
}

.vs-btn {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 5px 12px;
  border-radius: 7px;
  font-size: 11.5px;
  font-weight: 500;
  color: var(--text-secondary);
  transition: all var(--transition);
  background: none;
  border: 1px solid transparent;
  cursor: pointer;
}

.vs-btn:hover {
  color: var(--primary);
  background: var(--primary-soft);
}

.vs-btn.active {
  background: var(--bg-panel);
  color: var(--primary);
  font-weight: 600;
  border-color: var(--border-strong);
}

.vs-btn .badge {
  font-size: 9px;
  font-weight: 700;
  padding: 1px 5px;
  border-radius: 999px;
  line-height: 1.2;
}

.vs-btn .badge.warn {
  background: var(--warning-soft);
  color: var(--warning);
}

.vs-btn .badge.alert {
  background: var(--danger-soft);
  color: var(--danger);
}

.kpi-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 0;
  margin-bottom: 24px;
  padding-bottom: 18px;
  border-bottom: 1px solid var(--border);
}

.kpi-item {
  padding: 10px 18px 10px 0;
  border-right: 1px solid var(--border);
  animation: rise .6s backwards;
}

.kpi-item:first-child {
  padding-left: 0;
}

.kpi-item:last-child {
  border-right: none;
  padding-right: 0;
}

.kpi-label {
  font-size: 11px;
  font-weight: 500;
  color: var(--text-secondary);
  letter-spacing: .2px;
  margin-bottom: 5px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.kpi-label svg {
  width: 12px;
  height: 12px;
  color: var(--primary);
}

/* 方案 B §7：KPI 数字在浅底上做内阴影微光，不是外发光 */
.kpi-value {
  font-size: 26px;
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: -.4px;
  line-height: 1.15;
  font-family: 'Aeonik', 'Outfit', sans-serif;
  text-shadow: 0 1px 0 rgba(255, 255, 255, 0.6);
}

.kpi-sub-row {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-top: 5px;
  flex-wrap: wrap;
}

.kpi-change {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 10.5px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 999px;
}

.kpi-change svg {
  width: 6px;
  height: 6px;
}

.kpi-change.up {
  background: var(--success-soft);
  color: var(--success);
}

.kpi-sub {
  font-size: 10.5px;
  color: var(--text-tertiary);
}

@keyframes rise {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
}

.num {
  font-variant-numeric: tabular-nums;
}

.charts-row {
  display: flex;
  gap: 24px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.helper-grid {
  display: grid;
  grid-template-columns: 1fr 1.6fr 1.2fr;
  gap: 16px;
  margin-bottom: 24px;
}

.footer {
  margin-top: 22px;
  padding-top: 14px;
  border-top: 1px solid var(--border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}

.footer p {
  font-size: 10px;
  color: var(--text-tertiary);
}

.certs {
  display: flex;
  gap: 5px;
  flex-wrap: wrap;
}

.cert {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 8px;
  border-radius: 999px;
  background: var(--bg-subtle);
  font-size: 9px;
  color: var(--text-secondary);
  font-weight: 600;
  border: 1px solid var(--border);
}

.cert svg {
  width: 10px;
  height: 10px;
  color: var(--primary);
}

/* 响应式 */
@media (max-width: 1280px) {
  .kpi-row {
    grid-template-columns: repeat(2, 1fr);
    gap: 10px 0;
  }

  .kpi-item {
    border-right: none;
    border-bottom: 1px solid var(--border);
    padding: 10px 6px;
  }

  .kpi-item:last-child {
    border-bottom: none;
  }

  .helper-grid {
    grid-template-columns: 1fr 1fr;
  }

  .helper-grid> :last-child {
    grid-column: span 2;
  }
}

@media (max-width: 768px) {
  .kpi-row {
    grid-template-columns: 1fr;
  }

  .kpi-item {
    border-bottom: 1px solid var(--border);
  }

  .page-title {
    font-size: 19px;
  }

  .page-title::after {
    width: 80px;
    margin-left: 10px;
  }

  .helper-grid {
    grid-template-columns: 1fr;
  }

  .helper-grid> :last-child {
    grid-column: span 1;
  }

  .dash-header {
    flex-direction: column;
    align-items: flex-start;
  }
}

/* 打印：去装饰 */
@media print {

  .dashboard-view::before,
  .page-title::after,
  .view-switcher {
    display: none !important;
  }

  .kpi-value {
    text-shadow: none !important;
  }
}
</style>
