<script setup lang="ts">
import { computed, ref } from 'vue'
import SvgIcon from '@/components/aurum/SvgIcon.vue'
import { useAurumNav } from '@/composables/useAurumNav'
import { useAurumStore, MAX_OPEN_TABS } from '@/stores/aurum'
import type { SideMenuGroup } from '@/types/aurum'

const { currentModule, currentSideMenuData, navigateTo, goToTab } = useAurumNav()
const store = useAurumStore()

// 折叠状态
const isCollapsed = ref(false)

/** 默认展开第一个 collapsible 分组 */
const firstGroupId = computed(
  () => (currentSideMenuData.value?.groups || []).find((g) => g.collapsible)?.id,
)

/** 所有 collapsible 分组 ID（供一键展开/收起） */
const collapsibleGroupIds = computed(() =>
  (currentSideMenuData.value?.groups || [])
    .filter((g) => g.collapsible)
    .map((g) => g.id),
)

function isGroupOpen(group: SideMenuGroup): boolean {
  const stored = store.openGroups[group.id]
  return stored !== undefined ? stored : group.id === firstGroupId.value
}

function toggle(group: SideMenuGroup) {
  if (isCollapsed.value) return
  store.openGroups[group.id] = !isGroupOpen(group)
}

function onItemClick(routeName: string, menuId: string, groupId?: string, label?: string, icon?: string) {
  navigateTo(routeName, menuId, groupId, label, icon)
}

/* ==================== 一键展开 / 收起 ==================== */
function expandAllGroups() {
  store.expandAllGroups(collapsibleGroupIds.value)
}
function collapseAllGroups() {
  store.collapseAllGroups(collapsibleGroupIds.value)
}

/* ==================== 已打开菜单操作 ==================== */
/** 当前激活的 tab（按 activeMenuId 反查） */
const activeTab = computed(() =>
  store.openTabs.find((t) => t.menuId === store.activeMenuId),
)

function onTabClick(routeName: string) {
  const tab = store.openTabs.find((t) => t.routeName === routeName)
  if (tab) goToTab(tab)
}

function onTabClose(e: Event, routeName: string) {
  e.stopPropagation()
  store.removeTab(routeName)
  // 若关闭的是当前 tab，回退到第一个 tab 或跳 dashboard
  if (!activeTab.value && store.openTabs.length > 0) {
    const first = store.openTabs[0]
    if (first) goToTab(first)
  }
}

function closeOthers() {
  if (!activeTab.value) return
  store.closeOtherTabs(activeTab.value.routeName)
}

function closeRight() {
  if (!activeTab.value) return
  store.closeRightTabs(activeTab.value.routeName)
}

function closeAll() {
  store.closeAllTabs()
}
</script>

