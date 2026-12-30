/// <reference types="vite/client" />

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
  export default component
}

interface ImportMetaEnv {
  /** 系统标题 */
  readonly VITE_APP_TITLE: string
  /** 网关基地址：开发环境留空由 Vite 代理转发，生产环境按部署方式配置 */
  readonly VITE_GATEWAY_BASE_URL: string
  /** 开发环境代理目标：网关地址 */
  readonly VITE_GATEWAY_PROXY_TARGET: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}

declare module 'vue-router' {
  interface RouteMeta {
    /** 免登录访问 */
    public?: boolean
    /** 页面标题 */
    title?: string
    /** 页面级权限码 */
    permission?: string
    /** 菜单编码 */
    menuCode?: string
    /** 所属模块编码 */
    moduleCode?: string
    /** 建设状态：ENABLED-已建成 / BUILDING-建设中 */
    buildStatus?: string
    /** 菜单图标 */
    icon?: string
  }
}
