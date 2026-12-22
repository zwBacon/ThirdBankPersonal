<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'

const emit = defineEmits<{
  'navigate-login': []
}>()

interface StatItem {
  label: string
  value: number
  suffix: string
  decimals?: number
  trend: string
}

const stats = ref<StatItem[]>([
  { label: '今日处理交易', value: 12847, suffix: '笔', trend: '+12.5%' },
  { label: '在线活跃用户', value: 326, suffix: '人', trend: '+5.2%' },
  { label: '系统可用率', value: 99.97, suffix: '%', decimals: 2, trend: '+0.02%' },
])

const displayStats = ref<string[]>([])

let timer: ReturnType<typeof setInterval> | null = null

function formatDisplayValue(stat: StatItem): string {
  if (stat.decimals !== undefined) {
    return stat.value.toFixed(stat.decimals)
  }
  return stat.value.toLocaleString('zh-CN')
}

function tickStats() {
  stats.value = stats.value.map((stat) => {
    if (stat.label === '今日处理交易') {
      return { ...stat, value: stat.value + Math.floor(Math.random() * 8) + 1 }
    }
    if (stat.label === '在线活跃用户') {
      const delta = Math.floor(Math.random() * 5) - 2
      return { ...stat, value: Math.max(280, stat.value + delta) }
    }
    if (stat.label === '系统可用率') {
      const next = stat.value + (Math.random() * 0.04 - 0.02)
      return { ...stat, value: Math.min(99.99, Math.max(99.9, next)) }
    }
    return stat
  })
  displayStats.value = stats.value.map(formatDisplayValue)
}

function goLogin() {
  emit('navigate-login')
}

