<script setup lang="ts">
import { computed } from 'vue'
import { useAurumNav } from '@/composables/useAurumNav'
import { useMessage } from '@/composables/useMessage'
import { useUserStore } from '@/stores/user'
import SvgIcon from '@/components/aurum/SvgIcon.vue'

const { modules, currentModule, switchModule } = useAurumNav()
const userStore = useUserStore()
const { info: toastInfo } = useMessage()

const avatarText = computed(() => userStore.userInfo?.realName?.slice(0, 1) || '—')
const avatarTitle = computed(() => {
  const info = userStore.userInfo
  return info ? `${info.realName} · ${info.orgName || ''}${info.deptName || ''}` : '未登录'
})

function handleSwitch(moduleId: string, routeName: string) {
  switchModule(moduleId, routeName)
}

function onNotificationClick() {
  toastInfo('暂无未读通知')
}
</script>

<template>
  <header class="top-nav">
    <!-- 品牌 -->
    <div class="nav-left">
      <div class="logo-icon" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"
          stroke-linejoin="round">
          <path d="M12 2.6l7.6 3.1v5.2c0 5-3.2 8.4-7.6 10.1-4.4-1.7-7.6-5.1-7.6-10.1V5.7L12 2.6z" />
          <path d="M8.7 11.8l2.3 2.3 4.3-4.6" />
        </svg>
      </div>
      <div class="logo-text">
        <span class="brand-name">AURUM</span>
        <span class="brand-sub">CLOUD SHIELD</span>
      </div>
    </div>

    <!-- 模块导航 -->
    <nav class="nav-center" role="navigation" aria-label="业务模块导航">
      <button v-for="m in modules" :key="m.id" class="nav-btn" :class="{ active: currentModule === m.id }"
        @click="handleSwitch(m.id, m.routeName)">
        <SvgIcon v-if="m.icon" :icon="m.icon" :size="13" class="nav-icon" />
        <span>{{ m.label }}</span>
      </button>
    </nav>

    <!-- 右侧工具 -->
    <div class="nav-right">
      <label class="search-box">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"
          stroke-linejoin="round">
          <circle cx="11" cy="11" r="6.3" />
          <path d="M15.6 15.6L20.5 20.5" />
        </svg>
        <input type="text" placeholder="搜索产品、客户、流水…" aria-label="全局搜索" />
        <kbd>⌘K</kbd>
      </label>
      <div class="status-pill" role="status">
        <span class="status-dot" aria-hidden="true"></span>系统正常
      </div>
      <button class="icon-btn" aria-label="消息通知" @click="onNotificationClick">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"
          stroke-linejoin="round">
          <path d="M6.3 9.8a5.7 5.7 0 0 1 11.4 0c0 4.2 1.8 5.4 1.8 5.4H4.5s1.8-1.2 1.8-5.4z" />
          <path d="M10.2 18.8a1.9 1.9 0 0 0 3.6 0" />
        </svg>
        <span class="badge-dot num">3</span>
      </button>
      <div class="avatar" :title="avatarTitle">{{ avatarText }}</div>
    </div>
  </header>
</template>

<style scoped>
button {
  font-family: inherit;
  font-size: inherit;
  color: inherit;
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
}

/* ===== 顶栏：纯白底 + 底部 1px 淡紫灰线 ===== */
.top-nav {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 60px;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  box-sizing: border-box;
  background: transparent;
  /* 完全透明，融入画布 */
  /* 移除所有毛玻璃/模糊效果 */
  backdrop-filter: none;
  -webkit-backdrop-filter: none;
  border-bottom: 1px solid var(--border);
}

/* ===== 品牌区 ===== */
.nav-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 180px;
  flex-shrink: 0;
}

.logo-icon {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  background: var(--primary);
  color: #fff;
  flex-shrink: 0;
}

.logo-icon svg {
  width: 17px;
  height: 17px;
}

.logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
}

.brand-name {
  font-family: 'Aeonik', 'Outfit', sans-serif;
  font-size: 18px;
  font-weight: 800;
  letter-spacing: 1.2px;
  color: var(--text-primary);
}

.brand-sub {
  font-size: 8.5px;
  color: var(--text-secondary);
  letter-spacing: 2px;
  font-weight: 600;
  margin-top: 1px;
}

/* ===== 模块导航 ===== */
.nav-center {
  display: flex;
  align-items: center;
  gap: 4px;
}

.nav-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 13px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary);
  border: 1px solid transparent;
  transition: all var(--transition);
  white-space: nowrap;
}

.nav-btn .nav-icon {
  color: var(--text-tertiary);
  transition: color var(--transition);
}

.nav-btn:hover .nav-icon {
  color: var(--primary);
}

.nav-btn.active .nav-icon {
  color: var(--primary-hover);
}

.nav-btn:hover {
  background: var(--bg-subtle);
  color: var(--text-primary);
}

