<!--
  CodeExpireCountdown.vue
  预占编码有效期倒计时（自绘 SVG 环形进度，零第三方依赖）

  用法：
    <CodeExpireCountdown
      :total="aliveTimes"             有效期总秒数（nextCode.aliveTimes）
      :active="codeReserved"          是否处于已预占状态，false 时不计时
      :warn-at="15"                   剩余多少秒进入告警（橙色）
      @expire="refreshCodeOnExpire"   归零时触发 → 父组件重新预占编码
      @refresh="refreshCodeOnExpire"  点击组件本体可手动立即续期
    />
-->
<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

interface Props {
  /** 有效期总时长（秒），来自 nextCode.aliveTimes */
  total?: number | string | null
  /** 是否开始计时（一般传「预占编码已生成 / 已预占」） */
  active?: boolean
  /** 剩余时间低于该秒数时进入告警态 */
  warnAt?: number
}

const props = withDefaults(defineProps<Props>(), {
  total: 0,
  active: false,
  warnAt: 15,
})

const emit = defineEmits<{
  (e: 'expire'): void
  (e: 'refresh'): void
}>()

/* ==================== 环形进度几何参数 ==================== */
const R = 13
const C = 2 * Math.PI * R

const totalSec = computed(() => {
  const n = Number(props.total)
  return Number.isFinite(n) && n > 0 ? Math.floor(n) : 0
})

const remain = ref(0)
let deadline = 0
let timer: ReturnType<typeof setInterval> | null = null
let expiredNotified = false

const percent = computed(() =>
  totalSec.value > 0 ? Math.max(0, Math.min(1, remain.value / totalSec.value)) : 0,
)
const dashOffset = computed(() => C * (1 - percent.value))

type TimerState = 'waiting' | 'idle' | 'normal' | 'warn' | 'expired'
const state = computed<TimerState>(() => {
  if (!props.active) return 'waiting'
  if (totalSec.value <= 0) return 'idle'
  if (remain.value <= 0) return 'expired'
  return remain.value <= props.warnAt ? 'warn' : 'normal'
})

/** M:SS（tabular-nums 定宽数字，倒计时跳动不会导致布局抖动） */
const remainText = computed(() => {
  if (state.value === 'waiting') return '--:--'
  if (state.value === 'idle') return '--:--'
  const s = Math.max(0, remain.value)
  const mm = Math.floor(s / 60)
  const ss = s % 60
  return `${mm}:${String(ss).padStart(2, '0')}`
})

const tip = computed(() => {
  if (state.value === 'waiting') return '选择产品类型后自动预占编码'
  if (state.value === 'idle') return '后端未返回有效期，倒计时不可用'
  if (state.value === 'expired') return '预占编码已到期，正在自动续期（点击可立即续期）'
  if (state.value === 'warn') return '预占编码即将到期，可点击立即续期'
  return '预占编码剩余有效期，点击可立即续期'
})

/* ==================== 计时：按 deadline 时间戳计算，抗浏览器节流 ==================== */
function recompute() {
  remain.value = Math.max(0, Math.ceil((deadline - Date.now()) / 1000))
  if (remain.value <= 0 && !expiredNotified && props.active && totalSec.value > 0) {
    expiredNotified = true
    stopTimer()
    emit('expire')
  }
}

function startTimer() {
  stopTimer()
  if (!props.active || totalSec.value <= 0) {
    remain.value = 0
    return
  }
  deadline = Date.now() + totalSec.value * 1000
  expiredNotified = false
  recompute()
  timer = setInterval(recompute, 1000)
}

function stopTimer() {
  if (timer !== null) {
    clearInterval(timer)
    timer = null
  }
}

/** 供父组件在 KeepAlive onActivated 等时机强制重置倒计时 */
function restart() {
  startTimer()
}

defineExpose({ restart })

watch(
  () => [props.total, props.active] as const,
  () => startTimer(),
  { immediate: true },
)

