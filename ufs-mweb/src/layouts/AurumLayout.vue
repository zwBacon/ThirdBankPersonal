<script setup lang="ts">
import { computed } from 'vue'
import type { RouteLocationNormalizedLoaded } from 'vue-router'
import AurumTopbar from '@/components/aurum/AurumTopbar.vue'
import AurumSidebar from '@/components/aurum/AurumSidebar.vue'
import { useAurumNav } from '@/composables/useAurumNav'

const { currentModule } = useAurumNav()

/**
 * 模块 → 主题映射
 * 修改映射关系只需改这张表，不用动模板。
 */
const MODULE_THEME_MAP: Record<string, 'pearl' | 'cobalt' | 'aurora'> = {
  dashboard: 'pearl',
  product: 'pearl',
  deposit: 'cobalt',
  marketing: 'cobalt',
  regulatory: 'pearl',
  disclosure: 'aurora',
  config: 'pearl',
}

const currentTheme = computed(() => MODULE_THEME_MAP[currentModule.value] || 'pearl')

/**
 * KeepAlive 缓存白名单（组件名）
 * 组件名 = SFC 文件名（Vue 3.3+ 自动推断）
 * 新增缓存页面：meta.keepAlive=true + 组件名加入此列表
 */
const keepAliveNames = ['ProductCreateView']

/**
 * 路由 key 策略：
 *  - keepAlive 页面：用 route.name（同一路由共享缓存实例，切走再回来数据保留）
 *  - 普通页面：用 route.fullPath（参数变化时重新渲染，如 product-detail/:id）
 */
function getRouteKey(route: RouteLocationNormalizedLoaded): string {
  if (route.meta?.keepAlive) {
    return String(route.name ?? route.path)
  }
  return route.fullPath
}
</script>

<template>
  <div class="aurum-shell" :data-theme="currentTheme">
    <AurumTopbar />
    <div class="layout-container">
      <AurumSidebar />
      <main class="main-content">
        <router-view v-slot="{ Component, route }">
          <transition name="fade" mode="out-in">
            <keep-alive :include="keepAliveNames">
              <component :is="Component" :key="getRouteKey(route)" />
            </keep-alive>
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<style scoped>
.aurum-shell {
  min-height: 100vh;
  background: var(--bg-base);
}

.layout-container {
  display: flex;
  align-items: flex-start;
  margin-top: 60px;
  min-height: calc(100vh - 60px);
}

.main-content {
  flex: 1;
  min-width: 0;
  max-width: 100%;
  padding: 16px 20px 24px;
  transition: padding 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

.fade-enter-active,
.fade-leave-active {
  transition:
    opacity 0.2s ease,
    transform 0.2s ease;
}

.fade-enter-from {
  opacity: 0;
  transform: translateY(6px);
}

.fade-leave-to {
  opacity: 0;
}

@media (max-width: 1280px) {
  .main-content {
    padding: 20px 18px 32px;
  }
}

@media (max-width: 768px) {
  .main-content {
    padding: 14px;
  }
}

@media print {
  .layout-container {
    display: block !important;
    margin-top: 0 !important;
  }

  .main-content {
    padding: 0 !important;
    max-width: 100% !important;
  }
}

/* ─────────────────────────────────────────────────
   主题过渡：shell 自身的背景色也要平滑过渡
   （变量切换瞬时完成，但使用变量的 CSS 属性带 transition 就会看起来是渐变）
   ───────────────────────────────────────────────── */
.aurum-shell {
  transition: background-color var(--theme-transition);
}
</style>
