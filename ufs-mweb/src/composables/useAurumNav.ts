import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAurumStore } from '@/stores/aurum'
import { useUserStore } from '@/stores/user'
import type { IamMenu, NavModule, OpenTab, SideMenuData, SideMenuItem } from '@/types/aurum'

/** 业务中心编码 → 前端模块 ID（沿用现有主题 / 布局约定） */
const APP_MODULE_MAP: Record<string, string> = {
  PLATFORM: 'dashboard',
  PRODUCT: 'product',
  DEPOSIT: 'deposit',
  MARKETING: 'marketing',
  REGULATORY: 'regulatory',
  CONFIG: 'config',
  DISCLOSURE: 'disclosure',
}

function toMenuItem(menu: IamMenu): SideMenuItem {
  return {
    id: menu.menuCode,
    label: menu.menuName,
    icon: menu.icon || '',
    routeName: menu.routeName || '',
  }
}

interface NavModuleWithApp extends NavModule {
  appCode: string
}

function toSideMenu(module: NavModuleWithApp, menus: IamMenu[]): SideMenuData | undefined {
  const appCode = module.appCode
  const roots = menus.filter((menu) => menu.appCode === appCode)
  if (!roots.length) return undefined
  return {
    title: `${module.label} · 导航`,
    groups: roots.map((root) => {
      if (root.menuType === 'DIRECTORY') {
        const children = (root.children || []).filter((child) => child.menuType === 'MENU')
        return {
          id: root.menuCode,
          label: root.menuName,
          icon: root.icon || '',
          collapsible: true,
          items: children.map(toMenuItem),
        }
      }
      return {
        id: root.menuCode,
        label: root.menuName,
        icon: root.icon || '',
        collapsible: false,
        items: [toMenuItem(root)],
      }
    }),
  }
}

interface NavModuleWithApp extends NavModule {
  appCode: string
}

/**
 * AURUM 布局导航逻辑。
 * 业务中心与菜单全部来自后端 /auth/me 的 modules / menus，前端不做本地兜底。
 */
export function useAurumNav() {
  const router = useRouter()
  const store = useAurumStore()
  const userStore = useUserStore()

  const modules = computed<NavModuleWithApp[]>(() =>
    userStore.modules.map((module) => ({
      id: APP_MODULE_MAP[module.appCode] || module.appCode.toLowerCase(),
      appCode: module.appCode,
      label: module.appName,
      icon: module.icon || '',
      routeName: module.homeRoute || '',
    })),
  )

  const currentModule = computed(() => {
    if (modules.value.some((module) => module.id === store.currentModule)) {
      return store.currentModule
    }
    return modules.value[0]?.id ?? 'dashboard'
  })

  const currentSideMenuData = computed(() => {
    const module = modules.value.find((item) => item.id === currentModule.value)
    if (!module) return undefined
    return toSideMenu(module, userStore.menus)
  })

  function navigateTo(
    routeName: string,
    menuId: string,
    groupId?: string,
    label?: string,
    icon?: string,
  ) {
    if (!routeName) return
    store.setActiveMenu(menuId)
    if (groupId) store.openGroups[groupId] = true

    const tab: OpenTab = {
      routeName,
      menuId,
      groupId,
      label: label ?? routeName,
      icon,
    }
    store.addTab(tab)

    router.push({ name: routeName }).catch((err: { name?: string }) => {
      if (err?.name !== 'NavigationDuplicated') console.warn('[nav]', err)
    })
  }

  function goToTab(tab: OpenTab) {
    store.setActiveMenu(tab.menuId)
    if (tab.groupId) store.openGroups[tab.groupId] = true
    router.push({ name: tab.routeName }).catch((err: { name?: string }) => {
      if (err?.name !== 'NavigationDuplicated') console.warn('[nav]', err)
    })
  }

  function switchModule(moduleId: string, routeName: string) {
    store.setModule(moduleId)
    store.resetGroups()
    if (routeName) {
      router.push({ name: routeName }).catch((err: { name?: string }) => {
        if (err?.name !== 'NavigationDuplicated') console.warn('[nav]', err)
      })
    }
  }

  return { modules, currentModule, currentSideMenuData, navigateTo, goToTab, switchModule }
}
