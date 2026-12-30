/**
 * 按钮级权限指令。
 *
 * 用法：
 * - `v-permission="'CONFIG_MENU_CREATE'"` 单个权限码
 * - `v-permission="['CONFIG_MENU_CREATE', 'CONFIG_MENU_UPDATE']"` 满足任一即可
 *
 * 说明：前端控制仅隐藏入口，后端必须独立校验（《前端架构》5.4）。
 */
import type { Directive, DirectiveBinding } from 'vue'
import { useUserStore } from '@/common/stores/user'

export type PermissionValue = string | string[]

function allowed(value: PermissionValue): boolean {
  const codes = Array.isArray(value) ? value : [value]
  const userStore = useUserStore()
  return codes.some((code) => userStore.permissions.includes(code))
}

function apply(el: HTMLElement, binding: DirectiveBinding<PermissionValue>) {
  if (el.dataset.ydDisplay === undefined) {
    el.dataset.ydDisplay = el.style.display
  }
  const origin = el.dataset.ydDisplay
  el.style.display = allowed(binding.value) ? origin : 'none'
}

export const permission: Directive<HTMLElement, PermissionValue> = {
  mounted: apply,
  updated: apply,
}

/** 组合式用法：`const canEdit = hasPermission('CONFIG_MENU_UPDATE')` */
export function hasPermission(value: PermissionValue): boolean {
  return allowed(value)
}
