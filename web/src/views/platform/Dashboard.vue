<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>平台工作台</h2>
        <p>{{ greeting }}，今天是 {{ today }}。这里汇总租户经营与平台收入的关键指标。</p>
      </div>
      <div style="display:flex;gap:10px">
        <el-button :icon="Refresh" @click="load">刷新数据</el-button>
        <el-button type="primary" :icon="Plus" @click="$router.push('/platform/tenants')">开通租户</el-button>
      </div>
    </div>

    <div class="grid-4">
      <StatCard label="租户总数" :value="data.tenantTotal ?? 0" unit="家" icon="OfficeBuilding" tone="accent" hint="全平台累计开通" />
      <StatCard label="活跃租户" :value="data.activeTenants ?? 0" unit="家" icon="CircleCheck" tone="blue">
        <span class="up">在服务中</span><span style="margin-left:6px">· 欠费 {{ data.arrears ?? 0 }} 家</span>
      </StatCard>
      <StatCard label="本月新增" :value="data.monthNew ?? 0" unit="家" icon="TrendCharts" tone="violet" hint="自然月内新签" />
      <StatCard label="本月营收" :value="money(data.monthRevenue)" icon="Wallet" tone="amber" hint="已收款账单合计" />
    </div>

    <div class="grid-2 mt-18">
      <div class="panel panel-pad">
        <div class="panel-title">
          <h3>营收趋势 <span class="sub">近 6 个月已收款</span></h3>
          <span class="pill green">财务口径</span>
        </div>
        <ChartBox :option="revenueOption" style="height:280px" />
      </div>
      <div class="panel panel-pad">
        <div class="panel-title">
          <h3>套餐分布 <span class="sub">按租户数</span></h3>
        </div>
        <ChartBox :option="planOption" style="height:280px" />
      </div>
    </div>

    <div class="grid-2 mt-18">
      <div class="panel panel-pad">
        <div class="panel-title">
          <h3>到期预警 <span class="sub">30 天内</span></h3>
          <el-button link type="primary" @click="$router.push('/platform/tenants')">查看全部</el-button>
        </div>
        <el-table :data="data.expiring || []" size="small">
          <el-table-column prop="name" label="租户" min-width="150" show-overflow-tooltip />
          <el-table-column prop="tenant_code" label="编码" width="110" />
          <el-table-column label="到期日" width="110">
            <template #default="{ row }">{{ dateOnly(row.expire_at) }}</template>
          </el-table-column>
          <el-table-column label="剩余" width="80">
            <template #default="{ row }">
              <span :class="row.days_left <= 7 ? 'text-danger' : 'text-warning'">{{ row.days_left }} 天</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="tenantStatus[row.status]?.type">{{ tenantStatus[row.status]?.label }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="!data.expiring?.length" class="empty-hint">近 30 天没有到期租户</div>
      </div>

      <div class="panel panel-pad">
        <div class="panel-title">
          <h3>异常租户 <span class="sub">欠费 / 配额 / 停用</span></h3>
          <span class="pill red">{{ data.abnormal?.length || 0 }} 项</span>
        </div>
        <div v-for="item in data.abnormal || []" :key="item.id" class="todo-item">
          <span class="todo-dot" :style="{ background: item.status === 'ARREARS' ? '#d99a2b' : '#d9534f' }"></span>
          <div style="flex:1">
            <div style="font-size:13px;font-weight:600;color:#2a463a">{{ item.name }}</div>
            <div style="font-size:11px;color:#8b9d93;margin-top:2px">{{ item.reason }} · 配额使用 {{ item.usageRate }}%</div>
          </div>
          <el-button link type="primary" @click="$router.push('/platform/tenants')">处理</el-button>
        </div>
        <div v-if="!data.abnormal?.length" class="empty-hint">暂无异常租户</div>
      </div>
    </div>

    <div class="panel panel-pad mt-18">
      <div class="panel-title">
        <h3>平台操作动态</h3>
        <el-button link type="primary" @click="$router.push('/platform/audit')">审计日志</el-button>
      </div>
      <el-table :data="data.recentAudits || []" size="small">
        <el-table-column prop="operator" label="操作人" width="120" />
        <el-table-column prop="module" label="模块" width="140" />
        <el-table-column prop="action" label="动作" width="160" />
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ dateTime(row.created_at) }}</template>
        </el-table-column>
        <el-table-column />
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Plus, Refresh } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { platformApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import ChartBox from '../../components/ChartBox.vue'
import { dateOnly, dateTime, money, tenantStatus } from '../../utils/format'

const data = ref<any>({})
const today = dayjs().format('YYYY 年 M 月 D 日')
const greeting = computed(() => {
  const h = dayjs().hour()
  if (h < 6) return '凌晨好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 19) return '下午好'
  return '晚上好'
})

const load = async () => {
  data.value = await platformApi.dashboard()
}

const revenueOption = computed(() => ({
  tooltip: { trigger: 'axis', valueFormatter: (v: number) => `¥${Number(v).toLocaleString()}` },
  grid: { left: 10, right: 16, top: 24, bottom: 8, containLabel: true },
  xAxis: {
    type: 'category',
    data: (data.value.revenueTrend || []).map((i: any) => i.period),
    axisLine: { lineStyle: { color: '#e4ece7' } },
    axisLabel: { color: '#87998f' }
  },
  yAxis: {
    type: 'value',
    splitLine: { lineStyle: { color: '#f0f5f2' } },
    axisLabel: { color: '#87998f', formatter: (v: number) => `${v / 1000}k` }
  },
  series: [
    {
      type: 'bar',
      data: (data.value.revenueTrend || []).map((i: any) => i.amount),
      barWidth: 26,
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [
            { offset: 0, color: '#35a37d' },
            { offset: 1, color: '#c9e6d8' }
          ]
        }
      }
    }
  ]
}))

const planOption = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, icon: 'circle', textStyle: { color: '#6d8178' } },
  color: ['#0e6b50', '#4a9f7a', '#8fbf3f', '#d7b46a'],
  series: [
    {
      type: 'pie',
      radius: ['48%', '70%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      itemStyle: { borderColor: '#fff', borderWidth: 4, borderRadius: 6 },
      label: { show: false },
      data: data.value.planDistribution || []
    }
  ]
}))

onMounted(load)
</script>
