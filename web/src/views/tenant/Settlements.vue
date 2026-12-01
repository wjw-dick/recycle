<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>结算中心</h2>
        <p>钱包余额、流水、冻结与提现审核。流水不可修改，冲正生成反向流水；提现失败原路退回。</p>
      </div>
      <el-button :icon="Refresh" @click="loadAll">刷新</el-button>
    </div>

    <div class="grid-4">
      <StatCard label="钱包余额合计" :value="money(totalBalance)" icon="Wallet" tone="accent" hint="全部会员与回收员" />
      <StatCard label="冻结金额" :value="money(totalFrozen)" icon="Lock" tone="amber" hint="提现审核中" />
      <StatCard label="累计收入" :value="money(totalIncome)" icon="TrendCharts" tone="blue" hint="回收结算累计" />
      <StatCard label="待审核提现" :value="pendingCount" unit="笔" icon="DocumentChecked" tone="violet" hint="需财务逐笔确认" />
    </div>

    <div class="panel panel-pad mt-18">
      <el-tabs v-model="tab">
        <el-tab-pane label="钱包账户" name="wallets">
          <div class="toolbar">
            <el-input v-model="walletQuery.keyword" placeholder="搜索账户名称" clearable style="width:240px" @keyup.enter="loadWallets">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="walletQuery.ownerType" placeholder="全部类型" clearable style="width:140px" @change="loadWallets">
              <el-option label="会员" value="MEMBER" />
              <el-option label="回收员" value="COLLECTOR" />
            </el-select>
            <el-button type="primary" plain @click="loadWallets">查询</el-button>
          </div>
          <el-table :data="wallets" v-loading="loading">
            <el-table-column label="账户" min-width="200">
              <template #default="{ row }">
                <div style="display:flex;align-items:center;gap:10px">
                  <div class="w-avatar">{{ row.ownerName?.slice(0, 1) || '账' }}</div>
                  <div>
                    <div style="font-weight:600;color:#2a463a">{{ row.ownerName }}</div>
                    <div class="muted" style="font-size:11px">{{ row.ownerType === 'MEMBER' ? '会员' : '回收员' }}钱包</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="可用余额" width="150"><template #default="{ row }"><span class="amount" style="font-size:16px">{{ money(row.balance) }}</span></template></el-table-column>
            <el-table-column label="冻结金额" width="130"><template #default="{ row }">{{ money(row.frozen) }}</template></el-table-column>
            <el-table-column label="累计收入" width="140"><template #default="{ row }">{{ money(row.totalIncome) }}</template></el-table-column>
            <el-table-column label="开户时间" width="170"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openTxns(row)">流水</el-button>
                <el-button link type="warning" @click="openAdjust(row)">调账</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination v-model:current-page="walletQuery.page" v-model:page-size="walletQuery.size" :total="walletTotal"
            layout="total, prev, pager, next" @change="loadWallets" />
        </el-tab-pane>

        <el-tab-pane label="提现审核" name="withdrawals">
          <div class="toolbar">
            <el-select v-model="withdrawQuery.status" placeholder="全部状态" clearable style="width:140px" @change="loadWithdrawals">
              <el-option label="待审核" value="PENDING" />
              <el-option label="已打款" value="APPROVED" />
              <el-option label="已驳回" value="REJECTED" />
            </el-select>
            <span class="muted" style="font-size:12px">首次提现需人工审核；单笔上限 5,000 元，日累计 20,000 元（可配置）</span>
          </div>
          <el-table :data="withdrawals" v-loading="loading">
            <el-table-column prop="withdrawNo" label="提现单号" width="190">
              <template #default="{ row }"><span class="mono">{{ row.withdrawNo }}</span></template>
            </el-table-column>
            <el-table-column prop="ownerName" label="申请人" width="130" />
            <el-table-column label="类型" width="90">
              <template #default="{ row }"><span class="pill grey">{{ row.ownerType === 'MEMBER' ? '会员' : '回收员' }}</span></template>
            </el-table-column>
            <el-table-column label="提现金额" width="140"><template #default="{ row }"><span class="amount">{{ money(row.amount) }}</span></template></el-table-column>
            <el-table-column prop="accountInfo" label="收款账户" min-width="170" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }"><el-tag size="small" :type="withdrawStatus[row.status]?.type">{{ withdrawStatus[row.status]?.label }}</el-tag></template>
            </el-table-column>
            <el-table-column label="申请时间" width="160"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
            <el-table-column label="审核时间" width="160"><template #default="{ row }">{{ row.reviewedAt ? dateTime(row.reviewedAt) : '-' }}</template></el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <template v-if="row.status === 'PENDING'">
                  <el-button link type="success" @click="approve(row)">通过</el-button>
                  <el-button link type="danger" @click="reject(row)">驳回</el-button>
                </template>
                <span v-else-if="row.rejectReason" class="muted" style="font-size:12px">{{ row.rejectReason }}</span>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination v-model:current-page="withdrawQuery.page" v-model:page-size="withdrawQuery.size" :total="withdrawTotal"
            layout="total, prev, pager, next" @change="loadWithdrawals" />
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-drawer v-model="txnVisible" :title="`${currentWallet?.ownerName} · 钱包流水`" size="600px">
      <el-table :data="txns" v-loading="loading">
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <span class="pill" :class="row.amount >= 0 ? 'green' : 'red'">{{ txnType[row.type] || row.type }}</span>
          </template>
        </el-table-column>
        <el-table-column label="金额" width="120">
          <template #default="{ row }">
            <b :class="row.amount >= 0 ? 'text-success' : 'text-danger'">{{ row.amount >= 0 ? '+' : '' }}{{ money(row.amount) }}</b>
          </template>
        </el-table-column>
        <el-table-column label="余额" width="110"><template #default="{ row }">{{ money(row.balanceAfter) }}</template></el-table-column>
        <el-table-column prop="remark" label="说明" min-width="160" />
        <el-table-column label="时间" width="150"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
      </el-table>
    </el-drawer>

    <el-dialog v-model="adjustVisible" title="钱包调账" width="440px">
      <p class="muted" style="margin-top:0">{{ currentWallet?.ownerName }} · 当前余额 {{ money(currentWallet?.balance) }}</p>
      <el-form label-width="80px">
        <el-form-item label="调账金额">
          <el-input-number v-model="adjustForm.amount" :precision="2" :step="10" style="width:180px" />
          <span class="muted" style="margin-left:8px;font-size:12px">正数增加，负数扣减</span>
        </el-form-item>
        <el-form-item label="调账原因"><el-input v-model="adjustForm.remark" placeholder="需填写调账原因，写入审计" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAdjust">确认调账</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import { tenantApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import { dateTime, money, withdrawStatus } from '../../utils/format'

