<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>销售与毛利</h2>
        <p>选批次出货、过磅对比、销售结算与毛利核算。毛利 = 销售额 − 批次成本 − 运费。</p>
      </div>
      <div style="display:flex;gap:10px">
        <el-button :icon="Plus" @click="openCustomer()">新增客户</el-button>
        <el-button type="primary" :icon="Van" @click="openSale()">新建销售单</el-button>
      </div>
    </div>

    <div class="grid-4">
      <StatCard label="销售总额" :value="money(profit.summary?.revenue)" icon="Wallet" tone="accent" :hint="`${profit.summary?.orders || 0} 笔出货`" />
      <StatCard label="批次成本" :value="money(profit.summary?.cost)" icon="Box" tone="blue" hint="按批次加权成本结转" />
      <StatCard label="运费支出" :value="money(profit.summary?.freight)" icon="Van" tone="amber" hint="已计入毛利核算" />
      <StatCard label="毛利" :value="money(profit.summary?.profit)" icon="TrendCharts" tone="violet">
        毛利率 <span class="up" style="margin-left:4px">{{ margin }}%</span>
      </StatCard>
    </div>

    <div class="panel panel-pad mt-18">
      <el-tabs v-model="tab">
        <el-tab-pane label="销售单" name="sales">
          <el-table :data="sales" v-loading="loading">
            <el-table-column prop="salesNo" label="销售单号" width="190">
              <template #default="{ row }"><span class="mono">{{ row.salesNo }}</span></template>
            </el-table-column>
            <el-table-column prop="customerName" label="客户" min-width="180" show-overflow-tooltip />
            <el-table-column prop="batchNo" label="批次" width="140">
              <template #default="{ row }"><span class="mono">{{ row.batchNo }}</span></template>
            </el-table-column>
            <el-table-column prop="categoryName" label="品类" width="110" />
            <el-table-column label="重量" width="110"><template #default="{ row }">{{ num(row.weight) }} kg</template></el-table-column>
            <el-table-column label="单价" width="100"><template #default="{ row }">¥{{ num(row.price, 4) }}</template></el-table-column>
            <el-table-column label="销售额" width="130"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
            <el-table-column label="运费" width="100"><template #default="{ row }">{{ money(row.freight) }}</template></el-table-column>
            <el-table-column label="毛利" width="130">
              <template #default="{ row }">
                <span :class="Number(row.profit) >= 0 ? 'text-success' : 'text-danger'" style="font-weight:700">{{ money(row.profit) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="出货时间" width="160"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
          </el-table>
          <el-pagination v-model:current-page="saleQuery.page" v-model:page-size="saleQuery.size" :total="saleTotal"
            layout="total, prev, pager, next" @change="loadSales" />
        </el-tab-pane>

        <el-tab-pane label="可售批次" name="batches">
          <el-table :data="openBatches" v-loading="loading">
            <el-table-column prop="batchNo" label="批次号" width="160">
              <template #default="{ row }"><span class="mono">{{ row.batchNo }}</span></template>
            </el-table-column>
            <el-table-column prop="categoryName" label="品类" width="130" />
            <el-table-column label="打包净重" width="120"><template #default="{ row }">{{ num(row.weight) }} kg</template></el-table-column>
            <el-table-column label="已售" width="110"><template #default="{ row }">{{ num(row.soldWeight) }} kg</template></el-table-column>
            <el-table-column label="剩余可售" width="130"><template #default="{ row }"><b>{{ num(row.remainingWeight) }} kg</b></template></el-table-column>
            <el-table-column label="成本均价" width="130"><template #default="{ row }">¥{{ num(row.avgCost, 4) }}</template></el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }"><el-tag size="small" :type="batchStatus[row.status]?.type">{{ batchStatus[row.status]?.label }}</el-tag></template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button size="small" type="primary" @click="openSale(row)">出货</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="毛利分析" name="profit">
          <div class="grid-2">
            <div>
              <div class="panel-title"><h3>近 30 天毛利趋势</h3></div>
              <ChartBox :option="profitOption" style="height:280px" />
            </div>
            <div>
              <div class="panel-title"><h3>品类毛利</h3></div>
              <el-table :data="profit.byCategory || []" size="small">
                <el-table-column prop="name" label="品类" min-width="100" />
                <el-table-column label="重量" width="100"><template #default="{ row }">{{ num(row.weight) }} kg</template></el-table-column>
                <el-table-column label="销售额" width="110"><template #default="{ row }">{{ money(row.revenue) }}</template></el-table-column>
                <el-table-column label="毛利" width="110">
                  <template #default="{ row }"><span :class="Number(row.profit) >= 0 ? 'text-success' : 'text-danger'">{{ money(row.profit) }}</span></template>
                </el-table-column>
              </el-table>
            </div>
          </div>
          <div class="mt-18">
            <div class="panel-title"><h3>客户毛利贡献</h3></div>
            <el-table :data="profit.byCustomer || []" size="small">
              <el-table-column prop="name" label="客户" min-width="220" />
              <el-table-column label="出货重量" width="140"><template #default="{ row }">{{ num(row.weight) }} kg</template></el-table-column>
              <el-table-column label="销售额" width="150"><template #default="{ row }">{{ money(row.revenue) }}</template></el-table-column>
              <el-table-column label="毛利" width="150">
                <template #default="{ row }"><span :class="Number(row.profit) >= 0 ? 'text-success' : 'text-danger'">{{ money(row.profit) }}</span></template>
              </el-table-column>
              <el-table-column />
            </el-table>
          </div>
        </el-tab-pane>

        <el-tab-pane label="客户档案" name="customers">
          <el-table :data="customers">
            <el-table-column prop="name" label="客户名称" min-width="220" />
            <el-table-column label="类型" width="110">
              <template #default="{ row }"><span class="pill grey">{{ row.type === 'SCRAP' ? '利废厂' : row.type === 'SUPPLIER' ? '供应商' : '渠道商' }}</span></template>
            </el-table-column>
            <el-table-column prop="creditCode" label="统一社会信用代码" width="200" />
            <el-table-column prop="contact" label="联系人" width="110" />
            <el-table-column prop="phone" label="电话" width="130" />
            <el-table-column label="结算方式" width="120">
              <template #default="{ row }">{{ row.settleType === 'CREDIT' ? `账期 ${row.creditDays} 天` : '现款' }}</template>
            </el-table-column>
            <el-table-column label="授信额度" width="130"><template #default="{ row }">{{ money(row.creditLimit) }}</template></el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }"><el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '正常' : '停用' }}</el-tag></template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="saleVisible" title="新建销售单" width="560px">
      <el-form :model="saleForm" label-width="96px">
        <el-form-item label="打包批次" required>
          <el-select v-model="saleForm.batchId" style="width:100%" @change="onBatchChange">
            <el-option v-for="b in openBatches" :key="b.id" :label="`${b.batchNo} · ${b.categoryName} · 剩余 ${num(b.remainingWeight)} kg`" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="利废厂客户" required>
          <el-select v-model="saleForm.customerId" style="width:100%">
            <el-option v-for="c in customers" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="出货重量">
          <el-input-number v-model="saleForm.weight" :min="0.1" :max="maxSaleWeight" :precision="1" style="width:180px" />
          <span class="muted" style="margin-left:10px;font-size:12px">批次剩余 {{ num(maxSaleWeight) }} kg</span>
        </el-form-item>
        <el-form-item label="销售单价">
          <el-input-number v-model="saleForm.price" :min="0" :precision="4" :step="0.01" style="width:180px" />
          <span class="muted" style="margin-left:10px;font-size:12px">成本 ¥{{ num(selectedBatch?.avgCost, 4) }}/kg</span>
        </el-form-item>
        <el-form-item label="运费"><el-input-number v-model="saleForm.freight" :min="0" :precision="2" style="width:180px" /></el-form-item>
        <el-form-item label="毛利预估">
          <div style="display:flex;gap:28px">
            <span>销售额 <b class="amount">{{ money(saleAmount) }}</b></span>
            <span>成本 <b>{{ money(saleCost) }}</b></span>
            <span>毛利 <b :class="saleProfit >= 0 ? 'text-success' : 'text-danger'">{{ money(saleProfit) }}</b></span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="saleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitSale">确认出货</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="customerVisible" title="新增客户档案" width="520px">
      <el-form :model="customerForm" label-width="110px">
        <el-form-item label="客户名称" required><el-input v-model="customerForm.name" /></el-form-item>
        <el-form-item label="客户类型">
          <el-select v-model="customerForm.type" style="width:100%">
            <el-option label="利废厂" value="SCRAP" />
            <el-option label="供应商" value="SUPPLIER" />
            <el-option label="渠道商" value="CHANNEL" />
          </el-select>
        </el-form-item>
        <el-form-item label="信用代码"><el-input v-model="customerForm.creditCode" /></el-form-item>
        <el-form-item label="联系人"><el-input v-model="customerForm.contact" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="customerForm.phone" /></el-form-item>
        <el-form-item label="结算方式">
          <el-radio-group v-model="customerForm.settleType">
            <el-radio-button value="CASH">现款</el-radio-button>
            <el-radio-button value="CREDIT">账期</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="customerForm.settleType === 'CREDIT'" label="账期天数">
          <el-select v-model="customerForm.creditDays" style="width:160px">
            <el-option label="30 天" :value="30" />
            <el-option label="60 天" :value="60" />
            <el-option label="90 天" :value="90" />
          </el-select>
        </el-form-item>
        <el-form-item label="授信额度"><el-input-number v-model="customerForm.creditLimit" :min="0" :step="10000" style="width:180px" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="customerVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveCustomer">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Van } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { tenantApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import ChartBox from '../../components/ChartBox.vue'
import { batchStatus, dateTime, money, num } from '../../utils/format'

const tab = ref('sales')
const loading = ref(false)
const saving = ref(false)
const sales = ref<any[]>([])
const saleTotal = ref(0)
const saleQuery = reactive({ page: 1, size: 10 })
const profit = ref<any>({})
const allBatches = ref<any[]>([])
const customers = ref<any[]>([])
const saleVisible = ref(false)
const customerVisible = ref(false)
const saleForm = reactive<any>({ batchId: undefined, customerId: undefined, weight: 1, price: 0, freight: 100 })
const customerForm = reactive<any>({ name: '', type: 'SCRAP', creditCode: '', contact: '', phone: '', settleType: 'CASH', creditDays: 30, creditLimit: 0 })

const margin = computed(() => {
  const revenue = Number(profit.value.summary?.revenue || 0)
  return revenue > 0 ? ((Number(profit.value.summary?.profit || 0) / revenue) * 100).toFixed(1) : '0.0'
})

const openBatches = computed(() => allBatches.value.filter((b) => ['OPEN', 'PARTIAL'].includes(b.status) && Number(b.remainingWeight) > 0))
const selectedBatch = computed(() => allBatches.value.find((b) => b.id === saleForm.batchId))
const maxSaleWeight = computed(() => Number(selectedBatch.value?.remainingWeight || 0))
const saleAmount = computed(() => Number(saleForm.weight || 0) * Number(saleForm.price || 0))
const saleCost = computed(() => Number(saleForm.weight || 0) * Number(selectedBatch.value?.avgCost || 0))
const saleProfit = computed(() => saleAmount.value - saleCost.value - Number(saleForm.freight || 0))

const loadSales = async () => {
  const data: any = await tenantApi.sales(saleQuery)
  sales.value = data.records
  saleTotal.value = data.total
}

const loadAll = async () => {
  loading.value = true
  try {
    const [p, b, c] = await Promise.all([
      tenantApi.profit(),
      tenantApi.batches({ page: 1, size: 100 }),
      tenantApi.customers()
    ])
    profit.value = p
    allBatches.value = (b as any).records
    customers.value = c as any
  } finally {
    loading.value = false
  }
}

const openSale = (batch?: any) => {
  Object.assign(saleForm, {
    batchId: batch?.id || openBatches.value[0]?.id,
    customerId: customers.value[0]?.id,
    weight: batch ? Number(batch.remainingWeight) : 1,
    price: batch ? Number((Number(batch.avgCost) * 1.28).toFixed(4)) : 0,
    freight: 100
  })
  saleVisible.value = true
}

const onBatchChange = () => {
  if (selectedBatch.value) {
    saleForm.weight = Number(selectedBatch.value.remainingWeight)
    saleForm.price = Number((Number(selectedBatch.value.avgCost) * 1.28).toFixed(4))
  }
}

const submitSale = async () => {
  if (!saleForm.batchId || !saleForm.customerId || !saleForm.weight) {
    ElMessage.warning('请选择批次、客户并填写出货重量')
    return
  }
  saving.value = true
  try {
    await tenantApi.createSale(saleForm)
    ElMessage.success('销售单已生成，毛利已核算')
    saleVisible.value = false
    await loadSales()
    await loadAll()
    tab.value = 'sales'
  } finally {
    saving.value = false
  }
}

const openCustomer = () => {
  Object.assign(customerForm, { name: '', type: 'SCRAP', creditCode: '', contact: '', phone: '', settleType: 'CASH', creditDays: 30, creditLimit: 0 })
  customerVisible.value = true
}

const saveCustomer = async () => {
  if (!customerForm.name) {
    ElMessage.warning('请输入客户名称')
    return
  }
  saving.value = true
  try {
    await tenantApi.saveCustomer({ ...customerForm })
    ElMessage.success('客户已保存')
    customerVisible.value = false
    customers.value = (await tenantApi.customers()) as any
  } finally {
    saving.value = false
  }
}

const profitOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0, right: 0, icon: 'circle', textStyle: { color: '#6d8178' } },
  grid: { left: 6, right: 12, top: 36, bottom: 8, containLabel: true },
  xAxis: {
    type: 'category',
    data: (profit.value.trend || []).map((i: any) => dayjs(i.date).format('MM-DD')),
    axisLine: { lineStyle: { color: '#e4ece7' } },
    axisLabel: { color: '#87998f' }
  },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f5f2' } }, axisLabel: { color: '#87998f' } },
  series: [
    { name: '销售额', type: 'bar', barWidth: 12, itemStyle: { borderRadius: [4, 4, 0, 0], color: '#cfe4d9' }, data: (profit.value.trend || []).map((i: any) => i.revenue) },
    { name: '毛利', type: 'line', smooth: true, itemStyle: { color: '#0e6b50' }, data: (profit.value.trend || []).map((i: any) => i.profit) }
  ]
}))

onMounted(async () => {
  await Promise.all([loadSales(), loadAll()])
})
</script>
