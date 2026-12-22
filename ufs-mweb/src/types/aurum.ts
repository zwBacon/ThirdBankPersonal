export interface NavModule {
  id: string
  label: string
  icon: string
  routeName: string
  permission?: string
}

/* ==================== 后端下发的业务中心与菜单 ==================== */
export interface IamModule {
  appCode: string
  appName: string
  icon: string | null
  homeRoute: string | null
  sortNo: number
}

export interface IamMenu {
  id: number
  menuCode: string
  menuName: string
  menuType: 'DIRECTORY' | 'MENU'
  appCode: string
  parentCode: string | null
  routeName: string | null
  routePath: string | null
  component: string | null
  icon: string | null
  permissionCode: string | null
  sortNo: number
  visible: number
  children?: IamMenu[]
}

export interface SideMenuItem {
  id: string
  label: string
  icon: string
  badge?: string | number
  routeName: string
  permission?: string
}

export interface SideMenuGroup {
  id: string
  label: string
  icon: string
  collapsible: boolean
  items: SideMenuItem[]
}

export interface SideMenuData {
  title: string
  groups: SideMenuGroup[]
}

/* ==================== v2.1 新增：已打开菜单 ==================== */
/**
 * 已打开菜单（tab）。
 *
 * - 按 routeName 去重，同一路由只保留一个 tab（与参数无关）
 * - 纯内存（Pinia），刷新丢失
 * - 跨模块保留，切换模块不清空
 */
export interface OpenTab {
  /** 路由名（唯一键） */
  routeName: string
  /** 展示标签（来自菜单配置或路由 meta.title） */
  label: string
  /** 图标（SVG path），可为空 */
  icon?: string
  /** 归属菜单项 ID */
  menuId: string
  /** 归属分组 ID（顶级菜单无） */
  groupId?: string
}
