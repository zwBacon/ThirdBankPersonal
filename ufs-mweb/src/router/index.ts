// [修改] v2.0.0 · 对齐 PAGE_SPEC v1.0.2
//   + product-feature (P5)
//   + product-approval (P14)
//   - product-rate / product-fee（不在 22 页内）
//   + /login 条件路由（authEnabled=true 时注册）
// ============================================================

import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { authApi } from '@/api/auth'

const authEnabled = import.meta.env.VITE_AUTH_ENABLED === 'true'

/* ==================== 常量路由（无需鉴权） ==================== */
export const constantRoutes: RouteRecordRaw[] = [
  { path: '/', redirect: '/aurum/dashboard' },
  {
    path: '/403',
    name: 'forbidden',
    component: () => import('@/views/error/ForbiddenView.vue'),
  },
  {
    path: '/404',
    name: 'not-found',
    component: () => import('@/views/error/NotFoundView.vue'),
  },
  ...(authEnabled
    ? [
        {
          path: '/login',
          name: 'login',
          component: () => import('@/views/auth/LoginPage.vue'),
          meta: { title: '登录' },
        },
      ]
    : []),
]

/* ==================== 业务路由（挂在 AurumLayout 下） ==================== */
export const asyncRoutes: RouteRecordRaw[] = [
  {
    path: '/aurum',
    component: () => import('@/layouts/AurumLayout.vue'),
    redirect: '/aurum/dashboard',
    children: [
      /* ========== 驾驶舱 ========== */
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/aurum/dashboard/DashboardView.vue'),
        meta: { title: '驾驶舱' },
      },

      /* ========== 产品中心 ========== */
      {
        path: 'products/board',
        name: 'product-board',
        component: () => import('@/modules/product-center/views/ProductBoardView.vue'),
        meta: { title: '产品看板', permission: 'product:board:view' },
      },
      {
        path: 'products/available',
        name: 'product-available',
        component: () => import('@/modules/product-center/views/ProductAvailableView.vue'),
        meta: { title: '可售产品视图', permission: 'product:available:view' },
      },
      {
        path: 'products/list',
        name: 'product-list',
        component: () => import('@/modules/product-center/views/ProductListView.vue'),
        meta: { title: '产品台账', permission: 'product:list:view' },
      },
      {
        path: 'products/create',
        name: 'product-create',
        component: () => import('@/modules/product-center/views/ProductCreateView.vue'),
        meta: { title: '新建产品', permission: 'product:create:view', keepAlive: true },
      },
      {
        path: 'products/detail/:id',
        name: 'product-detail',
        component: () => import('@/modules/product-center/views/ProductDetailView.vue'),
        meta: { title: '产品详情', permission: 'product:detail:view' },
      },
      {
        path: 'products/correction/:id',
        name: 'product-correction',
        component: () => import('@/modules/product-center/views/ProductCorrectionView.vue'),
        meta: { title: '发行前信息更正', permission: 'product:detail:view' },
      },
      {
        path: 'products/template',
        name: 'product-template',
        component: () => import('@/modules/product-center/views/ProductTemplateView.vue'),
        meta: { title: '产品模板', permission: 'product:template:view' },
      },
      {
        path: 'products/catalog',
        name: 'product-catalog',
        component: () => import('@/modules/product-center/views/ProductCatalogView.vue'),
        meta: { title: '产品目录', permission: 'product:catalog:view' },
      },
      {
        path: 'products/param',
        name: 'product-param',
        component: () => import('@/modules/product-center/views/ProductParamView.vue'),
        meta: { title: '产品信息补充', permission: 'product:param:view' },
      },
      {
        path: 'products/doc-template',
        name: 'product-doc-template',
        component: () => import('@/modules/product-center/views/DocTemplateView.vue'),
        meta: { title: '文档模板管理', permission: 'product:doctemplate:view' },
      },
      {
        path: 'products/sale-file',
        name: 'product-sale-file',
        component: () => import('@/modules/product-center/views/SaleFileView.vue'),
        meta: { title: '销售文件与附件', permission: 'product:sale-file:view' },
      },
      {
        path: 'products/issue',
        name: 'product-issue',
        component: () => import('@/modules/product-center/views/ProductIssueView.vue'),
        meta: { title: '发行与准入管理', permission: 'product:issue:view' },
      },
      {
        path: 'products/quota',
        name: 'product-quota',
        component: () => import('@/modules/product-center/views/ProductQuotaView.vue'),
        meta: { title: '额度管理', permission: 'product:quota:view' },
      },
      {
        path: 'products/shelf',
        name: 'product-shelf',
        component: () => import('@/modules/product-center/views/ProductShelfView.vue'),
        meta: { title: '上下架管理', permission: 'product:shelf:view' },
      },
      {
        path: 'products/channel',
        name: 'product-channel',
        component: () => import('@/modules/product-center/views/ProductChannelView.vue'),
        meta: { title: '渠道发布', permission: 'product:channel:view' },
      },
      {
        path: 'products/expire-warn',
        name: 'product-expire-warn',
        component: () => import('@/modules/product-center/views/ProductExpireWarnView.vue'),
        meta: { title: '到期预警', permission: 'product:expire:view' },
      },
      {
        path: 'products/renew',
        name: 'product-renew',
        component: () => import('@/modules/product-center/views/ProductRenewView.vue'),
        meta: { title: '续作管理', permission: 'product:renew:view' },
      },
      {
        path: 'products/expire-remind',
        name: 'product-expire-remind',
        component: () => import('@/modules/product-center/views/ProductExpireRemindView.vue'),
        meta: { title: '到期提醒', permission: 'product:remind:view' },
      },
      {
        path: 'products/sales',
        name: 'product-sales',
        component: () => import('@/modules/product-center/views/ProductSalesView.vue'),
        meta: { title: '销售统计', permission: 'product:sales:view' },
      },
      {
        path: 'products/profit',
        name: 'product-profit',
        component: () => import('@/modules/product-center/views/ProductProfitView.vue'),
        meta: { title: '收益分析', permission: 'product:profit:view' },
      },
      {
        path: 'products/holding',
        name: 'product-holding',
        component: () => import('@/modules/product-center/views/ProductHoldingView.vue'),
        meta: { title: '客户持有', permission: 'product:holding:view' },
      },
      {
        path: 'products/evaluation',
        name: 'product-evaluation',
        component: () => import('@/modules/product-center/views/ProductEvaluationView.vue'),
        meta: { title: '产品后评价', permission: 'product:evaluation:view' },
      },
      {
        path: 'products/change',
        name: 'product-change',
        component: () => import('@/modules/product-center/views/ProductChangeView.vue'),
        meta: { title: '产品变更', permission: 'product:change:view' },
      },
      {
        path: 'products/disclosure',
        name: 'product-disclosure',
        component: () => import('@/modules/product-center/views/DisclosureView.vue'),
        meta: { title: '信息披露管理', permission: 'product:disclosure:view' },
      },
      {
        path: 'products/approval',
        name: 'product-approval',
        component: () => import('@/modules/product-center/views/ProductApprovalView.vue'),
        meta: { title: '审批中心', permission: 'product:approval:view' },
      },
      {
        path: 'products/audit',
        name: 'product-audit',
        component: () => import('@/modules/product-center/views/ProductAuditView.vue'),
        meta: { title: '操作审计', permission: 'product:audit:view' },
      },

      /* ========== 配置中心 ========== */
      {
        path: 'config/overview',
        name: 'config-overview',
        component: () => import('@/modules/config-center/views/ConfigOverviewView.vue'),
        meta: { title: '配置概览', permission: 'config:overview:view' },
      },
      {
        path: 'config/apps',
        name: 'config-apps',
        component: () => import('@/modules/config-center/views/ConfigAppView.vue'),
        meta: { title: '业务中心', permission: 'config:app:view' },
      },
      {
        path: 'config/orgs',
        name: 'config-orgs',
        component: () => import('@/modules/config-center/views/ConfigOrgView.vue'),
        meta: { title: '机构管理', permission: 'config:org:view' },
      },
      {
        path: 'config/depts',
        name: 'config-depts',
        component: () => import('@/modules/config-center/views/ConfigDeptView.vue'),
        meta: { title: '部门管理', permission: 'config:dept:view' },
      },
      {
        path: 'config/positions',
        name: 'config-positions',
        component: () => import('@/modules/config-center/views/ConfigPositionView.vue'),
        meta: { title: '岗位管理', permission: 'config:position:view' },
      },
      {
        path: 'config/users',
        name: 'config-users',
        component: () => import('@/modules/config-center/views/ConfigUserView.vue'),
        meta: { title: '用户管理', permission: 'config:user:view' },
      },
      {
        path: 'config/roles',
        name: 'config-roles',
        component: () => import('@/modules/config-center/views/ConfigRoleView.vue'),
        meta: { title: '角色管理', permission: 'config:role:view' },
      },
      {
        path: 'config/menus',
        name: 'config-menus',
        component: () => import('@/modules/config-center/views/ConfigMenuView.vue'),
        meta: { title: '菜单管理', permission: 'config:menu:view' },
      },
      {
        path: 'config/permissions',
        name: 'config-permissions',
        component: () => import('@/modules/config-center/views/ConfigPermissionView.vue'),
        meta: { title: '权限管理', permission: 'config:permission:view' },
      },
      {
        path: 'config/dicts',
        name: 'config-dicts',
        component: () => import('@/modules/config-center/views/ConfigDictView.vue'),
        meta: { title: '字典管理', permission: 'config:dict:view' },
      },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/404' },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [...constantRoutes, ...asyncRoutes],
})

/* ==================== 全局守卫 ==================== */
router.beforeEach(async (to, _from) => {
  if (!authEnabled) return true

  // 关键修复：公开路由不参与鉴权重定向，避免对 /login 自身重定向
  if (to.path === '/login' || to.path === '/403' || to.path === '/404') return true

  const userStore = useUserStore()
  if (!userStore.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (!userStore.userInfo) {
    try {
      const data = await authApi.me()
      userStore.applyLogin(data)
    } catch {
      userStore.clearToken()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  const required = to.meta.permission as string | undefined
  if (required && !userStore.hasPermission(required)) {
    return '/403'
  }
  return true
})

router.onError((error, to) => {
  console.error('[router]', error, to.fullPath)
})

export default router
