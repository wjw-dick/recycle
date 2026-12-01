<template>
  <div class="console">
    <aside class="sidebar">
      <div class="sidebar-logo">
        <div class="mark">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
            <path d="M20 4c-8.5.4-14 4-14 10.5 0 2.4 1.3 4.3 3.6 5 4.7 1.4 9.6-2.3 10.4-15.5Z" fill="#fff" fill-opacity=".92"/>
            <path d="M5 21c2.2-5.3 5.3-8.9 10.2-11.2" stroke="#2f7a3d" stroke-width="1.6" stroke-linecap="round"/>
          </svg>
        </div>
        <div class="title">
          绿循 CYCLE
          <small>RECYCLE SAAS</small>
        </div>
      </div>

      <div class="sidebar-context">
        <div class="label">{{ auth.isPlatform ? 'PLATFORM CONSOLE' : 'TENANT CONSOLE' }}</div>
        <div class="name">{{ auth.isPlatform ? '平台运营中心' : auth.user?.tenantName }}</div>
        <span class="badge">{{ auth.isPlatform ? '平台超管' : roleName }}</span>
      </div>

      <div class="sidebar-menu">
        <div v-for="group in menus" :key="group.label">
          <div class="menu-group">{{ group.label }}</div>
          <el-menu :default-active="$route.path" router :collapse="false">
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.title }}</span>
            </el-menu-item>
          </el-menu>
        </div>
      </div>

      <div class="sidebar-foot">
        废品回收数字化平台 v1.0<br />
        <span style="color:#4b6b5c">收货 · 计量 · 打包 · 出货</span>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="topbar-left">
          <span class="topbar-title">{{ $route.meta.title }}</span>
          <span class="topbar-tag">{{ $route.meta.group }}</span>
          <span class="topbar-tag" v-if="!auth.isPlatform">演示环境 · 数据实时</span>
        </div>
        <div class="topbar-right">
          <div class="topbar-icon" title="帮助中心">
            <el-icon><QuestionFilled /></el-icon>
          </div>
          <div class="topbar-icon" title="消息通知">
            <el-icon><Bell /></el-icon>
          </div>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-chip">
              <div class="avatar">{{ avatarText }}</div>
              <div>
                <div class="name">{{ auth.user?.displayName || auth.user?.username }}</div>
              </div>
              <el-icon style="color:#8b9d93"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>{{ auth.user?.username }}</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main style="flex:1">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { roleText } from '../utils/format'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const roleName = computed(() => roleText[auth.user?.role] || auth.user?.role || '成员')
const avatarText = computed(() => (auth.user?.displayName || auth.user?.username || 'C').slice(0, 1))

const platformMenus = [
  {
    label: '运营总览',
    items: [
      { path: '/platform/dashboard', title: '平台工作台', icon: 'DataLine' },
      { path: '/platform/tenants', title: '租户管理', icon: 'OfficeBuilding' }
    ]
  },
  {
    label: '商业管理',
    items: [
      { path: '/platform/plans', title: '套餐管理', icon: 'Box' },
      { path: '/platform/bills', title: '账单与收款', icon: 'Wallet' },
      { path: '/platform/quotas', title: '配额监控', icon: 'Odometer' }
    ]
  },
  {
    label: '平台治理',
    items: [
      { path: '/platform/announcements', title: '平台公告', icon: 'Bell' },
      { path: '/platform/audit', title: '平台审计', icon: 'DocumentChecked' }
    ]
  }
]

const tenantMenus = [
  {
    label: '经营总览',
    items: [{ path: '/tenant/dashboard', title: '经营工作台', icon: 'DataLine' }]
  },
  {
    label: '交易履约',
    items: [
      { path: '/tenant/orders', title: '订单中心', icon: 'List' },
      { path: '/tenant/dispatch', title: '调度中心', icon: 'Van' }
    ]
  },
  {
    label: '商品与客户',
    items: [
      { path: '/tenant/categories', title: '品类管理', icon: 'Files' },
      { path: '/tenant/prices', title: '价格管理', icon: 'PriceTag' },
      { path: '/tenant/members', title: '会员管理', icon: 'User' },
      { path: '/tenant/collectors', title: '回收员管理', icon: 'Avatar' }
    ]
  },
  {
    label: '库存与销售',
    items: [
      { path: '/tenant/inventory', title: '库存与打包', icon: 'Box' },
      { path: '/tenant/sales', title: '销售与毛利', icon: 'TrendCharts' }
    ]
  },
  {
    label: '财务结算',
    items: [{ path: '/tenant/settlements', title: '结算中心', icon: 'Wallet' }]
  },
  {
    label: '数据与配置',
    items: [
      { path: '/tenant/reports', title: '报表中心', icon: 'PieChart' },
      { path: '/tenant/stations', title: '站点管理', icon: 'Location' },
      { path: '/tenant/settings', title: '系统设置', icon: 'Setting' }
    ]
  }
]

const menus = computed(() => (auth.isPlatform ? platformMenus : tenantMenus))

const onCommand = (command: string) => {
  if (command === 'logout') {
    auth.logout()
    router.push('/login')
  }
}
</script>
