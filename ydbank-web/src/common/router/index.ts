/**
 * 路由骨架。
 *
 * - 静态路由：登录、改密、错误提示页、工作台；
 * - 动态路由：登录后按后端菜单树注册（见 dynamic.ts）；
 * - 守卫：未登录跳登录页，未授权页面统一跳转提示页 /403。
 */
import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import BasicLayout from '@/common/layouts/BasicLayout.vue'
import { useUserStore } from '@/common/stores/user'
import { usePermissionStore } from '@/common/stores/permission'
import { registerMenuRoutes } from './dynamic'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/common/views/LoginView.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/change-password',
    name: 'change-password',
    component: () => import('@/iamservice/views/ChangePasswordView.vue'),
    meta: { title: '修改密码' },
  },
  {
    path: '/403',
    name: 'forbidden',
    component: () => import('@/common/views/ForbiddenView.vue'),
    meta: { public: true, title: '无访问权限' },
  },
  {
    path: '/404',
    name: 'not-found',
    component: () => import('@/common/views/NotFoundView.vue'),
    meta: { public: true, title: '页面不存在' },
  },
  {
    path: '/423',
    name: 'api-disabled',
    component: () => import('@/common/views/ApiDisabledView.vue'),
    meta: { public: true, title: '接口已停用' },
  },
  {
    path: '/',
    name: 'root',
    component: BasicLayout,
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'home',
        component: () => import('@/common/views/HomeView.vue'),
        meta: { title: '工作台' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'catch-all',
    redirect: (to) => ({ name: 'forbidden', query: { path: to.fullPath } }),
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  const permissionStore = usePermissionStore()

  if (to.meta.public) {
    if (to.name === 'login' && userStore.isLogin) {
      return { name: 'home' }
    }
    if (to.name === 'forbidden' && !userStore.isLogin) {
      return { name: 'login', query: { redirect: String(to.query.path ?? '/') } }
    }
    return true
  }

  if (!userStore.isLogin) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  // 会话恢复：首次进入时按登录响应中的菜单树注册动态路由
  if (!permissionStore.registered) {
    permissionStore.setMenus(userStore.menus)
    const names = registerMenuRoutes(router, userStore.menus)
    permissionStore.markRegistered(names)
    return { path: to.fullPath, replace: true }
  }

  // 页面级权限码校验（页面 meta.permission 由菜单配置映射，缺省不校验）
  const permissionCode = to.meta.permission
  if (typeof permissionCode === 'string' && !permissionStore.hasPermission(permissionCode)) {
    return { name: 'forbidden', query: { path: to.fullPath } }
  }

  return true
})

export default router
