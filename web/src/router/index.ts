import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue'),
    meta: { public: true }
  },
  {
    path: '/site',
    name: 'site',
    component: () => import('../views/site/Home.vue'),
    meta: { public: true, title: '品牌官网' }
  },
  {
    path: '/platform',
    component: () => import('../layouts/ConsoleLayout.vue'),
    meta: { console: 'platform' },
    redirect: '/platform/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/platform/Dashboard.vue'), meta: { console: 'platform', title: '平台工作台', group: '运营总览' } },
      { path: 'tenants', component: () => import('../views/platform/Tenants.vue'), meta: { console: 'platform', title: '租户管理', group: '运营总览' } },
      { path: 'plans', component: () => import('../views/platform/Plans.vue'), meta: { console: 'platform', title: '套餐管理', group: '商业管理' } },
      { path: 'bills', component: () => import('../views/platform/Bills.vue'), meta: { console: 'platform', title: '账单与收款', group: '商业管理' } },
      { path: 'quotas', component: () => import('../views/platform/Quotas.vue'), meta: { console: 'platform', title: '配额监控', group: '商业管理' } },
      { path: 'announcements', component: () => import('../views/platform/Announcements.vue'), meta: { console: 'platform', title: '平台公告', group: '平台治理' } },
      { path: 'audit', component: () => import('../views/platform/Audit.vue'), meta: { console: 'platform', title: '平台审计', group: '平台治理' } }
    ]
  },
  {
    path: '/tenant',
    component: () => import('../layouts/ConsoleLayout.vue'),
    meta: { console: 'tenant' },
    redirect: '/tenant/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/tenant/Dashboard.vue'), meta: { console: 'tenant', title: '经营工作台', group: '经营总览' } },
      { path: 'orders', component: () => import('../views/tenant/Orders.vue'), meta: { console: 'tenant', title: '订单中心', group: '交易履约' } },
      { path: 'dispatch', component: () => import('../views/tenant/Dispatch.vue'), meta: { console: 'tenant', title: '调度中心', group: '交易履约' } },
      { path: 'categories', component: () => import('../views/tenant/Categories.vue'), meta: { console: 'tenant', title: '品类管理', group: '商品与客户' } },
      { path: 'prices', component: () => import('../views/tenant/Prices.vue'), meta: { console: 'tenant', title: '价格管理', group: '商品与客户' } },
      { path: 'members', component: () => import('../views/tenant/Members.vue'), meta: { console: 'tenant', title: '会员管理', group: '商品与客户' } },
      { path: 'collectors', component: () => import('../views/tenant/Collectors.vue'), meta: { console: 'tenant', title: '回收员管理', group: '商品与客户' } },
      { path: 'inventory', component: () => import('../views/tenant/Inventory.vue'), meta: { console: 'tenant', title: '库存与打包', group: '库存与销售' } },
      { path: 'sales', component: () => import('../views/tenant/Sales.vue'), meta: { console: 'tenant', title: '销售与毛利', group: '库存与销售' } },
      { path: 'settlements', component: () => import('../views/tenant/Settlements.vue'), meta: { console: 'tenant', title: '结算中心', group: '财务结算' } },
      { path: 'reports', component: () => import('../views/tenant/Reports.vue'), meta: { console: 'tenant', title: '报表中心', group: '数据与配置' } },
      { path: 'stations', component: () => import('../views/tenant/Stations.vue'), meta: { console: 'tenant', title: '站点管理', group: '数据与配置' } },
      { path: 'settings', component: () => import('../views/tenant/Settings.vue'), meta: { console: 'tenant', title: '系统设置', group: '数据与配置' } }
    ]
  },
  { path: '/', redirect: '/login' },
  { path: '/:pathMatch(.*)*', redirect: '/login' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.public) {
    document.title = `${to.meta.title || '绿循 CYCLE'} · 绿循 CYCLE`
    return true
  }
  if (!auth.isLogin) {
    return '/login'
  }
  const expected = to.meta.console
  if (expected && expected !== auth.userType.toLowerCase()) {
    return auth.homePath
  }
  document.title = `${to.meta.title || '控制台'} · 绿循 CYCLE`
  return true
})

export default router