/** 后台标签页 setInterval 会被浏览器节流，回到前台立即校准一次剩余时间 */
function onVisibilityChange() {
  if (document.visibilityState === 'visible') recompute()
}

onMounted(() => document.addEventListener('visibilitychange', onVisibilityChange))
onBeforeUnmount(() => {
  stopTimer()
  document.removeEventListener('visibilitychange', onVisibilityChange)
})
</script>

<template>
  <div class="code-timer" :class="`is-${state}`" :title="tip" role="timer" :aria-label="`预占编码剩余有效期 ${remainText}`"
    @click="emit('refresh')">
    <svg class="code-timer__ring" viewBox="0 0 32 32" aria-hidden="true">
      <circle class="code-timer__track" cx="16" cy="16" :r="R" />
      <circle class="code-timer__bar" cx="16" cy="16" :r="R" :stroke-dasharray="C.toFixed(2)"
        :stroke-dashoffset="dashOffset.toFixed(2)" transform="rotate(-90 16 16)" />
    </svg>
    <span class="code-timer__body">
      <span class="code-timer__time">{{ remainText }}</span>
      <span class="code-timer__label">编码有效期</span>
    </span>
  </div>
</template>

<style scoped>
.code-timer {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 6px;
  border-radius: 999px;
  border: 1px solid var(--border, rgba(124, 92, 220, 0.16));
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
  cursor: pointer;
  user-select: none;
  transition: background 0.2s ease, border-color 0.2s ease;
}

.code-timer:hover {
  background: var(--primary-ring, rgba(108, 92, 231, 0.1));
}

.code-timer__ring {
  width: 22px;
  height: 22px;
  flex-shrink: 0;
}

.code-timer__track {
  fill: none;
  stroke: rgba(124, 92, 220, 0.14);
  stroke-width: 3;
}

.code-timer__bar {
  fill: none;
  stroke: var(--primary, #6c5ce7);
  stroke-width: 3;
  stroke-linecap: round;
  transition: stroke-dashoffset 0.4s linear, stroke 0.2s ease;
}

.code-timer__body {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.code-timer__time {
  font-size: 13px;
  font-weight: 700;
  color: var(--text-primary, #23202e);
  font-variant-numeric: tabular-nums;
}

.code-timer__label {
  font-size: 10px;
  color: var(--text-tertiary, #8a8699);
  letter-spacing: 0.2px;
}

/* 未预占 / 无有效期：整体弱化，不可点 */
.code-timer.is-waiting,
.code-timer.is-idle {
  cursor: default;
  opacity: 0.62;
}

.code-timer.is-waiting:hover,
.code-timer.is-idle:hover {
  background: var(--bg-subtle, rgba(124, 92, 220, 0.04));
}

/* 即将到期：橙色告警 + 轻微呼吸 */
.code-timer.is-warn {
  border-color: rgba(230, 126, 34, 0.35);
  background: var(--warning-soft, rgba(230, 126, 34, 0.08));
}

.code-timer.is-warn .code-timer__bar {
  stroke: var(--warning, #e67e22);
}

.code-timer.is-warn .code-timer__time {
  color: var(--warning, #e67e22);
}

/* 已到期：红色，等待父组件续期结果 */
.code-timer.is-expired {
  border-color: rgba(220, 38, 38, 0.35);
  background: rgba(220, 38, 38, 0.07);
}

.code-timer.is-expired .code-timer__bar {
  stroke: #dc2626;
}

.code-timer.is-expired .code-timer__time {
  color: #dc2626;
}

@media (prefers-reduced-motion: no-preference) {
  .code-timer.is-warn .code-timer__ring {
    animation: code-timer-pulse 1.2s ease-in-out infinite;
  }
}

@keyframes code-timer-pulse {

  0%,
  100% {
    opacity: 1;
  }

  50% {
    opacity: 0.55;
  }
}
</style>