onMounted(() => {
  displayStats.value = stats.value.map(formatDisplayValue)
  timer = setInterval(tickStats, 3000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <div class="page welcome-page">
    <div class="glow-orbs">
      <div class="glow-orb"></div>
      <div class="glow-orb"></div>
      <div class="glow-orb"></div>
    </div>

    <div class="top-nav">
      <div class="nav-brand">
        <svg class="nav-logo" viewBox="0 0 36 36" fill="none">
          <rect x="2" y="14" width="32" height="18" rx="2" stroke="#2E0854" stroke-width="1.5" />
          <path d="M18 2L2 14h32L18 2z" stroke="#7E57C2" stroke-width="1.5" stroke-linejoin="round" />
          <line x1="10" y1="18" x2="10" y2="28" stroke="#2E0854" stroke-width="1.5" />
          <line x1="18" y1="18" x2="18" y2="28" stroke="#2E0854" stroke-width="1.5" />
          <line x1="26" y1="18" x2="26" y2="28" stroke="#2E0854" stroke-width="1.5" />
        </svg>
        <span class="nav-title">云盾银行管理系统</span>
      </div>
      <div class="nav-status">
        <span class="status-dot"></span>
        <span>系统运行正常</span>
      </div>
    </div>

    <div class="welcome-content">
      <div class="welcome-badge">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z" />
        </svg>
        全新 V3.0 · 极光架构升级
      </div>
      <h1 class="welcome-title">安全 · <span>高效</span> · 可信赖</h1>
      <p class="welcome-subtitle">新一代金融级后台管理平台，全方位守护您的每一笔交易</p>

      <div class="core-values">
        <div class="value-card">
          <div class="value-icon-box">
            <svg viewBox="0 0 24 24">
              <path d="M12 2l8 4v6c0 5.25-3.5 9.75-8 11-4.5-1.25-8-5.75-8-11V6l8-4z" />
              <path d="M9 12l2 2 4-4" />
            </svg>
          </div>
          <h3>金融级安全</h3>
          <p>采用国密算法与多重风控模型，资金流转全链路加密保护。</p>
        </div>
        <div class="value-card">
          <div class="value-icon-box">
            <svg viewBox="0 0 24 24">
              <path d="M13 2L3 14h9l-1 8 10-12h-9l1-8z" />
            </svg>
          </div>
          <h3>极致高效</h3>
          <p>分布式微服务架构，核心接口毫秒级响应，支持高并发处理。</p>
        </div>
        <div class="value-card">
          <div class="value-icon-box">
            <svg viewBox="0 0 24 24">
              <path d="M18 20V10M12 20V4M6 20v-6" />
            </svg>
          </div>
          <h3>智能分析</h3>
          <p>内置 AI 数据引擎，实时生成可视化报表，辅助精准决策。</p>
        </div>
      </div>

      <div class="data-dashboard">
        <div class="stat-card" v-for="(stat, index) in stats" :key="stat.label">
          <div class="stat-header">
            <span class="stat-label">{{ stat.label }}</span>
            <span class="stat-trend">{{ stat.trend }}</span>
          </div>
          <div class="stat-value" aria-live="polite">
            {{ displayStats[index] }}<span class="stat-suffix">{{ stat.suffix }}</span>
          </div>
          <div class="stat-chart">
            <svg viewBox="0 0 100 40" preserveAspectRatio="none">
              <defs>
                <linearGradient :id="'grad' + index" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" :stop-color="index === 1 ? 'rgba(102,187,106,0.15)' : 'rgba(126,87,194,0.15)'" />
                  <stop offset="100%" :stop-color="index === 1 ? 'rgba(102,187,106,0)' : 'rgba(126,87,194,0)'" />
                </linearGradient>
              </defs>
              <path :d="index === 0
                ? 'M0,30 L20,25 L40,28 L60,15 L80,18 L100,5 L100,40 L0,40 Z'
                : index === 1
                  ? 'M0,20 L20,22 L40,15 L60,18 L80,10 L100,12 L100,40 L0,40 Z'
                  : 'M0,10 L20,12 L40,8 L60,10 L80,5 L100,8 L100,40 L0,40 Z'
                " :fill="'url(#grad' + index + ')'" />
              <path :d="index === 0
                ? 'M0,30 L20,25 L40,28 L60,15 L80,18 L100,5'
                : index === 1
                  ? 'M0,20 L20,22 L40,15 L60,18 L80,10 L100,12'
                  : 'M0,10 L20,12 L40,8 L60,10 L80,5 L100,8'
                " :stroke="index === 1 ? '#66BB6A' : '#7E57C2'" stroke-width="2" fill="none" />
            </svg>
          </div>
        </div>
      </div>

      <button class="cta-button" @click="goLogin">
        <span>进入管理系统</span>
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M5 12h14M12 5l7 7-7 7" />
        </svg>
      </button>
    </div>
  </div>
</template>

<style scoped>
@import '@/assets/styles/variables.css';

.page {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1;
  padding: 20px;
}

.welcome-page {
  flex-direction: column;
  background-color: var(--bg-base);
}

.glow-orbs {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
}

.glow-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: 0.6;
  animation: floatOrb 15s ease-in-out infinite alternate;
}

.glow-orb:nth-child(1) {
  width: 600px;
  height: 600px;
  background: rgba(230, 200, 240, 0.6);
  top: -15%;
  left: -10%;
  animation-duration: 18s;
}

.glow-orb:nth-child(2) {
  width: 500px;
  height: 500px;
  background: rgba(200, 210, 245, 0.5);
  bottom: -10%;
  right: -5%;
  animation-duration: 22s;
  animation-delay: -5s;
}

.glow-orb:nth-child(3) {
  width: 450px;
  height: 450px;
  background: rgba(245, 225, 245, 0.7);
  top: 40%;
  left: 50%;
  animation-duration: 25s;
  animation-delay: -10s;
  opacity: 0.5;
}

@keyframes floatOrb {
  0% {
    transform: translate(0, 0) scale(1);
  }

  100% {
    transform: translate(80px, -60px) scale(1.15);
  }
}

.top-nav {
  position: absolute;
  top: 20px;
  left: 30px;
  right: 30px;
  padding: 16px 28px;
  background: var(--glass-bg);
  backdrop-filter: var(--blur);
  -webkit-backdrop-filter: var(--blur);
  border: 1px solid var(--glass-border);
  border-radius: 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  z-index: 10;
  box-shadow: var(--glass-shadow), var(--glass-inner);
}

.nav-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.nav-logo {
  width: 36px;
  height: 36px;
  filter: drop-shadow(0 4px 12px rgba(126, 87, 194, 0.2));
}

.nav-title {
  font-size: 18px;
  font-weight: 700;
  color: var(--dark);
  letter-spacing: 0.3px;
}

.nav-status {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: rgba(46, 8, 84, 0.7);
  font-weight: 500;
}

.status-dot {
  width: 8px;
  height: 8px;
  background: #66bb6a;
  border-radius: 50%;
  box-shadow: 0 0 12px rgba(102, 187, 106, 0.6);
  animation: pulseDot 2s ease-in-out infinite;
}

@keyframes pulseDot {

  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }

  50% {
    opacity: 0.5;
    transform: scale(0.8);
  }
}

.welcome-content {
  text-align: center;
  max-width: 960px;
  width: 100%;
  margin-top: 60px;
  position: relative;
  z-index: 1;
}

.welcome-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 20px;
  background: var(--glass-bg);
  backdrop-filter: blur(12px);
  border: 1px solid var(--glass-border);
  border-radius: 40px;
  font-size: 12px;
  font-weight: 600;
  color: var(--primary);
  margin-bottom: 28px;
  box-shadow: var(--glass-inner);
}