<template>
  <aside class="sidebar" :class="{ show: currentModule !== 'dashboard', collapsed: isCollapsed }" aria-label="系统导航">
    <!-- 顶部标题 -->
    <div class="sidebar-header" v-if="!isCollapsed">
      <div class="sidebar-title">{{ currentSideMenuData?.title }}</div>
    </div>

    <!-- ==================== v2.1 已打开菜单区 ==================== -->
    <div v-if="!isCollapsed && store.openTabs.length > 0" class="open-tabs">
      <div class="open-tabs__head">
        <span class="open-tabs__title">
          已打开 <em>{{ store.openTabs.length }}/{{ MAX_OPEN_TABS }}</em>
        </span>
        <div class="open-tabs__tools">
          <button type="button" class="open-tabs__tool" :disabled="!activeTab" title="关闭右侧" @click="closeRight">
            关闭右侧
          </button>
          <button type="button" class="open-tabs__tool" :disabled="!activeTab" title="关闭其他" @click="closeOthers">
            关闭其他
          </button>
          <button type="button" class="open-tabs__tool" title="关闭全部" @click="closeAll">
            关闭全部
          </button>
        </div>
      </div>

      <ul class="open-tabs__list">
        <li v-for="tab in store.openTabs" :key="tab.routeName" class="open-tabs__item"
          :class="{ active: activeTab?.routeName === tab.routeName }" :title="tab.label"
          @click="onTabClick(tab.routeName)">
          <SvgIcon v-if="tab.icon" :icon="tab.icon" :size="11" class="open-tabs__icon" />
          <span class="open-tabs__label">{{ tab.label }}</span>
          <button type="button" class="open-tabs__close" aria-label="关闭" @click="onTabClose($event, tab.routeName)">
            ×
          </button>
        </li>
      </ul>
    </div>

    <!-- ==================== 分组区 ==================== -->
    <div class="sidebar-groups-head" v-if="!isCollapsed">
      <span class="sidebar-groups-title">功能菜单</span>
      <div class="sidebar-groups-tools">
        <button type="button" class="sidebar-groups-tool" title="全部展开" @click="expandAllGroups">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
            stroke-linejoin="round">
            <path d="M7 10l5 5 5-5" />
          </svg>
        </button>
        <button type="button" class="sidebar-groups-tool" title="全部收起" @click="collapseAllGroups">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"
            stroke-linejoin="round">
            <path d="M7 14l5-5 5 5" />
          </svg>
        </button>
      </div>
    </div>

    <nav class="sidebar-nav">
      <ul class="side-menu">
        <template v-for="group in currentSideMenuData?.groups" :key="group.id">
          <!-- 1. 无子级的顶级菜单 -->
          <template v-if="!group.collapsible">
            <li v-if="!isCollapsed" class="group-head-wrapper">
              <button class="group-head" :class="{ active: store.activeMenuId === group.items[0]?.id }" @click="
                onItemClick(
                  group.items[0]?.routeName ?? '',
                  group.items[0]?.id ?? group.id,
                  undefined,
                  group.label,
                  group.icon,
                )
                ">
                <div class="head-icon-box">
                  <!-- 原来: <svg v-if="group.icon" class="head-icon" ... v-html="group.icon"></svg> -->
                  <SvgIcon v-if="group.icon" :icon="group.icon" :size="13" class="head-icon" />
                </div>
                <span class="group-label">{{ group.label }}</span>
              </button>
            </li>

            <li v-else>
              <button class="sub-menu-item" :class="{ active: store.activeMenuId === group.items[0]?.id }"
                :title="group.label" @click="
                  onItemClick(
                    group.items[0]?.routeName ?? '',
                    group.items[0]?.id ?? group.id,
                    undefined,
                    group.label,
                    group.icon,
                  )
                  ">
                <div class="active-line"></div>
                <SvgIcon v-if="group.icon" :icon="group.icon" :size="12" class="menu-icon" />
              </button>
            </li>
          </template>

          <!-- 2. 折叠子级的一级菜单组 -->
          <template v-else>
            <li v-if="!isCollapsed" class="group-head-wrapper">
              <button class="group-head" :class="{ open: isGroupOpen(group) }" @click="toggle(group)">
                <div class="head-icon-box">
                  <!-- 有 group.icon:左侧显示图标 -->
                  <SvgIcon v-if="group.icon" :icon="group.icon" :size="13" class="head-icon" />
                  <!-- 无 group.icon:左侧兜底仍显示 chev -->
                  <svg v-else class="chev" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
                    stroke-linecap="round" stroke-linejoin="round">
                    <path d="M9 6l6 6-6 6" />
                  </svg>
                </div>
                <span class="group-label">{{ group.label }}</span>

                <!-- 有 group.icon 时,chev 挪到右侧 -->
                <svg v-if="group.icon" class="chev chev--right" viewBox="0 0 24 24" fill="none" stroke="currentColor"
                  stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M9 6l6 6-6 6" />
                </svg>
              </button>
            </li>

            <li>
              <div class="group-menu" :class="{ open: isGroupOpen(group) || isCollapsed }">
                <button v-for="item in group.items" :key="item.id" class="sub-menu-item"
                  :class="{ active: store.activeMenuId === item.id }" :title="isCollapsed ? item.label : ''"
                  @click="onItemClick(item.routeName, item.id, group.id, item.label, item.icon)">
                  <div class="active-line"></div>
                  <SvgIcon v-if="item.icon" :icon="item.icon" :size="12" class="menu-icon" />
                  <div v-else class="menu-icon-placeholder"></div>

                  <span v-if="!isCollapsed" class="item-label">{{ item.label }}</span>

                  <em v-if="!isCollapsed && item.badge" class="count-badge"
                    :class="Number(item.badge) > 3 ? 'warn' : 'alert'">
                    {{ item.badge }}
                  </em>
                  <span v-if="isCollapsed && item.badge" class="dot-badge"></span>
                </button>
              </div>
            </li>
          </template>
        </template>
      </ul>
    </nav>

    <!-- 底部折叠开关 -->
    <div class="sidebar-footer">
      <button class="collapse-btn" @click="isCollapsed = !isCollapsed" title="收起/展开">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"
          stroke-linejoin="round">
          <path v-if="!isCollapsed" d="M15 18l-6-6 6-6" />
          <path v-else d="M9 18l6-6-6-6" />
        </svg>
      </button>
    </div>
  </aside>
</template>

<style scoped>
/* 重置基础样式 */
button {
  font-family: inherit;
  font-size: inherit;
  color: inherit;
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
  outline: none;
}

