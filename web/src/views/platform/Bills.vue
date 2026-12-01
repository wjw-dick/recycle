<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>账单与收款</h2>
        <p>按月生成租户账单、登记收款与作废重开。账单金额不可手改。</p>
      </div>
      <el-button type="primary" :icon="Money" @click="generateVisible = true">生成月度账单</el-button>
    </div>

    <div class="panel panel-pad">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索租户 / 账单号" clearable style="width:260px" @keyup.enter="load">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width:130px" @change="load">
          <el-option label="未支付" value="UNPAID" />
          <el-option label="已支付" value="PAID" />
          <el-option label="已作废" value="VOID" />
        </el-select>
        <el-button :icon="Refresh" @click="load">刷新</el-button>
        <div class="spacer"></div>
        <span class="muted" style="font-size:12px">共 {{ total }} 张账单</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="billNo" label="账单号" width="170">
          <template #default="{ row }"><span class="mono">{{ row.billNo }}</span></template>
        </el-table-column>
        <el-table-column prop="tenantName" label="租户" min-width="190" show-overflow-tooltip />
        <el-table-column prop="period" label="账期" width="100" />
        <el-table-column prop="planName" label="套餐" width="100" />
        <el-table-column label="金额" width="130">
          <template #default="{ row }"><span class="amount">{{ money(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="billStatus[row.status]?.type">{{ billStatus[row.status]?.label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="payMethod" label="收款方式" width="110" />
        <el-table-column label="收款时间" width="160">
          <template #default="{ row }">{{ row.paidAt ? dateTime(row.paidAt) : '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'UNPAID'" link type="primary" @click="pay(row)">登记收款</el-button>
            <el-button v-if="row.status !== 'VOID'" link type="danger" @click="voidBill(row)">作废</el-button>
            <span v-if="row.status === 'VOID'" class="muted" style="font-size:12px">已关闭</span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
        :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
    </div>

    <el-dialog v-model="generateVisible" title="生成月度账单" width="420px">
      <p class="muted" style="margin-top:0">按租户当前套餐月费生成账单，已存在同账期账单的租户会自动跳过。</p>
      <el-form label-width="80px">
        <el-form-item label="账期">
          <el-date-picker v-model="period" type="month" value-format="YYYY-MM" placeholder="选择账期" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="generateVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="generate">确认生成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Money, Refresh, Search } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { platformApi } from '../../api'
import { billStatus, dateTime, money } from '../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const query = reactive({ page: 1, size: 10, status: '', keyword: '' })
const generateVisible = ref(false)
const period = ref(dayjs().format('YYYY-MM'))

const load = async () => {
  loading.value = true
  try {
    const data: any = await platformApi.bills(query)
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const generate = async () => {
  saving.value = true
  try {
    const count: any = await platformApi.generateBills(period.value)
    ElMessage.success(`账单生成完成，新增 ${count} 张`)
    generateVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const pay = async (row: any) => {
  await ElMessageBox.confirm(`确认登记 ${row.tenantName} 的账单收款 ${money(row.amount)}？`, '登记收款', { type: 'info' })
  await platformApi.payBill(row.id)
  ElMessage.success('收款已登记')
  load()
}

const voidBill = async (row: any) => {
  await ElMessageBox.confirm('作废后不可恢复，确认作废该账单？', '作废账单', { type: 'warning' })
  await platformApi.voidBill(row.id)
  ElMessage.success('账单已作废')
  load()
}

onMounted(load)
</script>
