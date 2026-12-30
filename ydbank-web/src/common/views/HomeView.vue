<script setup lang="ts">
import { computed } from 'vue'
import { useUserStore } from '@/common/stores/user'
import { usePermissionStore } from '@/common/stores/permission'

const userStore = useUserStore()
const permissionStore = usePermissionStore()

const roleText = computed(() => userStore.roleCodes.join('、') || '—')
const scopeText = computed(() => userStore.moduleScopes.join('、') || '—')

const quickMenus = computed(() =>
  permissionStore.menus
    .filter((menu) => menu.menuType !== 'BUTTON' && menu.visible === 1)
    .slice(0, 8),
)
</script>

<template>
  <div class="yd-home">
    <section class="yd-home__cards">
      <article class="yd-card yd-home__card">
        <p class="yd-home__label">当前用户</p>
        <p class="yd-home__value">{{ userStore.displayName || '—' }}</p>
        <p class="yd-home__hint">{{ userStore.user?.username }}</p>
      </article>
      <article class="yd-card yd-home__card">
        <p class="yd-home__label">角色</p>
        <p class="yd-home__value">{{ roleText }}</p>
      </article>
      <article class="yd-card yd-home__card">
        <p class="yd-home__label">可管理模块</p>
        <p class="yd-home__value">{{ scopeText }}</p>
      </article>
      <article class="yd-card yd-home__card">
        <p class="yd-home__label">已授权菜单</p>
        <p class="yd-home__value">{{ permissionStore.routePaths.length }}</p>
      </article>
    </section>

    <section class="yd-card yd-home__menus">
      <h3 class="yd-home__section-title">快捷入口</h3>
      <ul class="yd-home__menu-list">
        <li v-for="menu in quickMenus" :key="menu.menuCode">
          <RouterLink v-if="menu.menuType === 'PAGE'" :to="menu.routePath" class="yd-home__menu-link">
            {{ menu.menuName }}
          </RouterLink>
          <span v-else class="yd-home__menu-group">{{ menu.menuName }}</span>
        </li>
      </ul>
      <p v-if="quickMenus.length === 0" class="yd-home__empty">当前账号未分配任何菜单，请联系管理员授权。</p>
    </section>
  </div>
</template>

<style scoped>
.yd-home {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.yd-home__cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
}

.yd-home__card {
  padding: 14px 16px;
}

.yd-home__label {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-home__value {
  margin-top: 6px;
  font-size: 16px;
  font-weight: 600;
  word-break: break-all;
}

.yd-home__hint {
  margin-top: 2px;
  color: var(--yd-text-tertiary);
  font-size: 12px;
}

.yd-home__menus {
  padding: 16px;
}

.yd-home__section-title {
  margin-bottom: 10px;
  font-size: 14px;
}

.yd-home__menu-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.yd-home__menu-link {
  display: inline-block;
  padding: 8px 14px;
  border: 1px solid var(--yd-border-light);
  border-radius: var(--yd-radius);
  font-size: 13px;
}

.yd-home__menu-link:hover {
  border-color: var(--yd-primary);
}

.yd-home__menu-group {
  display: inline-block;
  padding: 8px 14px;
  color: var(--yd-text-tertiary);
  font-size: 13px;
}

.yd-home__empty {
  color: var(--yd-text-tertiary);
  font-size: 12px;
}
</style>