/* ===== 侧栏基础 ===== */
.sidebar {
  position: sticky;
  top: 60px;
  align-self: flex-start;
  height: calc(100vh - 60px);
  width: 220px;
  flex-shrink: 0;
  padding: 20px 0;
  box-sizing: border-box;
  background: transparent;
  border-right: none;
  overflow-y: auto;
  overflow-x: hidden;
  scrollbar-width: thin;
  scrollbar-color: #d8d2e8 transparent;
  display: flex;
  flex-direction: column;
  transition:
    width 0.3s cubic-bezier(0.4, 0, 0.2, 1),
    opacity 0.3s;
  opacity: 0;
  pointer-events: none;
}

.sidebar::-webkit-scrollbar {
  width: 4px;
}

.sidebar::-webkit-scrollbar-track {
  background: transparent;
}

.sidebar::-webkit-scrollbar-thumb {
  background-color: #d8d2e8;
  border-radius: 4px;
}

.sidebar::-webkit-scrollbar-thumb:hover {
  background-color: #c4bcd9;
}

.sidebar.show {
  opacity: 1;
  pointer-events: auto;
}

.sidebar.collapsed {
  width: 64px;
}

/* 顶部标题 */
.sidebar-header {
  padding: 0 16px;
  margin-bottom: 12px;
}

.sidebar-title {
  font-size: 10px;
  font-weight: 500;
  color: #a5a1b8;
  letter-spacing: 0.5px;
  white-space: nowrap;
}

/* ==================== v2.1 已打开菜单 ==================== */
.open-tabs {
  margin: 0 12px 12px;
  padding: 8px;
  background: rgba(235, 229, 255, 0.35);
  border: 1px solid var(--border, rgba(124, 92, 220, 0.12));
  border-radius: 8px;
  max-height: 220px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.open-tabs__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-bottom: 6px;
  flex-shrink: 0;
}

.open-tabs__title {
  font-size: 10px;
  font-weight: 700;
  color: #7b6e96;
  letter-spacing: 0.4px;
  white-space: nowrap;
}

.open-tabs__title em {
  font-style: normal;
  font-weight: 500;
  color: #a5a1b8;
  margin-left: 2px;
}

.open-tabs__tools {
  display: flex;
  gap: 2px;
}

.open-tabs__tool {
  font-size: 9px;
  color: #7b6e96;
  padding: 2px 4px;
  border-radius: 3px;
  white-space: nowrap;
  transition: background 0.15s, color 0.15s;
}

.open-tabs__tool:hover:not(:disabled) {
  background: rgba(91, 33, 182, 0.08);
  color: #5b21b6;
}

.open-tabs__tool:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

.open-tabs__list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #d8d2e8 transparent;
}

.open-tabs__list::-webkit-scrollbar {
  width: 3px;
}

.open-tabs__list::-webkit-scrollbar-thumb {
  background-color: #d8d2e8;
  border-radius: 3px;
}

.open-tabs__item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 5px 6px;
  border-radius: 5px;
  font-size: 11px;
  font-weight: 400;
  color: #7b6e96;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
  min-width: 0;
}

.open-tabs__item:hover {
  background: rgba(91, 33, 182, 0.06);
  color: #5b21b6;
}

.open-tabs__item.active {
  background: rgba(91, 33, 182, 0.1);
  color: #5b21b6;
  font-weight: 600;
}

.open-tabs__icon {
  width: 11px;
  height: 11px;
  flex-shrink: 0;
  color: currentColor;
  opacity: 0.8;
}

.open-tabs__label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.open-tabs__close {
  width: 14px;
  height: 14px;
  display: grid;
  place-items: center;
  border-radius: 3px;
  font-size: 13px;
  line-height: 1;
  color: #a5a1b8;
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.15s, background 0.15s, color 0.15s;
}

.open-tabs__item:hover .open-tabs__close,
.open-tabs__item.active .open-tabs__close {
  opacity: 1;
}

.open-tabs__close:hover {
  background: rgba(245, 34, 45, 0.1);
  color: #f5222d;
}

/* ==================== 分组区标题 + 一键展开/收起 ==================== */
.sidebar-groups-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  margin-bottom: 4px;
}

.sidebar-groups-title {
  font-size: 10px;
  font-weight: 500;
  color: #a5a1b8;
  letter-spacing: 0.5px;
}

.sidebar-groups-tools {
  display: flex;
  gap: 2px;
}

.sidebar-groups-tool {
  width: 18px;
  height: 18px;
  display: grid;
  place-items: center;
  border-radius: 3px;
  color: #a5a1b8;
  transition: background 0.15s, color 0.15s;
}

.sidebar-groups-tool:hover {
  background: rgba(91, 33, 182, 0.08);
  color: #5b21b6;
}

.sidebar-groups-tool svg {
  width: 11px;
  height: 11px;
}

/* ===== 菜单滚动容器 ===== */
.sidebar-nav {
  flex: 1;
  overflow-y: visible;
}

.side-menu {
  list-style: none;
  display: flex;
  flex-direction: column;
  margin: 0;
  padding: 0;
}

