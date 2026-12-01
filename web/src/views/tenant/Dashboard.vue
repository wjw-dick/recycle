<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>{{ greeting }}，{{ auth.user?.displayName || auth.user?.tenantName }}</h2>
        <p>{{ today }} · 今日经营概览与待办事项，数据实时刷新。</p>
      </div>
      <div style="display:flex;gap:10px">
        <el-button :icon="Refresh" @click="load">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="$router.push('/tenant/orders')">新建订单</el-button>
      </div>
    </div>

    <div v-if="data.priceAgeDays > 7" class="alert-banner">
      <el-icon><WarningFilled /></el-icon>
      价格表已 {{ data.priceAgeDays }} 天未更新，建议及时调价，避免锁价偏差带来亏损。
      <el-button link type="primary" style="margin-left:auto" @click="$router.push('/tenant/prices')">去调价</el-button>
    </div>

    <div class="grid-4">
      <StatCard label="今日收货重量" :value="num(data.todayWeight)" unit="kg" icon="Box" tone="accent"
        :hint="`完成 ${data.todayOrders ?? 0} 单中的已结算部分`" />
      <StatCard label="今日收货金额" :value="money(data.todayAmount)" icon="Wallet" tone="amber" hint="已结算金额合计" />
      <StatCard label="今日订单" :value="data.todayOrders ?? 0" unit="单" icon="List" tone="blue">
        完成率 <span class="up" style="margin-left:4px">{{ data.completionRate ?? 0 }}%</span>
      </StatCard>
      <StatCard label="新增会员" :value="data.newMembers ?? 0" unit="人" icon="User" tone="violet" hint="今日注册" />
    </div>

    <div class="grid-2 mt-18">
      <div class="panel panel-pad">
        <div class="panel-title">
          <h3>近 14 日收货趋势 <span class="sub">重量 / 金额</span></h3>
          <span class="pill green">已完成订单</span>
        </div>
        <ChartBox :option="trendOption" style="height:290px" />
      </div>
      <div class="panel panel-pad">
        <div class="panel-title">
          <h3>品类结构 <span class="sub">近 30 天净重</span></h3>
        </div>
        <ChartBox :option="categoryOption" style="height:290px" />
      </div>
    </div>

    <div class="grid-3 mt-18">
      <div class="panel panel-pad">
        <div class="panel-title"><h3>待办事项</h3></div>
        <div class="todo-item">
          <span class="todo-dot" style="background:#d99a2b"></span>
          <span class="text">待派单</span>
          <span class="num">{{ data.pendingAssign ?? 0 }}</span>
          <el-button link type="primary" @click="$router.push('/tenant/dispatch')">去派单</el-button>
        </div>
        <div class="todo-item">
          <span class="todo-dot" style="background:#3d7ea6"></span>
          <span class="text">待称重 / 待确认</span>
          <span class="num">{{ data.pendingConfirm ?? 0 }}</span>
          <el-button link type="primary" @click="$router.push('/tenant/orders')">处理</el-button>
        </div>
        <div class="todo-item">
          <span class="todo-dot" style="background:#d9534f"></span>
          <span class="text">提现待审核</span>
          <span class="num">{{ data.pendingWithdraw ?? 0 }}</span>
          <el-button link type="primary" @click="$router.push('/tenant/settlements')">审核</el-button>
        </div>
        <div class="todo-item">
          <span class="todo-dot" style="background:#8fbf3f"></span>
          <span class="text">今日毛利</span>
          <span class="num" style="font-size:14px">{{ money(data.todayProfit) }}</span>
          <el-button link type="primary" @click="$router.push('/tenant/sales')">查看</el-button>
        </div>
      </div>

      <div class="panel panel-pad">
        <div class="panel-title"><h3>站点收货排行 <span class="sub">近 30 天</span></h3></div>
        <div v-for="(s, i) in data.stationRank || []" :key="s.name" class="rank-item">
          <div class="rank-index">{{ i + 1 }}</div>
          <div class="rank-main">
            <div class="name">{{ s.name }}</div>
            <div class="meta">{{ s.orders }} 单</div>
          </div>
          <div class="rank-value">{{ num(s.weight) }} kg</div>
        </div>
        <div v-if="!data.stationRank?.length" class="empty-hint">暂无数据</div>
      </div>

      <div class="panel panel-pad">
        <div class="panel-title"><h3>回收员产能 <span class="sub">近 30 天</span></h3></div>
        <div v-for="(s, i) in data.collectorRank || []" :key="s.name" class="rank-item">
          <div class="rank-index">{{ i + 1 }}</div>
          <div class="rank-main">
            <div class="name">{{ s.name }}</div>
            <div class="meta">{{ s.orders }} 单</div>
          </div>
          <div class="rank-value">{{ num(s.weight) }} kg</div>
        </div>
        <div v-if="!data.collectorRank?.length" class="empty-hint">暂无数据</div>
      </div>
    </div>

    <div class="panel panel-pad mt-18">
      <div class="panel-title">
        <h3>最近订单</h3>
        <el-button link type="primary" @click="$router.push('/tenant/orders')">查看全部</el-button>
      </div>
      <el-table :data="data.recentOrders || []" size="small">
        <el-table-column prop="order_no" label="订单号" width="180">
          <template #default="{ row }"><span class="mono">{{ row.order_no }}</span></template>
        </el-table-column>
        <el-table-column prop="contact" label="联系人" width="150" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="orderStatus[row.status]?.type">{{ orderStatus[row.status]?.label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="重量" width="110"><template #default="{ row }">{{ num(row.total_weight) }} kg</template></el-table-column>
        <el-table-column label="金额" width="120"><template #default="{ row }">{{ money(row.total_amount) }}</template></el-table-column>
        <el-table-column label="创建时间"><template #default="{ row }">{{ dateTime(row.created_at) }}</template></el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Plus, Refresh, WarningFilled } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { tenantApi } from '../../api'
import { useAuthStore } from '../../stores/auth'
import StatCard from '../../components/StatCard.vue'
import ChartBox from '../../components/ChartBox.vue'
import { dateTime, money, num, orderStatus } from '../../utils/format'

const auth = useAuthStore()
const data = ref<any>({})
const today = dayjs().format('YYYY 年 M 月 D 日 dddd')

const greeting = computed(() => {
  const h = dayjs().hour()
  if (h < 6) return '凌晨好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 19) return '下午好'
  return '晚上好'
})

const load = async () => {
  data.value = await tenantApi.dashboard()
}

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0, right: 0, icon: 'circle', textStyle: { color: '#6d8178' } },
  grid: { left: 6, right: 10, top: 36, bottom: 8, containLabel: true },
  xAxis: {
    type: 'category',
    data: (data.value.trend || []).map((i: any) => dayjs(i.date).format('MM-DD')),
    axisLine: { lineStyle: { color: '#e4ece7' } },
    axisLabel: { color: '#87998f' }
  },
  yAxis: [
    { type: 'value', name: 'kg', splitLine: { lineStyle: { color: '#f0f5f2' } }, axisLabel: { color: '#87998f' } },
    { type: 'value', name: '元', splitLine: { show: false }, axisLabel: { color: '#87998f' } }
  ],
  series: [
    {
      name: '收货重量',
      type: 'bar',
      data: (data.value.trend || []).map((i: any) => i.weight),
      barWidth: 14,
      itemStyle: { borderRadius: [5, 5, 0, 0], color: '#8fbf3f' }
    },
    {
      name: '收货金额',
      type: 'line',
      yAxisIndex: 1,
      smooth: true,
      data: (data.value.trend || []).map((i: any) => i.amount),
      itemStyle: { color: '#0e6b50' },
      areaStyle: {
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: 'rgba(14,107,80,.18)' }, { offset: 1, color: 'rgba(14,107,80,0)' }]
        }
      }
    }
  ]
}))

const categoryOption = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}: {c} kg ({d}%)' },
  legend: { bottom: 0, icon: 'circle', textStyle: { color: '#6d8178' } },
  color: ['#0e6b50', '#4a9f7a', '#8fbf3f', '#d7b46a', '#6b9ac4', '#b08fc4'],
  series: [
    {
      type: 'pie',
      radius: ['46%', '68%'],
      center: ['50%', '43%'],
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
      label: { show: false },
      data: (data.value.categoryStruct || []).map((i: any) => ({ name: i.name, value: i.weight }))
    }
  ]
}))

onMounted(load)
</script>
