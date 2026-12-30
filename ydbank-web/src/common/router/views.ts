/**
 * 菜单组件解析。
 *
 * 解析顺序：
 * 1. 菜单 `component` 字段（约定为相对 `src` 的组件路径，如 `configservice/views/org/org.vue`）；
 * 2. 菜单 `routePath` 去掉模块段后匹配 `src/{module}/views/**`（如 `/config/org/org` → `org/org.vue`）；
 * 3. 菜单 `routePath` 原样匹配；
 * 4. 仍未匹配则落到「建设中」提示页（《系统概述》2.3：未启用功能统一展示建设提示）。
 */
import type { Component } from 'vue'
import type { MenuNode } from '@/common/api/types'

type ViewModule = { default: Component }

const viewModules = import.meta.glob('../../*/views/**/*.vue') as Record<string, () => Promise<ViewModule>>

/** 视图异步加载器 */
export type ViewLoader = () => Promise<Component>

function toLoader(loader: () => Promise<ViewModule>): ViewLoader {
  return () => loader().then((module) => module.default)
}

const buildingLoader: ViewLoader = () =>
  import('@/common/views/BuildingView.vue').then((module) => module.default)

function findModuleBySuffix(suffix: string): string | undefined {
  return Object.keys(viewModules).find(
    (path) => path.endsWith(`/views/${suffix}.vue`) || path.endsWith(`/views/${suffix}/index.vue`),
  )
}

/** 按组件路径解析视图 */
function resolveByComponent(component: string): ViewLoader | null {
  const normalized = component.replace(/^@\//, '').replace(/^\/+/, '').replace(/\.vue$/, '')
  const hit = viewModules[`../../${normalized}.vue`] ?? viewModules[`../../${normalized}/index.vue`]
  return hit ? toLoader(hit) : null
}

/** 解析菜单对应的页面组件 */
export function resolveMenuView(menu: MenuNode): ViewLoader {
  if (menu.component) {
    const byComponent = resolveByComponent(menu.component)
    if (byComponent) return byComponent
  }

  // 网关路由前缀与前端模块目录一一对应：/config → configservice、/iam → iamservice、/product → productservice
  const route = menu.routePath.replace(/^\//, '')
  const segments = route.split('/').filter(Boolean)
  const candidates = new Set<string>([route])
  if (segments.length > 1) {
    candidates.add(segments.slice(1).join('/'))
  }

  for (const candidate of candidates) {
    const matched = findModuleBySuffix(candidate)
    if (matched) return toLoader(viewModules[matched])
  }

  return buildingLoader
}
