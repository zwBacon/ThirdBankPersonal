import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { OpenTab } from '@/types/aurum'

/** 已打开菜单最大保留数量 */
export const MAX_OPEN_TABS = 10

/**
 * AURUM 布局 Store
 * - currentModule：当前一级模块（dashboard / products / config …）
 * - activeMenuId：当前激活的侧边菜单项
 * - openGroups：分组展开状态
 * - openTabs：已打开菜单（v2.1 新增）
 */
export const useAurumStore = defineStore('aurum', () => {
  const currentModule = ref<string>('dashboard')
  const activeMenuId = ref<string>('p-board')
  const openGroups = ref<Record<string, boolean>>({})
  /** v2.1：已打开菜单（纯内存） */
  const openTabs = ref<OpenTab[]>([])

  function setModule(id: string) {
    currentModule.value = id
  }

  function setActiveMenu(id: string) {
    activeMenuId.value = id
  }

  function toggleGroup(id: string) {
    openGroups.value[id] = !openGroups.value[id]
  }

  function resetGroups() {
    openGroups.value = {}
  }

  /* ==================== v2.1 批量展开 / 收起 ==================== */

  /** 全部展开（作用于传入的分组 ID 列表） */
  function expandAllGroups(groupIds: string[]) {
    for (const id of groupIds) openGroups.value[id] = true
  }

  /** 全部收起 */
  function collapseAllGroups(groupIds: string[]) {
    for (const id of groupIds) openGroups.value[id] = false
  }

  /* ==================== v2.1 已打开菜单 ==================== */

  /**
   * 添加 tab。
   * - 按 routeName 去重：已存在则更新 label/icon（保持原位置，不重排）
   * - 超过 MAX_OPEN_TABS 时丢弃最旧的
   */
  function addTab(tab: OpenTab) {
    const idx = openTabs.value.findIndex((t) => t.routeName === tab.routeName)
    if (idx >= 0) {
      // 已存在 → 更新元信息，位置不变
      openTabs.value[idx] = { ...openTabs.value[idx], ...tab }
      return
    }
    if (openTabs.value.length >= MAX_OPEN_TABS) {
      openTabs.value.shift()
    }
    openTabs.value.push(tab)
  }

  /** 关闭单个 */
  function removeTab(routeName: string) {
    openTabs.value = openTabs.value.filter((t) => t.routeName !== routeName)
  }

  /** 关闭其他（保留指定 routeName） */
  function closeOtherTabs(routeName: string) {
    openTabs.value = openTabs.value.filter((t) => t.routeName === routeName)
  }

  /** 关闭右侧（保留指定 routeName 及其左侧） */
  function closeRightTabs(routeName: string) {
    const idx = openTabs.value.findIndex((t) => t.routeName === routeName)
    if (idx >= 0) openTabs.value = openTabs.value.slice(0, idx + 1)
  }

  /** 关闭全部 */
  function closeAllTabs() {
    openTabs.value = []
  }

  return {
    currentModule,
    activeMenuId,
    openGroups,
    openTabs,
    setModule,
    setActiveMenu,
    toggleGroup,
    resetGroups,
    expandAllGroups,
    collapseAllGroups,
    addTab,
    removeTab,
    closeOtherTabs,
    closeRightTabs,
    closeAllTabs,
  }
})
