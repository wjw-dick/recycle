<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>报表中心</h2>
        <p>收货、品类结构、回收员产能与毛利分析。所有报表按租户数据权限过滤。</p>
      </div>
      <div style="display:flex;gap:10px">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" style="width:260px" @change="loadAll" />
        <el-button :icon="Refresh" @click="loadAll">刷新</el-button>
      </div>
    </div>

    <div class="grid-4">
      <StatCard label="完成订单" :value="daily.summary?.orders ?? 0" unit="单" icon="List" tone="accent" :hint="rangeText" />
      <StatCard label="收货重量" :value="num(daily.summary?.weight)" unit="kg" icon="Box" tone="blue" hint="按完成订单统计" />
      <StatCard label="收货金额" :value="money(daily.summary?.amount)" icon="Wallet" tone="amber" hint="按结算金额统计" />
      <StatCard label="客单价" :value="money(daily.summary?.avgAmount)" icon="TrendCharts" tone="violet" hint="金额 / 订单数" />
    </div>

    <div class="panel panel-pad mt-18">
      <el-tabs v-model="tab">
        <el-tab-pane label="收货日报" name="daily">
          <div class="panel-title"><h3>每日收货趋势</h3></div>
          <ChartBox :option="dailyTrendOption" style="height:300px" />
          <div class="grid-2 mt-18">
            <div>
              <div class="panel-title"><h3>站点对比</h3></div>
              <el-table :data="daily.byStation || []" size="small">
                <el-table-column prop="name" label="站点" min-width="120" />
                <el-table-column prop="orders" label="单量" width="80" />
                <el-table-column label="重量" width="110"><template #default="{ row }">{{ num(row.weight) }} kg</template></el-table-column>
                <el-table-column label="金额" width="120"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
                <el-table-column />
              </el-table>
            </div>
            <div>
              <div class="panel-title"><h3>回收员产能</h3></div>
              <el-table :data="daily.byCollector || []" size="small">
                <el-table-column prop="name" label="回收员" min-width="110" />
                <el-table-column prop="orders" label="单量" width="80" />
                <el-table-column label="重量" width="110"><template #default="{ row }">{{ num(row.weight) }} kg</template></el-table-column>
                <el-table-column label="金额" width="120"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
                <el-table-column />
              </el-table>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="品类结构" name="category">
          <div class="grid-2">
            <div>
              <div class="panel-title"><h3>品类重量占比</h3></div>
              <ChartBox :option="categoryOption" style="height:300px" />
            </div>
            <div>
              <div class="panel-title"><h3>品类明细</h3></div>
              <el-table :data="category.rows || []" size="small">
                <el-table-column prop="name" label="品类" min-width="110" />
                <el-table-column label="净重" width="110"><template #default="{ row }">{{ num(row.weight) }} kg</template></el-table-column>
                <el-table-column label="金额" width="120"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
                <el-table-column prop="records" label="称重笔数" width="100" />
              </el-table>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="回收员报表" name="collector">
          <div class="panel-title">
            <h3>期间产能对比 <span class="sub">按重量</span></h3>
            <span class="muted" style="font-size:12px">合计 {{ num(collector.totalWeight) }} kg</span>
          </div>
          <ChartBox :option="collectorOption" style="height:280px" />
          <el-table :data="collector.rows || []" size="small" style="margin-top:18px">
            <el-table-column prop="name" label="回收员" width="120" />
            <el-table-column label="期间单量" width="100"><template #default="{ row }">{{ row.period_orders }} 单</template></el-table-column>
            <el-table-column label="完成单量" width="100"><template #default="{ row }">{{ row.completed }} 单</template></el-table-column>
            <el-table-column label="期间重量" width="120"><template #default="{ row }">{{ num(row.period_weight) }} kg</template></el-table-column>
            <el-table-column label="期间金额" width="120"><template #default="{ row }">{{ money(row.period_amount) }}</template></el-table-column>
            <el-table-column label="累计单量" width="100"><template #default="{ row }">{{ row.total_orders }}</template></el-table-column>
            <el-table-column label="诚信分" width="100"><template #default="{ row }"><b>{{ row.credit_score }}</b></template></el-table-column>
            <el-table-column />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { tenantApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import ChartBox from '../../components/ChartBox.vue'
import { money, num } from '../../utils/format'

const tab = ref('daily')
const dateRange = ref<[string, string]>([dayjs().subtract(6, 'day').format('YYYY-MM-DD'), dayjs().format('YYYY-MM-DD')])
const daily = ref<any>({})
const collector = ref<any>({})
const category = ref<any>({})

const rangeText = computed(() => `${dateRange.value?.[0]} 至 ${dateRange.value?.[1]}`)

const loadAll = async () => {
  const params = { startDate: dateRange.value?.[0], endDate: dateRange.value?.[1] }
  const [d, c, cat] = await Promise.all([
    tenantApi.reportDaily(params),
    tenantApi.reportCollector(params),
    tenantApi.reportCategory(params)
  ])
  daily.value = d
  collector.value = c
  category.value = cat
}

const dailyTrendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0, right: 0, icon: 'circle', textStyle: { color: '#6d8178' } },
  grid: { left: 6, right: 12, top: 36, bottom: 8, containLabel: true },
  xAxis: {
    type: 'category',
    data: (daily.value.byDate || []).map((i: any) => dayjs(i.date).format('MM-DD')),
    axisLine: { lineStyle: { color: '#e4ece7' } },
    axisLabel: { color: '#87998f' }
  },
  yAxis: [
    { type: 'value', name: 'kg', splitLine: { lineStyle: { color: '#f0f5f2' } }, axisLabel: { color: '#87998f' } },
    { type: 'value', name: '元', splitLine: { show: false }, axisLabel: { color: '#87998f' } }
  ],
  series: [
    { name: '重量', type: 'bar', barWidth: 18, itemStyle: { borderRadius: [5, 5, 0, 0], color: '#8fbf3f' }, data: (daily.value.byDate || []).map((i: any) => i.weight) },
    { name: '金额', type: 'line', yAxisIndex: 1, smooth: true, itemStyle: { color: '#0e6b50' }, data: (daily.value.byDate || []).map((i: any) => i.amount) }
  ]
}))

const categoryOption = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}: {c} kg ({d}%)' },
  legend: { bottom: 0, icon: 'circle', textStyle: { color: '#6d8178' } },
  color: ['#0e6b50', '#4a9f7a', '#8fbf3f', '#d7b46a', '#6b9ac4', '#b08fc4'],
  series: [
    {
      type: 'pie', radius: ['46%', '68%'], center: ['50%', '45%'],
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
      label: { show: false },
      data: (category.value.rows || []).map((i: any) => ({ name: i.name, value: i.weight }))
    }
  ]
}))

const collectorOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 6, right: 12, top: 20, bottom: 8, containLabel: true },
  xAxis: {
    type: 'category',
    data: (collector.value.rows || []).map((i: any) => i.name),
    axisLine: { lineStyle: { color: '#e4ece7' } },
    axisLabel: { color: '#87998f' }
  },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f5f2' } }, axisLabel: { color: '#87998f' } },
  series: [
    {
      type: 'bar', barWidth: 26, data: (collector.value.rows || []).map((i: any) => i.period_weight),
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: '#2f9e71' }, { offset: 1, color: '#cfe6da' }]
        }
      }
    }
  ]
}))

onMounted(loadAll)
</script>