.nav-btn:hover svg {
  color: var(--primary);
}

/* active：浅紫底 + 深紫字 + 加粗 */
.nav-btn.active {
  background: var(--primary-soft);
  color: var(--primary-hover);
  font-weight: 700;
  border-color: transparent;
}

.nav-btn.active svg {
  color: var(--primary-hover);
}

/* ===== 右侧工具 ===== */
.nav-right {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 180px;
  justify-content: flex-end;
  flex-shrink: 0;
}

/* 搜索框：珍珠白底 + 淡紫灰边 */
.search-box {
  display: flex;
  align-items: center;
  gap: 7px;
  height: 30px;
  padding: 0 10px;
  background: var(--bg-base);
  border: 1px solid var(--border);
  border-radius: 7px;
  width: 180px;
  transition: all var(--transition);
}

.search-box:focus-within {
  background: var(--bg-panel);
  border-color: var(--primary);
  box-shadow: 0 0 0 3px var(--primary-ring);
  width: 220px;
}

.search-box svg {
  width: 12px;
  height: 12px;
  color: var(--text-secondary);
  flex-shrink: 0;
}

.search-box input {
  flex: 1;
  border: none;
  background: none;
  outline: none;
  font-size: 11.5px;
  color: var(--text-primary);
  min-width: 0;
}

.search-box input::placeholder {
  color: var(--text-secondary);
}

.search-box kbd {
  font-family: inherit;
  font-size: 9px;
  color: var(--text-secondary);
  border: 1px solid var(--border);
  border-radius: 4px;
  padding: 1px 4px;
  background: var(--bg-panel);
}

/* 状态药丸 */
.status-pill {
  display: flex;
  align-items: center;
  gap: 5px;
  height: 26px;
  padding: 0 9px;
  border-radius: 999px;
  background: var(--success-soft);
  font-size: 10.5px;
  color: var(--success);
  font-weight: 600;
}

.status-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--success);
  box-shadow: 0 0 0 3px rgba(35, 155, 117, 0.15);
  animation: pulse 2.2s ease-in-out infinite;
}

@keyframes pulse {

  0%,
  100% {
    transform: scale(0.8);
    opacity: 0.6;
  }

  50% {
    transform: scale(1);
    opacity: 1;
  }
}

/* 通知按钮 */
.icon-btn {
  width: 30px;
  height: 30px;
  border-radius: 7px;
  display: grid;
  place-items: center;
  position: relative;
  color: var(--text-secondary);
  transition: all var(--transition);
}

.icon-btn svg {
  width: 15px;
  height: 15px;
}

.icon-btn:hover {
  background: var(--primary-soft);
  color: var(--primary-hover);
}

/* 未读徽章 */
.badge-dot {
  position: absolute;
  top: 3px;
  right: 3px;
  min-width: 12px;
  height: 12px;
  padding: 0 3px;
  border-radius: 999px;
  background: var(--danger);
  color: #fff;
  font-size: 8px;
  font-weight: 700;
  display: grid;
  place-items: center;
  border: 2px solid var(--bg-panel);
  line-height: 1;
}

/* 头像：浅紫底 + 深紫字 */
.avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--primary-soft);
  color: var(--primary-hover);
  font-weight: 700;
  font-size: 11.5px;
  cursor: pointer;
  transition: all var(--transition);
}

.avatar:hover {
  background: var(--primary);
  color: #fff;
}

.num {
  font-variant-numeric: tabular-nums;
}

@media (max-width: 1280px) {
  .nav-center {
    display: none;
  }
}

@media (max-width: 768px) {
  .top-nav {
    padding: 0 14px;
  }

  .nav-left {
    min-width: auto;
  }

  .brand-sub {
    display: none;
  }

  .nav-right {
    min-width: auto;
  }

  .search-box,
  .status-pill {
    display: none;
  }
}

/* ═════════════════════════════════════════════════════════
   主题过渡规则（本轮新增）
   1. 使用 :where() 零特异性，安全覆盖上面已有的 transition
   2. 只过渡「会跟随主题变化的色属性」+ 已有的 width/transform
   3. 时长 300ms，与 cg.html 的 .3s 一致
   ═════════════════════════════════════════════════════════ */
.top-nav,
.top-nav :where(.logo-icon,
  .brand-name,
  .brand-sub,
  .nav-btn,
  .nav-btn svg,
  .search-box,
  .search-box svg,
  .search-box input,
  .search-box kbd,
  .status-pill,
  .status-dot,
  .icon-btn,
  .icon-btn svg,
  .badge-dot,
  .avatar) {
  transition-property: background-color, border-color, color, box-shadow, width, transform;
  transition-duration: var(--theme-transition);
  transition-timing-function: cubic-bezier(0.4, 0, 0.2, 1);
}
</style>