/* ===== 一级菜单 ===== */
.group-head-wrapper {
  padding: 0 12px;
  margin-top: 2px;
}

.group-head {
  display: flex;
  align-items: center;
  width: 100%;
  padding: 9px 10px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  color: #4a3c68;
  background: transparent;
  border: none;
  box-shadow: none;
  box-sizing: border-box;
}

.group-head:hover {
  background: transparent;
}

.head-icon-box {
  width: 13px;
  height: 13px;
  margin-right: 7px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #7b6e96;
}

.head-icon {
  width: 13px;
  height: 13px;
}

.group-head .chev {
  width: 12px;
  height: 12px;
  transition: transform 0.3s ease;
}

.group-head.open .chev {
  transform: rotate(90deg);
}

.group-label {
  flex: 1;
  line-height: 1.2;
  white-space: nowrap;
  text-align: left;
}

.group-head.active {
  background: rgba(235, 229, 255, 0.5);
  color: #5b21b6;
}

.group-head.active .head-icon-box {
  color: #5b21b6;
}

/* ===== 二级菜单 ===== */
.group-menu {
  padding: 0;
  overflow: hidden;
  max-height: 0;
  transition: max-height 0.3s ease-in-out;
}

.group-menu.open {
  max-height: 1500px;
}

.sub-menu-item {
  display: flex;
  align-items: center;
  width: calc(100% - 36px);
  margin: 1px 1px 1px 45px;
  padding: 7px 10px;
  border-radius: 8px;
  font-size: 11px;
  font-weight: 400;
  color: #7b6e96;
  background: transparent;
  border: none;
  box-shadow: none;
  position: relative;
  box-sizing: border-box;
}

.sub-menu-item:hover {
  background: transparent;
}

.sidebar.collapsed .sub-menu-item {
  width: 36px;
  height: 36px;
  margin: 4px auto;
  padding: 0;
  justify-content: center;
  border-radius: 8px;
}

.menu-icon {
  width: 12px;
  height: 12px;
  margin-right: 7px;
  color: #9c93b5;
  flex-shrink: 0;
}

.menu-icon-placeholder {
  width: 12px;
  margin-right: 7px;
}

.sidebar.collapsed .menu-icon {
  margin-right: 0;
}

.sub-menu-item.active {
  background: rgba(235, 229, 255, 0.5);
  color: #5b21b6;
  font-weight: 600;
}

.sub-menu-item.active .menu-icon {
  color: #5b21b6;
}

.active-line {
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%) scaleY(0);
  width: 2px;
  height: 14px;
  background-color: #5b21b6;
  border-radius: 0 2px 2px 0;
  transition: transform 0.15s ease;
}

.sub-menu-item.active .active-line {
  transform: translateY(-50%) scaleY(1);
}

.count-badge {
  margin-left: auto;
  font-style: normal;
  font-size: 9px;
  font-weight: 700;
  padding: 0 5px;
  height: 16px;
  line-height: 16px;
  border-radius: 8px;
}

.count-badge.warn {
  background: #fff7e6;
  color: #fa8c16;
}

.count-badge.alert {
  background: #fff1f0;
  color: #f5222d;
}

.dot-badge {
  position: absolute;
  top: 5px;
  right: 5px;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #f5222d;
}

/* ===== 底部折叠开关 ===== */
.sidebar-footer {
  padding: 12px 16px 0;
  display: flex;
  justify-content: flex-end;
}

.sidebar.collapsed .sidebar-footer {
  padding: 12px 0 0;
  justify-content: center;
}

/* 右侧 chev:定位到行末 + 统一颜色(避免继承 group-head 的 #4a3c68 显太深) */
.group-head>.chev--right {
  margin-left: 4px;
  flex-shrink: 0;
  color: #a5a1b8;
  transition: transform 0.3s ease;
}

.group-head.open>.chev--right {
  transform: rotate(90deg);
}

.collapse-btn {
  width: 22px;
  height: 22px;
  display: grid;
  place-items: center;
  border-radius: 4px;
  color: #a5a1b8;
}

.collapse-btn:hover {
  color: #5b21b6;
}

.collapse-btn svg {
  width: 15px;
  height: 15px;
}

@media (max-width: 1024px) {
  .sidebar {
    position: fixed;
    left: 0;
    top: 60px;
    bottom: 0;
    z-index: 90;
    height: auto;
    background: #ffffff;
    box-shadow: 2px 0 8px rgba(0, 0, 0, 0.05);
    width: 220px;
    transform: translateX(-100%);
    opacity: 1;
    pointer-events: auto;
    transition: transform 0.3s;
  }

  .sidebar.show {
    transform: translateX(0);
  }

  .sidebar.collapsed {
    display: none;
  }
}
</style>
