<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>订单中心</h2>
        <p>上门回收、站点交投与企业清运统一管理，支持指派、改派、称重结算与全流程追溯。</p>
      </div>
      <div style="display:flex;gap:10px">
        <el-button :icon="Refresh" @click="load">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新建订单</el-button>
      </div>
    </div>

    <div class="panel panel-pad">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="订单号 / 手机号 / 联系人 / 地址" clearable style="width:280px" @keyup.enter="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width:140px" @change="search">
          <el-option v-for="(v, k) in orderStatus" :key="k" :label="v.label" :value="k" />
        </el-select>
        <el-select v-model="query.type" placeholder="全部类型" clearable style="width:140px" @change="search">
          <el-option label="上门回收" value="HOME" />
          <el-option label="站点交投" value="STATION" />
          <el-option label="企业清运" value="ENTERPRISE" />
        </el-select>
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" style="width:250px" @change="search" />
        <el-button type="primary" plain @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="spacer"></div>
        <span class="muted" style="font-size:12px">共 {{ total }} 单</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="订单号" width="190">
          <template #default="{ row }">
            <el-button link type="primary" class="mono" @click="openDetail(row.id)">{{ row.orderNo }}</el-button>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <span class="pill" :class="row.type === 'ENTERPRISE' ? 'blue' : 'green'">{{ orderType[row.type] || row.type }}</span>
          </template>
        </el-table-column>
        <el-table-column label="联系人" width="150">
          <template #default="{ row }">
            <div style="font-weight:600;color:#2a463a">{{ row.contact || '-' }}</div>
            <div class="muted" style="font-size:11px;margin-top:2px">{{ row.phone }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="address" label="地址" min-width="200" show-overflow-tooltip />
        <el-table-column prop="stationName" label="站点" width="110" />
        <el-table-column label="回收员" width="100">
          <template #default="{ row }">{{ row.collectorName || '待指派' }}</template>
        </el-table-column>
        <el-table-column label="重量 / 金额" width="140">
          <template #default="{ row }">
            <div style="font-weight:600">{{ row.totalWeight ? `${num(row.totalWeight)} kg` : '待称重' }}</div>
            <div class="muted" style="font-size:11px">{{ row.totalAmount ? money(row.totalAmount) : '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="orderStatus[row.status]?.type">{{ orderStatus[row.status]?.label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="160">
          <template #default="{ row }">{{ dateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">详情</el-button>
            <el-button v-if="['PENDING_ASSIGN', 'ACCEPTED'].includes(row.status)" link type="primary" @click="openAssign(row)">指派</el-button>
            <el-button v-if="['ARRIVED', 'WEIGHING'].includes(row.status)" link type="success" @click="openWeigh(row)">称重</el-button>
            <el-button v-if="['PENDING_ASSIGN', 'ACCEPTED', 'DEPARTED'].includes(row.status)" link type="danger" @click="cancelOrder(row)">取消</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
        :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
    </div>

    <!-- 新建订单 -->
    <el-dialog v-model="createVisible" title="新建回收订单" width="720px" destroy-on-close>
      <el-form :model="createForm" label-width="90px">
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:0 18px">
          <el-form-item label="订单类型">
            <el-select v-model="createForm.type" style="width:100%">
              <el-option label="上门回收" value="HOME" />
              <el-option label="站点交投" value="STATION" />
              <el-option label="企业清运" value="ENTERPRISE" />
            </el-select>
          </el-form-item>
          <el-form-item label="站点">
            <el-select v-model="createForm.stationId" style="width:100%">
              <el-option v-for="s in options.stations" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="会员">
            <el-select v-model="createForm.memberId" clearable placeholder="可选，散客可不选" style="width:100%" @change="onMemberChange">
              <el-option v-for="m in options.members" :key="m.id" :label="m.name" :value="m.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="联系人" required>
            <el-input v-model="createForm.contact" placeholder="客户姓名" />
          </el-form-item>
          <el-form-item label="联系电话" required>
            <el-input v-model="createForm.phone" placeholder="手机号" />
          </el-form-item>
          <el-form-item label="预约时间">
            <el-date-picker v-model="createForm.appointmentStart" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择上门时段" style="width:100%" />
          </el-form-item>
        </div>
        <el-form-item label="地址" required>
          <el-input v-model="createForm.address" placeholder="详细地址" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="createForm.remark" placeholder="如：请提前电话联系" />
        </el-form-item>

        <el-form-item label="回收品类" required>
          <div style="width:100%">
            <div v-for="(item, idx) in createForm.items" :key="idx" style="display:flex;gap:10px;margin-bottom:10px">
              <el-select v-model="item.categoryId" placeholder="选择品类" style="flex:1">
                <el-option v-for="c in options.categories" :key="c.id" :label="`${c.name}（${c.unit}）`" :value="c.id" />
              </el-select>
              <el-input-number v-model="item.estimatedWeight" :min="0" :precision="1" placeholder="预估重量" style="width:160px" />
              <el-button :icon="Delete" circle text type="danger" @click="createForm.items.splice(idx, 1)" />
            </div>
            <el-button size="small" :icon="Plus" @click="createForm.items.push({ categoryId: undefined, estimatedWeight: 10 })">添加品类</el-button>
          </div>
        </el-form-item>
      </el-form>
      <div class="alert-banner" style="margin-bottom:0">
        <el-icon><InfoFilled /></el-icon>
        下单即锁定当前价格快照，默认 30 分钟有效；危废品类已由系统拦截，不可下单。
      </div>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">提交订单</el-button>
      </template>
    </el-dialog>

    <!-- 订单详情 -->
    <el-drawer v-model="detailVisible" size="760px" :with-header="false">
      <div v-if="detail" class="detail-wrap">
        <div class="detail-top">
          <div>
            <div style="display:flex;align-items:center;gap:10px">
              <h3 style="margin:0;font-size:19px">{{ detail.order.orderNo }}</h3>
              <el-tag :type="orderStatus[detail.order.status]?.type">{{ orderStatus[detail.order.status]?.label }}</el-tag>
            </div>
            <div class="muted" style="font-size:12px;margin-top:6px">
              {{ orderType[detail.order.type] }} · {{ detail.stationName }} · 创建于 {{ dateTime(detail.order.createdAt) }}
            </div>
          </div>
          <div style="display:flex;gap:8px">
            <el-button v-if="['PENDING_ASSIGN', 'ACCEPTED'].includes(detail.order.status)" @click="openAssign(detail.order)">指派回收员</el-button>
            <el-button v-if="detail.order.status === 'ACCEPTED'" @click="doAction('DEPART')">确认出发</el-button>
            <el-button v-if="detail.order.status === 'DEPARTED'" @click="doAction('ARRIVE')">确认到达</el-button>
            <el-button v-if="detail.order.status === 'ARRIVED'" @click="doAction('START_WEIGH')">开始称重</el-button>
            <el-button v-if="['ARRIVED', 'WEIGHING'].includes(detail.order.status)" type="primary" @click="openWeigh(detail.order)">录入称重</el-button>
          </div>
        </div>

        <div class="detail-grid mt-24">
          <div class="k">联系电话</div><div class="v">{{ detail.order.phone }}</div>
          <div class="k">上门地址</div><div class="v">{{ detail.order.address || '-' }}</div>
          <div class="k">预约时间</div><div class="v">{{ dateTime(detail.order.appointmentStart) }}</div>
          <div class="k">回收员</div><div class="v">{{ detail.collectorName || '待指派' }} <span v-if="detail.collectorPhone" class="muted">· {{ detail.collectorPhone }}</span></div>
          <div class="k">会员</div><div class="v">{{ detail.memberName || '散客' }}</div>
          <div class="k">备注</div><div class="v">{{ detail.order.remark || '-' }}</div>
          <div class="k">称重合计</div>
          <div class="v"><span class="amount">{{ num(detail.order.totalWeight) }} kg</span> · <span class="amount">{{ money(detail.order.totalAmount) }}</span></div>
        </div>

        <h4 style="margin:26px 0 12px">品类明细</h4>
        <el-table :data="detail.items" size="small">
          <el-table-column prop="categoryName" label="品类" min-width="110" />
          <el-table-column prop="unit" label="单位" width="60" />
          <el-table-column label="锁定价" width="90"><template #default="{ row }">¥{{ row.price }}</template></el-table-column>
          <el-table-column label="预估" width="80"><template #default="{ row }">{{ num(row.estimatedWeight) }}</template></el-table-column>
          <el-table-column label="净重" width="90"><template #default="{ row }">{{ row.netWeight ? num(row.netWeight) : '—' }}</template></el-table-column>
          <el-table-column label="扣杂" width="80"><template #default="{ row }">{{ row.deductRate ? `${(row.deductRate * 100).toFixed(0)}%` : '0%' }}</template></el-table-column>
          <el-table-column label="金额" width="110"><template #default="{ row }"><b>{{ money(row.amount) }}</b></template></el-table-column>
        </el-table>

        <template v-if="detail.weighings?.length">
          <h4 style="margin:26px 0 12px">称重记录</h4>
          <el-table :data="detail.weighings" size="small">
            <el-table-column prop="categoryName" label="品类" width="110" />
            <el-table-column label="毛重" width="80"><template #default="{ row }">{{ num(row.grossWeight) }}</template></el-table-column>
            <el-table-column label="皮重" width="80"><template #default="{ row }">{{ num(row.tareWeight) }}</template></el-table-column>
            <el-table-column label="净重" width="80"><template #default="{ row }">{{ num(row.netWeight) }}</template></el-table-column>
            <el-table-column label="单价" width="90"><template #default="{ row }">¥{{ row.unitPrice }}</template></el-table-column>
            <el-table-column label="金额" width="100"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
            <el-table-column label="来源" width="80"><template #default="{ row }"><span class="pill grey">{{ row.source }}</span></template></el-table-column>
            <el-table-column prop="operator" label="操作人" width="100" />
            <el-table-column label="时间"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
          </el-table>
        </template>
      </div>
    </el-drawer>

    <!-- 指派 -->
    <el-dialog v-model="assignVisible" title="指派回收员" width="420px">
      <p class="muted" style="margin-top:0">订单 <b>{{ currentOrder?.orderNo }}</b>，选择负责本次上门的回收员。</p>
      <el-select v-model="assignCollectorId" placeholder="选择回收员" style="width:100%">
        <el-option v-for="c in options.collectors" :key="c.id" :label="`${c.name}（${stationName(c.stationId)}）`" :value="c.id" />
      </el-select>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAssign">确认指派</el-button>
      </template>
    </el-dialog>

    <!-- 称重 -->
    <el-dialog v-model="weighVisible" title="称重录入与结算" width="780px" destroy-on-close>
      <div v-if="weighDetail" class="alert-banner">
        <el-icon><InfoFilled /></el-icon>
        订单 {{ weighDetail.order.orderNo }} · 价格取自下单快照，提交后自动完成结算并入库存。
      </div>
      <el-table :data="weighItems" size="small">
        <el-table-column prop="categoryName" label="品类" width="110" />
        <el-table-column label="单价" width="80"><template #default="{ row }">¥{{ row.price }}</template></el-table-column>
        <el-table-column label="毛重 (kg)" width="140">
          <template #default="{ row }"><el-input-number v-model="row.grossWeight" :min="0" :precision="1" size="small" style="width:100%" /></template>
        </el-table-column>
        <el-table-column label="皮重 (kg)" width="140">
          <template #default="{ row }"><el-input-number v-model="row.tareWeight" :min="0" :precision="1" size="small" style="width:100%" /></template>
        </el-table-column>
        <el-table-column label="扣杂 %" width="110">
          <template #default="{ row }"><el-input-number v-model="row.deduct" :min="0" :max="30" :precision="0" size="small" style="width:100%" /></template>
        </el-table-column>
        <el-table-column label="金额" width="110">
          <template #default="{ row }"><b class="amount">{{ money(itemAmount(row)) }}</b></template>
        </el-table-column>
      </el-table>

      <div class="weigh-summary">
        <div><span class="muted">合计净重</span><b>{{ num(weighTotalWeight) }} kg</b></div>
        <div><span class="muted">应付金额</span><b class="amount">{{ money(weighTotalAmount) }}</b></div>
      </div>

      <el-form label-width="90px" style="margin-top:18px">
        <el-form-item label="数据来源">
          <el-radio-group v-model="weighForm.source">
            <el-radio-button value="MANUAL">手工录入</el-radio-button>
            <el-radio-button value="BLE">蓝牙秤直读</el-radio-button>
          </el-radio-group>
          <span class="muted" style="margin-left:12px;font-size:12px">手工录入需拍照留证并进入抽检池</span>
        </el-form-item>
        <el-form-item label="客户签字">
          <el-input v-model="weighForm.signature" placeholder="输入客户姓名作为电子签名确认" style="width:300px" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="weighVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitWeigh">提交并结算</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, InfoFilled, Plus, Refresh, Search } from '@element-plus/icons-vue'
import dayjs from 'dayjs'
import { tenantApi } from '../../api'
import { dateTime, money, num, orderStatus, orderType } from '../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const query = reactive<any>({ page: 1, size: 10, keyword: '', status: '', type: '' })
const dateRange = ref<[string, string] | null>(null)
const options = ref<any>({ stations: [], members: [], categories: [], collectors: [] })

const createVisible = ref(false)
const createForm = reactive<any>({
  type: 'HOME', memberId: undefined, stationId: undefined, contact: '', phone: '', address: '',
  appointmentStart: dayjs().add(1, 'hour').format('YYYY-MM-DD HH:mm:00'), remark: '',
  items: [{ categoryId: undefined, estimatedWeight: 10 }]
})

const detailVisible = ref(false)
const detail = ref<any>(null)
const assignVisible = ref(false)
const assignCollectorId = ref<number>()
const currentOrder = ref<any>(null)
const weighVisible = ref(false)
const weighDetail = ref<any>(null)
const weighItems = ref<any[]>([])
const weighForm = reactive({ source: 'MANUAL', signature: '' })

const load = async () => {
  loading.value = true
  try {
    const data: any = await tenantApi.orders({
      ...query,
      startDate: dateRange.value?.[0],
      endDate: dateRange.value?.[1]
    })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const search = () => {
  query.page = 1
  load()
}

const reset = () => {
  Object.assign(query, { page: 1, keyword: '', status: '', type: '' })
  dateRange.value = null
  load()
}

const loadOptions = async () => {
  options.value = await tenantApi.options()
}

const openCreate = () => {
  Object.assign(createForm, {
    type: 'HOME', memberId: undefined, stationId: options.value.stations?.[0]?.id,
    contact: '', phone: '', address: '',
    appointmentStart: dayjs().add(1, 'hour').format('YYYY-MM-DD HH:mm:00'), remark: '',
    items: [{ categoryId: undefined, estimatedWeight: 10 }]
  })
  createVisible.value = true
}

const onMemberChange = (id: number) => {
  const member = options.value.members?.find((m: any) => m.id === id)
  if (member && !createForm.contact) {
    createForm.contact = member.name
  }
}

const submitCreate = async () => {
  const items = createForm.items.filter((i: any) => i.categoryId)
  if (!createForm.contact || !createForm.phone || !createForm.address || !items.length) {
    ElMessage.warning('请填写联系人、电话、地址并至少选择一个品类')
    return
  }
  saving.value = true
  try {
    const id: any = await tenantApi.createOrder({ ...createForm, items })
    ElMessage.success('订单创建成功，价格快照已锁定')
    createVisible.value = false
    await load()
    openDetail(id)
  } finally {
    saving.value = false
  }
}

const openDetail = async (id: number) => {
  detail.value = await tenantApi.orderDetail(id)
  detailVisible.value = true
}

const openAssign = (row: any) => {
  currentOrder.value = row
  assignCollectorId.value = row.collectorId || options.value.collectors?.[0]?.id
  assignVisible.value = true
}

const submitAssign = async () => {
  if (!assignCollectorId.value) {
    ElMessage.warning('请选择回收员')
    return
  }
  saving.value = true
  try {
    await tenantApi.assignOrder(currentOrder.value.id, assignCollectorId.value)
    ElMessage.success('指派成功')
    assignVisible.value = false
    await load()
    if (detailVisible.value && detail.value) openDetail(detail.value.order.id)
  } finally {
    saving.value = false
  }
}

const doAction = async (action: string) => {
  if (!detail.value) return
  await tenantApi.orderAction(detail.value.order.id, action)
  ElMessage.success('订单状态已更新')
  await load()
  openDetail(detail.value.order.id)
}

const cancelOrder = async (row: any) => {
  const res = await ElMessageBox.prompt('请填写取消原因：', '取消订单', {
    confirmButtonText: '确认取消', cancelButtonText: '返回', inputPlaceholder: '如：客户临时取消'
  })
  await tenantApi.orderAction(row.id, 'CANCEL', res.value)
  ElMessage.success('订单已取消')
  load()
}

const openWeigh = async (row: any) => {
  const data: any = await tenantApi.orderDetail(row.id)
  weighDetail.value = data
  weighItems.value = data.items.map((item: any) => ({
    itemId: item.id,
    categoryName: item.categoryName,
    price: Number(item.price),
    grossWeight: Number(item.estimatedWeight) || 0,
    tareWeight: 0,
    deduct: 0
  }))
  weighForm.source = 'MANUAL'
  weighForm.signature = ''
  weighVisible.value = true
}

const itemAmount = (row: any) => {
  const net = Math.max(0, Number(row.grossWeight || 0) - Number(row.tareWeight || 0))
  return Number(row.price) * net * (1 - Number(row.deduct || 0) / 100)
}

const weighTotalWeight = computed(() =>
  weighItems.value.reduce((sum, r) => sum + Math.max(0, Number(r.grossWeight || 0) - Number(r.tareWeight || 0)), 0)
)
const weighTotalAmount = computed(() => weighItems.value.reduce((sum, r) => sum + itemAmount(r), 0))

const submitWeigh = async () => {
  if (!weighForm.signature) {
    ElMessage.warning('请录入客户电子签名')
    return
  }
  if (weighItems.value.some((i) => !i.grossWeight || i.grossWeight <= i.tareWeight)) {
    ElMessage.warning('毛重必须大于皮重')
    return
  }
  saving.value = true
  try {
    await tenantApi.weighOrder(weighDetail.value.order.id, {
      signature: weighForm.signature,
      source: weighForm.source,
      items: weighItems.value.map((i) => ({
        itemId: i.itemId,
        grossWeight: i.grossWeight,
        tareWeight: i.tareWeight,
        deductRate: Number(i.deduct) / 100,
        photos: ''
      }))
    })
    ElMessage.success('称重完成，已自动结算并生成入库单')
    weighVisible.value = false
    await load()
    openDetail(weighDetail.value.order.id)
  } finally {
    saving.value = false
  }
}

const stationName = (id: number) => options.value.stations?.find((s: any) => s.id === id)?.name || '-'

onMounted(async () => {
  await loadOptions()
  load()
})
</script>

<style scoped>
.detail-top { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }
.weigh-summary {
  display: flex; justify-content: flex-end; gap: 40px; padding: 16px 18px; margin-top: 14px;
  background: #f6faf7; border-radius: 12px; border: 1px solid #e6efe9;
}
.weigh-summary b { font-size: 18px; margin-left: 10px; color: #143127; }
</style>