.welcome-title {
  font-size: 52px;
  font-weight: 800;
  color: var(--dark);
  margin-bottom: 16px;
  letter-spacing: -1px;
}

.welcome-title span {
  color: var(--primary);
  text-shadow: 0 4px 16px rgba(126, 87, 194, 0.2);
}

.welcome-subtitle {
  font-size: 18px;
  color: rgba(46, 8, 84, 0.6);
  margin-bottom: 48px;
  font-weight: 400;
}

.core-values {
  display: flex;
  gap: 20px;
  margin-bottom: 48px;
  justify-content: center;
}

.value-card {
  flex: 1;
  max-width: 240px;
  padding: 28px 22px;
  background: var(--glass-bg);
  backdrop-filter: var(--blur);
  -webkit-backdrop-filter: var(--blur);
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-card);
  text-align: left;
  transition: all var(--transition);
  box-shadow: var(--glass-shadow), var(--glass-inner);
}

.value-card:hover {
  transform: translateY(-6px);
  border-color: rgba(126, 87, 194, 0.3);
  box-shadow:
    0 16px 48px rgba(126, 87, 194, 0.1),
    var(--glass-inner);
}

.value-icon-box {
  width: 52px;
  height: 52px;
  background: rgba(126, 87, 194, 0.1);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 16px;
  border: 1px solid rgba(126, 87, 194, 0.1);
}

.value-icon-box svg {
  width: 26px;
  height: 26px;
  stroke: var(--primary);
  stroke-width: 1.5;
  fill: none;
}

.value-card h3 {
  font-size: 16px;
  font-weight: 700;
  color: var(--dark);
  margin-bottom: 8px;
}

.value-card p {
  font-size: 13px;
  color: rgba(46, 8, 84, 0.6);
  line-height: 1.6;
}

.data-dashboard {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-bottom: 48px;
}

.stat-card {
  padding: 22px 24px;
  background: var(--glass-bg);
  backdrop-filter: var(--blur);
  -webkit-backdrop-filter: var(--blur);
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-card);
  text-align: left;
  box-shadow: var(--glass-shadow), var(--glass-inner);
  transition: all var(--transition);
}

.stat-card:hover {
  border-color: rgba(126, 87, 194, 0.2);
}

.stat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.stat-label {
  font-size: 13px;
  color: rgba(46, 8, 84, 0.6);
  font-weight: 500;
}

.stat-trend {
  font-size: 12px;
  font-weight: 600;
  padding: 2px 10px;
  border-radius: 20px;
  background: rgba(102, 187, 106, 0.12);
  color: #43a047;
  border: 1px solid rgba(102, 187, 106, 0.2);
}

.stat-value {
  font-size: 30px;
  font-weight: 800;
  color: var(--dark);
  margin-bottom: 12px;
  font-variant-numeric: tabular-nums;
}

.stat-suffix {
  font-size: 14px;
  font-weight: 500;
  margin-left: 4px;
  color: rgba(46, 8, 84, 0.5);
}

.stat-chart {
  height: 40px;
  width: 100%;
}

.stat-chart svg {
  width: 100%;
  height: 100%;
}

.cta-button {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  padding: 18px 44px;
  background: var(--primary);
  color: #fff;
  border: none;
  border-radius: var(--radius-btn);
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: all var(--transition);
  font-family: inherit;
  box-shadow:
    0 8px 24px rgba(126, 87, 194, 0.3),
    inset 0 1px 0 rgba(255, 255, 255, 0.2);
}

.cta-button:hover {
  transform: translateY(-3px) scale(1.02);
  box-shadow:
    0 12px 32px rgba(126, 87, 194, 0.4),
    inset 0 1px 0 rgba(255, 255, 255, 0.2);
}

.cta-button:active {
  transform: translateY(0) scale(0.98);
}

@media (max-width: 1024px) {
  .welcome-title {
    font-size: 40px;
  }

  .core-values {
    gap: 16px;
  }
}

@media (max-width: 768px) {
  .top-nav {
    left: 16px;
    right: 16px;
    top: 16px;
    padding: 12px 20px;
    flex-wrap: wrap;
    gap: 8px;
  }

  .nav-title {
    font-size: 15px;
  }

  .welcome-content {
    margin-top: 80px;
    padding: 0 8px;
  }

  .welcome-title {
    font-size: 32px;
  }

  .core-values {
    flex-direction: column;
    align-items: center;
  }

  .value-card {
    max-width: 100%;
    width: 100%;
  }

  .data-dashboard {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .welcome-title {
    font-size: 26px;
  }

  .top-nav {
    padding: 10px 16px;
  }

  .nav-status span:last-child {
    display: none;
  }
}
</style>