const tab = ref('wallets')
const loading = ref(false)
const saving = ref(false)
const allWallets = ref<any[]>([])
const wallets = ref<any[]>([])
const walletTotal = ref(0)
const walletQuery = reactive({ page: 1, size: 10, keyword: '', ownerType: '' })
const withdrawals = ref<any[]>([])
const withdrawTotal = ref(0)
const withdrawQuery = reactive({ page: 1, size: 10, status: '' })
const txnVisible = ref(false)
const txns = ref<any[]>([])
const currentWallet = ref<any>(null)
const adjustVisible = ref(false)
const adjustForm = reactive<any>({ amount: 0, remark: '' })

const txnType: any = { INCOME: '回收结算', WITHDRAW: '提现打款', FROZEN: '提现冻结', UNFROZEN: '解冻退回', ADJUST: '手工调账', REVERSAL: '冲正' }

const totalBalance = computed(() => allWallets.value.reduce((s, w) => s + Number(w.balance || 0), 0))
const totalFrozen = computed(() => allWallets.value.reduce((s, w) => s + Number(w.frozen || 0), 0))
const totalIncome = computed(() => allWallets.value.reduce((s, w) => s + Number(w.totalIncome || 0), 0))
const pendingCount = computed(() => withdrawals.value.filter((w) => w.status === 'PENDING').length)

const loadWallets = async () => {
  loading.value = true
  try {
    const data: any = await tenantApi.wallets(walletQuery)
    wallets.value = data.records
    walletTotal.value = data.total
    const all: any = await tenantApi.wallets({ page: 1, size: 100 })
    allWallets.value = all.records
  } finally {
    loading.value = false
  }
}

const loadWithdrawals = async () => {
  const data: any = await tenantApi.withdrawals(withdrawQuery)
  withdrawals.value = data.records
  withdrawTotal.value = data.total
}

const loadAll = async () => {
  await Promise.all([loadWallets(), loadWithdrawals()])
}

const openTxns = async (wallet: any) => {
  currentWallet.value = wallet
  const data: any = await tenantApi.transactions(wallet.id, { page: 1, size: 100 })
  txns.value = data.records
  txnVisible.value = true
}

const openAdjust = (wallet: any) => {
  currentWallet.value = wallet
  Object.assign(adjustForm, { amount: 0, remark: '' })
  adjustVisible.value = true
}

const submitAdjust = async () => {
  if (!adjustForm.amount) {
    ElMessage.warning('请输入调账金额')
    return
  }
  saving.value = true
  try {
    await tenantApi.adjustWallet(currentWallet.value.id, adjustForm)
    ElMessage.success('调账成功')
    adjustVisible.value = false
    loadAll()
  } finally {
    saving.value = false
  }
}

const approve = async (row: any) => {
  await ElMessageBox.confirm(`确认向 ${row.ownerName} 打款 ${money(row.amount)}（${row.accountInfo}）？`, '提现审核', { type: 'info' })
  await tenantApi.approveWithdraw(row.id)
  ElMessage.success('已审核通过并完成打款')
  loadAll()
}

const reject = async (row: any) => {
  const res = await ElMessageBox.prompt('请填写驳回原因：', '驳回提现', {
    confirmButtonText: '确认驳回', cancelButtonText: '取消', inputValidator: (v) => !!v || '请填写驳回原因'
  })
  await tenantApi.rejectWithdraw(row.id, res.value)
  ElMessage.success('已驳回，金额退回钱包')
  loadAll()
}

onMounted(loadAll)
</script>

<style scoped>
.w-avatar {
  width: 36px; height: 36px; border-radius: 50%; flex: none;
  background: linear-gradient(140deg, #e7f4ee, #d3ebdf); color: #0e6b50;
  display: grid; place-items: center; font-weight: 700;
}
</style>
