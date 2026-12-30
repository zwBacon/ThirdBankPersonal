/**
 * 动态路由生成：登录后依据后端返回的菜单树构建路由（《前端架构》5.4）。
 */
import { h, type Component } from 'vue'
import { RouterView, type RouteRecordRaw, type Router } from 'vue-router'
import type { MenuNode } from '@/common/api/types'
import { resolveMenuView } from './views'

/** 目录节点占位组件：仅渲染子路由 */
const RouteContainer: Component = {
  name: 'YdRouteContainer',
  render: () => h(RouterView),
}

/** 仅展示可见菜单（visible=1） */
function visible(menu: MenuNode): boolean {
  return menu.visible === 1
}

/** 菜单树 → 路由记录（按钮类型不生成路由） */
export function buildMenuRoutes(menus: MenuNode[]): RouteRecordRaw[] {
  return [...menus]
    .filter((menu) => menu.menuType !== 'BUTTON')
    .filter(visible)
    .sort((left, right) => left.sortNo - right.sortNo)
    .map((menu) => {
      const isPage = menu.menuType === 'PAGE'
      const record: RouteRecordRaw = {
        path: menu.routePath,
        name: `menu-${menu.menuCode}`,
        component: isPage ? resolveMenuView(menu) : RouteContainer,
        meta: {
          title: menu.menuName,
          menuCode: menu.menuCode,
          moduleCode: menu.moduleCode,
          buildStatus: menu.buildStatus,
          icon: menu.icon,
        },
        children: buildMenuRoutes(menu.children ?? []),
      }
      return record
    })
}

/** 注册动态路由，返回已注册的顶层路由名 */
export function registerMenuRoutes(router: Router, menus: MenuNode[]): string[] {
  const records = buildMenuRoutes(menus)
  // 挂在布局路由 'root' 下，保证菜单页统一渲染在框架内（绝对路径子路由合法）
  records.forEach((record) => router.addRoute('root', record))
  return records.map((record) => String(record.name))
}

/** 登录后的默认落地页：菜单树中第一个页面节点 */
export function firstMenuPath(menus: MenuNode[]): string {
  for (const menu of menus) {
    if (menu.menuType === 'PAGE' && visible(menu)) return menu.routePath
    const child = firstMenuPath(menu.children ?? [])
    if (child) return child
  }
  return ''
}
