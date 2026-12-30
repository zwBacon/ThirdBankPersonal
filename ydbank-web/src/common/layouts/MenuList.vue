<script setup lang="ts">
import type { MenuNode } from '@/common/api/types'

defineProps<{
  nodes: MenuNode[]
}>()
</script>

<template>
  <ul class="yd-menu">
    <li v-for="node in nodes" :key="node.menuCode" class="yd-menu__item">
      <RouterLink
        v-if="node.menuType === 'PAGE'"
        :to="node.routePath"
        class="yd-menu__link"
        active-class="is-active"
      >
        <span class="yd-menu__label">{{ node.menuName }}</span>
        <span v-if="node.buildStatus === 'BUILDING'" class="yd-menu__badge">建设中</span>
      </RouterLink>
      <template v-else>
        <p class="yd-menu__group">{{ node.menuName }}</p>
        <MenuList v-if="node.children && node.children.length > 0" :nodes="node.children" />
      </template>
    </li>
  </ul>
</template>

<style scoped>
.yd-menu {
  margin: 0;
  padding: 0;
  list-style: none;
}

.yd-menu .yd-menu {
  padding-left: 12px;
}

.yd-menu__group {
  padding: 10px 16px 4px;
  color: rgba(215, 226, 240, 0.55);
  font-size: 11px;
  letter-spacing: 0.04em;
}

.yd-menu__link {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  padding: 8px 16px;
  border-left: 2px solid transparent;
  color: #d7e2f0;
  font-size: 13px;
  transition: background var(--yd-transition), color var(--yd-transition);
}

.yd-menu__link:hover {
  background: rgba(255, 255, 255, 0.06);
  color: #ffffff;
}

.yd-menu__link.is-active {
  border-left-color: #63a4ff;
  background: rgba(99, 164, 255, 0.16);
  color: #ffffff;
}

.yd-menu__badge {
  padding: 0 4px;
  border-radius: 3px;
  background: rgba(181, 71, 8, 0.9);
  color: #ffffff;
  font-size: 10px;
  line-height: 16px;
}
</style>
