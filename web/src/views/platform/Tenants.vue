<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>租户管理</h2>
        <p>开通、停用、续期与配额管理。平台端仅查看聚合指标，不触碰租户业务明细。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">开通租户</el-button>
    </div>

    <div class="panel panel-pad">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索企业名称 / 编码 / 联系人" clearable style="width:280px" @keyup.enter="load">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width:140px" @change="load">
          <el-option v-for="(v, k) in tenantStatus" :key="k" :label="v.label" :value="k" />
        </el-select>
        <el-button :icon="Refresh" @click="load">刷新</el-button>
        <div class="spacer"></div>
        <span class="muted" style="font-size:12px">共 {{ total }} 家租户</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="企业" min-width="220">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:12px">
              <div class="tenant-avatar">{{ row.name.slice(0, 1) }}</div>
              <div>
                <div style="font-weight:600;color:#223c30">{{ row.name }}</div>
                <div class="muted" style="font-size:11px;margin-top:2px">{{ row.tenantCode }} · {{ row.industry }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="planName" label="套餐" width="100" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="tenantStatus[row.status]?.type" effect="light">{{ tenantStatus[row.status]?.label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="到期时间" width="160">
          <template #default="{ row }">
            <span :class="daysLeft(row.expireAt) <= 7 ? 'text-warning' : ''">{{ dateTime(row.expireAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="配额使用" width="180">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:8px">
              <el-progress :percentage="row.usageRate" :stroke-width="7" :show-text="false" :color="usageColor(row.usageRate)" style="flex:1" />
              <span style="font-size:12px;color:#6d8178;width:34px">{{ row.usageRate }}%</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="contact" label="联系人" width="100" />
        <el-table-column prop="phone" label="电话" width="130" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button link type="primary" @click="openRenew(row)">续期</el-button>
            <el-dropdown trigger="click" @command="(cmd: string) => onAction(cmd, row)">
              <el-button link type="primary">更多<el-icon><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="toggle">{{ row.status === 'SUSPENDED' ? '恢复启用' : '停用租户' }}</el-dropdown-item>
                  <el-dropdown-item command="reset">重置管理员密码</el-dropdown-item>
                  <el-dropdown-item command="arrears">标记欠费</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
        :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
    </div>

    <!-- 开通租户 -->
    <el-dialog v-model="createVisible" title="开通租户" width="560px" destroy-on-close>
      <el-form :model="createForm" label-width="100px">
        <el-form-item label="企业名称" required>
          <el-input v-model="createForm.name" placeholder="请输入营业执照上的企业名称" />
        </el-form-item>
        <el-form-item label="细分类型">
          <el-select v-model="createForm.industry" style="width:100%">
            <el-option label="综合回收" value="综合回收" />
            <el-option label="废纸专营" value="废纸专营" />
            <el-option label="废金属" value="废金属" />
            <el-option label="家电回收" value="家电回收" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="createForm.contact" placeholder="负责人姓名" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="createForm.phone" placeholder="手机号" />
        </el-form-item>
        <el-form-item label="套餐" required>
          <el-select v-model="createForm.planId" style="width:100%" placeholder="选择套餐">
            <el-option v-for="p in plans" :key="p.id" :label="`${p.name} · ¥${p.priceMonth}/月`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="试用天数">
          <el-input-number v-model="createForm.trialDays" :min="0" :max="90" />
          <span class="muted" style="margin-left:10px;font-size:12px">到期后可续费转为正式版</span>
        </el-form-item>
        <el-form-item label="管理员账号">
          <el-input v-model="createForm.adminUsername" placeholder="默认 admin" />
        </el-form-item>
        <el-form-item label="初始密码">
          <el-input v-model="createForm.adminPassword" placeholder="默认 Admin@123" />
        </el-form-item>
      </el-form>
      <div class="alert-banner" style="margin:0">
        <el-icon><InfoFilled /></el-icon>
        开通后将自动初始化默认站点、品类树、价格表与系统参数，约需 3 分钟生效。
      </div>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">确认开通</el-button>
      </template>
    </el-dialog>

    <!-- 续期 -->
    <el-dialog v-model="renewVisible" title="租户续期" width="420px">
      <p class="muted" style="margin-top:0">为 <b style="color:#223c30">{{ current?.name }}</b> 续期，当前到期：{{ dateTime(current?.expireAt) }}</p>
      <el-form label-width="90px">
        <el-form-item label="续期时长">
          <el-radio-group v-model="renewMonths">
            <el-radio-button :value="1">1 个月</el-radio-button>
            <el-radio-button :value="3">3 个月</el-radio-button>
            <el-radio-button :value="6">6 个月</el-radio-button>
            <el-radio-button :value="12">1 年</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renewVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRenew">确认续期</el-button>
      </template>
    </el-dialog>

    <!-- 详情 -->
    <el-drawer v-model="detailVisible" title="租户详情" size="620px">
      <div v-if="detail">
        <div class="detail-hero">
          <div class="avatar-lg">{{ detail.tenant.name.slice(0, 1) }}</div>
          <div style="flex:1">
            <div style="font-size:18px;font-weight:700">{{ detail.tenant.name }}</div>
            <div class="muted" style="font-size:12px;margin-top:4px">
              {{ detail.tenant.tenantCode }} · {{ detail.tenant.industry }} · 开通于 {{ dateOnly(detail.tenant.createdAt) }}
            </div>
          </div>
          <el-tag :type="tenantStatus[detail.tenant.status]?.type">{{ tenantStatus[detail.tenant.status]?.label }}</el-tag>
        </div>

        <div class="detail-grid mt-24">
          <div class="k">套餐</div><div class="v">{{ detail.plan?.name || '-' }} · ¥{{ detail.plan?.priceMonth || 0 }}/月</div>
          <div class="k">联系人</div><div class="v">{{ detail.tenant.contact }} · {{ detail.tenant.phone }}</div>
          <div class="k">到期时间</div><div class="v">{{ dateTime(detail.tenant.expireAt) }}</div>
          <div class="k">管理员账号</div><div class="v">{{ detail.tenant.adminUsername }}</div>
        </div>

        <h4 style="margin:26px 0 14px">五类配额</h4>
        <div class="quota-grid">
          <div v-for="q in quotaList" :key="q.key" class="quota-item">
            <div class="q-top"><span>{{ q.label }}</span><b>{{ q.used }} / {{ q.limit }}</b></div>
            <el-progress :percentage="q.rate" :stroke-width="7" :color="usageColor(q.rate)" />
          </div>
        </div>

        <h4 style="margin:26px 0 14px">近期账单</h4>
        <el-table :data="detail.bills" size="small">
          <el-table-column prop="period" label="账期" width="90" />
          <el-table-column prop="bill_no" label="账单号" min-width="150" />
          <el-table-column label="金额" width="100"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><el-tag size="small" :type="billStatus[row.status]?.type">{{ billStatus[row.status]?.label }}</el-tag></template>
          </el-table-column>
        </el-table>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { InfoFilled, Plus, Refresh, Search } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { platformApi } from '../../api'
import { billStatus, dateOnly, dateTime, money, tenantStatus } from '../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const plans = ref<any[]>([])
const query = reactive({ page: 1, size: 10, status: '', keyword: '' })

const createVisible = ref(false)
const createForm = reactive<any>({
  name: '', industry: '综合回收', contact: '', phone: '', planId: undefined,
  trialDays: 14, adminUsername: 'admin', adminPassword: 'Admin@123'
})

const renewVisible = ref(false)
const renewMonths = ref(12)
const current = ref<any>(null)
const detailVisible = ref(false)
const detail = ref<any>(null)

const quotaList = computed(() => {
  if (!detail.value) return []
  const map: any = { seat: '账号席位', store: '站点', storage: '存储 (GB)', sms: '短信 / 月', api: 'API / 月' }
  return Object.keys(map).map((key) => {
    const q = detail.value.quota[key] || { used: 0, limit: 0 }
    return { key, label: map[key], used: q.used, limit: q.limit, rate: q.limit ? Math.min(100, Math.round((q.used / q.limit) * 100)) : 0 }
  })
})

const load = async () => {
  loading.value = true
  try {
    const data: any = await platformApi.tenants(query)
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const loadPlans = async () => {
  plans.value = (await platformApi.plans()) as any
}

const openCreate = () => {
  Object.assign(createForm, {
    name: '', industry: '综合回收', contact: '', phone: '', planId: plans.value.find((p: any) => p.name === '专业版')?.id,
    trialDays: 14, adminUsername: 'admin', adminPassword: 'Admin@123'
  })
  createVisible.value = true
}

const submitCreate = async () => {
  if (!createForm.name || !createForm.planId) {
    ElMessage.warning('请填写企业名称并选择套餐')
    return
  }
  saving.value = true
  try {
    await platformApi.createTenant(createForm)
    ElMessage.success('租户开通成功，默认数据已初始化')
    createVisible.value = false
    query.page = 1
    load()
  } finally {
    saving.value = false
  }
}

const openRenew = (row: any) => {
  current.value = row
  renewMonths.value = 12
  renewVisible.value = true
}

const submitRenew = async () => {
  saving.value = true
  try {
    await platformApi.renew(current.value.id, renewMonths.value)
    ElMessage.success('续期成功')
    renewVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const openDetail = async (row: any) => {
  detail.value = await platformApi.tenantDetail(row.id)
  detailVisible.value = true
}

const onAction = async (cmd: string, row: any) => {
  if (cmd === 'toggle') {
    const target = row.status === 'SUSPENDED' ? 'ACTIVE' : 'SUSPENDED'
    let reason = ''
    if (target === 'SUSPENDED') {
      const res = await ElMessageBox.prompt('停用后该租户将无法登录，所有接口返回 403。请填写停用原因：', '停用租户', {
        confirmButtonText: '确认停用', cancelButtonText: '取消', inputPlaceholder: '停用原因（必填）',
        inputValidator: (v) => !!v || '请填写停用原因'
      })
      reason = res.value
    } else {
      await ElMessageBox.confirm('确认恢复该租户服务？', '恢复启用', { type: 'warning' })
    }
    await platformApi.updateStatus(row.id, { status: target, reason })
    ElMessage.success('状态已更新')
    load()
  }
  if (cmd === 'reset') {
    const res = await ElMessageBox.prompt('请输入新的管理员密码（至少 6 位）：', '重置管理员密码', {
      inputType: 'password', inputValidator: (v) => (v && v.length >= 6) || '密码至少 6 位'
    })
    await platformApi.resetPwd(row.id, res.value)
    ElMessage.success('密码已重置')
  }
  if (cmd === 'arrears') {
    await ElMessageBox.confirm('标记为欠费后，租户只可查看与导出，不可新增订单与收款。', '标记欠费', { type: 'warning' })
    await platformApi.updateStatus(row.id, { status: 'ARREARS', reason: '人工标记欠费' })
    ElMessage.success('已标记欠费')
    load()
  }
}

const daysLeft = (d: string) => (d ? dayjs(d).diff(dayjs(), 'day') : 999)
const usageColor = (rate: number) => (rate >= 90 ? '#d9534f' : rate >= 80 ? '#d99a2b' : '#2f9e71')

onMounted(async () => {
  await loadPlans()
  load()
})
</script>

<style scoped>
.tenant-avatar {
  width: 38px; height: 38px; border-radius: 11px; flex: none;
  background: linear-gradient(140deg, #e7f4ee, #d2eadf);
  color: #0e6b50; font-weight: 700; display: grid; place-items: center; font-size: 15px;
}
.detail-hero { display: flex; align-items: center; gap: 16px; }
.avatar-lg {
  width: 56px; height: 56px; border-radius: 16px;
  background: linear-gradient(140deg, #0e6b50, #7fae3b); color: #fff;
  font-size: 22px; font-weight: 700; display: grid; place-items: center;
}
.quota-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px 22px; }
.quota-item .q-top { display: flex; justify-content: space-between; font-size: 12px; color: #6d8178; margin-bottom: 7px; }
.quota-item .q-top b { color: #2a463a; }
</style>
