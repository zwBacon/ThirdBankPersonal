<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import MenuList from './MenuList.vue'
import { useUserStore } from '@/common/stores/user'
import { usePermissionStore } from '@/common/stores/permission'
import { message } from '@/common/utils/message'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const permissionStore = usePermissionStore()

const menus = computed(() => permissionStore.menus)
const scopeText = computed(() => userStore.moduleScopes.join('、'))

async function handleLogout() {
  const names = [...permissionStore.registeredNames]
  await userStore.logout()
  names.forEach((name) => {
    if (router.hasRoute(name)) router.removeRoute(name)
  })
  permissionStore.reset()
  message.success('已退出登录')
  await router.replace({ name: 'login' })
}
</script>

<template>
  <div class="yd-layout">
    <aside class="yd-layout__sidebar">
      <div class="yd-layout__brand">云盾银行核心业务系统</div>
      <nav class="yd-layout__nav" aria-label="主菜单">
        <MenuList :nodes="menus" />
      </nav>
    </aside>

    <div class="yd-layout__main">
      <header class="yd-layout__header">
        <span class="yd-layout__title">{{ route.meta.title }}</span>
        <div class="yd-layout__user">
          <span v-if="scopeText" class="yd-layout__scope">模块范围：{{ scopeText }}</span>
          <span class="yd-layout__name">{{ userStore.displayName }}</span>
          <button type="button" class="yd-btn yd-btn--sm" @click="handleLogout">退出登录</button>
        </div>
      </header>

      <main class="yd-layout__content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style scoped>
.yd-layout {
  display: flex;
  height: 100%;
}

.yd-layout__sidebar {
  flex: none;
  width: 216px;
  overflow-y: auto;
  border-right: 1px solid var(--yd-border-light);
  background: #10243f;
  color: #d7e2f0;
}

.yd-layout__brand {
  padding: 16px 16px 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  color: #ffffff;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.4;
}

.yd-layout__nav {
  padding: 8px 0 24px;
}

.yd-layout__main {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.yd-layout__header {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  height: 52px;
  padding: 0 20px;
  border-bottom: 1px solid var(--yd-border-light);
  background: var(--yd-bg-panel);
}

.yd-layout__title {
  font-size: 14px;
  font-weight: 600;
}

.yd-layout__user {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--yd-text-secondary);
  font-size: 12px;
}

.yd-layout__name {
  color: var(--yd-text-primary);
}

.yd-layout__content {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px 24px;
}
</style>
