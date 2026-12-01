<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>调度中心</h2>
        <p>抢单池、指派与在途订单监控。指派后 15 分钟未出发自动提醒，30 分钟可强制改派。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="grid-4">
      <StatCard label="待接单" :value="pool.length" unit="单" icon="AlarmClock" tone="amber" hint="抢单池中等待处理" />
      <StatCard label="进行中" :value="inProgress.length" unit="单" icon="Van" tone="blue" hint="已接单 / 在途 / 称重" />
      <StatCard label="在岗回收员" :value="activeCollectors.length" unit="人" icon="Avatar" tone="accent" hint="账号状态正常" />
      <StatCard label="最长等待" :value="maxWait" unit="分钟" icon="Timer" tone="violet" hint="待接单订单中最久等待" />
    </div>

    <div class="grid-2 mt-18" style="grid-template-columns: 1.55fr 1fr">
      <div class="panel panel-pad">
        <div class="panel-title">
          <h3>抢单池 <span class="sub">按等待时间排序</span></h3>
          <span class="pill amber">{{ pool.length }} 单待派</span>
        </div>
        <el-table :data="pool" v-loading="loading">
          <el-table-column prop="orderNo" label="订单号" width="180">
            <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
          </el-table-column>
          <el-table-column label="客户" width="140">
            <template #default="{ row }">
              <div style="font-weight:600">{{ row.contact }}</div>
              <div class="muted" style="font-size:11px">{{ row.phone }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="address" label="地址" min-width="180" show-overflow-tooltip />
          <el-table-column prop="stationName" label="站点" width="100" />
          <el-table-column label="预估" width="90"><template #default="{ row }">{{ num(row.estWeight) }} kg</template></el-table-column>
          <el-table-column label="等待" width="90">
            <template #default="{ row }">
              <span :class="row.waitedMinutes > 30 ? 'text-danger' : row.waitedMinutes > 15 ? 'text-warning' : ''">
                {{ row.waitedMinutes }} 分钟
              </span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="primary" @click="openAssign(row)">指派</el-button>
              <el-button size="small" text @click="grab(row)">抢单</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="!pool.length" class="empty-hint">抢单池已清空，所有订单均已分配</div>
      </div>

      <div class="panel panel-pad">
        <div class="panel-title">
          <h3>回收员负载 <span class="sub">按在岗状态</span></h3>
        </div>
        <div v-for="c in activeCollectors" :key="c.id" class="collector-row">
          <div class="c-avatar">{{ c.name.slice(0, 1) }}</div>
          <div style="flex:1;min-width:0">
            <div style="display:flex;align-items:center;gap:8px">
              <span style="font-weight:600;color:#2a463a">{{ c.name }}</span>
              <span class="pill green">在线</span>
            </div>
            <div class="muted" style="font-size:11px;margin-top:3px">{{ c.stationName }} · {{ c.vehicle }} · 诚信分 {{ c.creditScore }}</div>
            <div class="muted" style="font-size:11px;margin-top:2px">累计 {{ c.totalOrders }} 单 / {{ num(c.totalWeight) }} kg</div>
          </div>
          <el-button size="small" @click="openAssignForCollector(c)">派单</el-button>
        </div>
        <div v-if="!activeCollectors.length" class="empty-hint">暂无在岗回收员</div>
      </div>
    </div>

    <div class="panel panel-pad mt-18">
      <div class="panel-title">
        <h3>在途订单监控</h3>
        <el-button link type="primary" @click="$router.push('/tenant/orders')">订单中心</el-button>
      </div>
      <el-table :data="inProgress" size="small">
        <el-table-column prop="orderNo" label="订单号" width="190">
          <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column prop="collectorName" label="回收员" width="110" />
        <el-table-column prop="contact" label="客户" width="140" />
        <el-table-column prop="address" label="地址" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="110">
          <template #default="{ row }"><el-tag size="small" :type="orderStatus[row.status]?.type">{{ orderStatus[row.status]?.label }}</el-tag></template>
        </el-table-column>
        <el-table-column label="创建时间" width="160"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
      </el-table>
      <div v-if="!inProgress.length" class="empty-hint">当前没有在途订单</div>
    </div>

    <el-dialog v-model="assignVisible" title="指派订单" width="460px">
      <p class="muted" style="margin-top:0">订单 <b>{{ currentOrder?.orderNo }}</b> · {{ currentOrder?.address }}</p>
      <el-select v-model="collectorId" placeholder="选择回收员" style="width:100%">
        <el-option v-for="c in activeCollectors" :key="c.id" :label="`${c.name}（${c.stationName} · 当前 ${loadOf(c)} 单）`" :value="c.id" />
      </el-select>
      <div class="alert-banner" style="margin:16px 0 0">
        <el-icon><MagicStick /></el-icon>
        智能推荐：优先同站点、当前负载低且具备该品类的回收员。
      </div>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAssign">确认指派</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { MagicStick, Refresh } from '@element-plus/icons-vue'
import { tenantApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import { dateTime, num, orderStatus } from '../../utils/format'

const pool = ref<any[]>([])
const inProgress = ref<any[]>([])
const collectors = ref<any[]>([])
const loading = ref(false)
const saving = ref(false)
const assignVisible = ref(false)
const currentOrder = ref<any>(null)
const collectorId = ref<number>()

const activeCollectors = computed(() => collectors.value.filter((c) => c.status === 1))
const maxWait = computed(() => (pool.value.length ? Math.max(...pool.value.map((p) => p.waitedMinutes || 0)) : 0))

const load = async () => {
  loading.value = true
  try {
    const [poolData, list, cs] = await Promise.all([
      tenantApi.pool(),
      tenantApi.orders({ page: 1, size: 50, status: '' }),
      tenantApi.collectors()
    ])
    pool.value = poolData as any
    inProgress.value = (list as any).records.filter((o: any) => ['ACCEPTED', 'DEPARTED', 'ARRIVED', 'WEIGHING'].includes(o.status))
    collectors.value = cs as any
  } finally {
    loading.value = false
  }
}

const openAssign = (row: any) => {
  currentOrder.value = row
  const match = activeCollectors.value.find((c) => c.stationName === row.stationName)
  collectorId.value = match?.id || activeCollectors.value[0]?.id
  assignVisible.value = true
}

const openAssignForCollector = (c: any) => {
  if (!pool.value.length) {
    ElMessage.info('抢单池暂无可指派订单')
    return
  }
  currentOrder.value = pool.value[0]
  collectorId.value = c.id
  assignVisible.value = true
}

const submitAssign = async () => {
  if (!collectorId.value) {
    ElMessage.warning('请选择回收员')
    return
  }
  saving.value = true
  try {
    await tenantApi.assignOrder(currentOrder.value.id, collectorId.value)
    ElMessage.success('指派成功，已通知回收员')
    assignVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const grab = async (row: any) => {
  const collector = activeCollectors.value[0]
  if (!collector) {
    ElMessage.warning('暂无在岗回收员')
    return
  }
  await tenantApi.grabOrder(row.id, collector.id)
  ElMessage.success(`${collector.name} 抢单成功`)
  load()
}

const loadOf = (c: any) => inProgress.value.filter((o) => o.collectorName === c.name).length

onMounted(load)
</script>

<style scoped>
.collector-row { display: flex; align-items: center; gap: 12px; padding: 13px 0; border-bottom: 1px dashed #eef3ef; }
.collector-row:last-child { border-bottom: none; }
.c-avatar {
  width: 38px; height: 38px; border-radius: 12px; flex: none;
  background: linear-gradient(140deg, #e7f4ee, #cfe8dc); color: #0e6b50;
  display: grid; place-items: center; font-weight: 700;
}
</style>
