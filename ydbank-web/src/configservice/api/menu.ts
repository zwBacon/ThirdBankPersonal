/**
 * 菜单管理接口（《菜单与权限》9.1）。
 * 契约来源：config-service SysMenuController，前缀 /config/menu。
 */
import { configApi } from './client'

/** 菜单视图：模块内自关联树 */
export interface SysMenuVO {
  id: string
  moduleCode: string
  parentId: string | null
  menuCode: string
  menuName: string
  /** CATALOG-目录 / PAGE-页面 / BUTTON-按钮 */
  menuType: string
  routePath: string | null
  component: string | null
  icon: string | null
  /** 1-显示 / 0-隐藏 */
  visible: number
  /** ENABLED-已建成 / BUILDING-建设中 */
  buildStatus: string
  sortNo: number
  /** ENABLED-启用 / DISABLED-停用 */
  status: string
  remark: string | null
  createTime: string
  updateTime: string
  /** 乐观锁版本号：当前 VO 未返回，修改接口要求必填（见 docs/progress.md 待确认项） */
  version?: number
  children: SysMenuVO[]
}

/** 菜单查询条件：模块编码必填 */
export interface SysMenuQuery {
  moduleCode: string
  menuName?: string
  status?: string
  visible?: number | null
}

/** 菜单新增 / 修改请求 */
export interface SysMenuSave {
  menuName: string
  menuCode: string
  moduleCode?: string
  parentId?: string | null
  menuType: string
  routePath?: string
  component?: string
  icon?: string
  visible?: number | null
  buildStatus?: string
  sortNo?: number | null
  remark?: string
  version?: number
}

/** 菜单排序项 */
export interface SysMenuSortItem {
  id: string
  sortNo: number
}

export const menuApi = {
  /** 新增菜单，返回菜单 ID（后端 Result<Long>，JSON 为字符串） */
  add: (payload: SysMenuSave) => configApi.post<string>('/menu', payload),
  /** 修改菜单，归属模块不可修改 */
  update: (menuId: string, payload: SysMenuSave) => configApi.put<void>(`/menu/${menuId}`, payload),
  /** 批量调整同级菜单排序 */
  sort: (items: SysMenuSortItem[]) => configApi.put<void>('/menu/sort', items),
  /** 显示或隐藏菜单 */
  changeVisible: (menuId: string, visible: number) =>
    configApi.post<void>(`/menu/${menuId}/visible`, undefined, { params: { visible } }),
  /** 删除菜单 */
  remove: (menuId: string) => configApi.delete<void>(`/menu/${menuId}`),
  /** 按模块查询菜单树 */
  tree: (query: SysMenuQuery) => configApi.get<SysMenuVO[]>('/menu/tree', query),
}

export type MenuApi = typeof menuApi
