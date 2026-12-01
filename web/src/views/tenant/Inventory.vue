<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>库存与打包</h2>
        <p>入库、分拣与打包批次全流程追溯。可用量 = 入库 − 已打包；打包锁定加权平均成本。</p>
      </div>
      <div style="display:flex;gap:10px">
        <el-button :icon="Refresh" @click="loadAll">刷新</el-button>
        <el-button type="primary" :icon="Box" @click="openPack()">打包生成批次</el-button>
      </div>
    </div>

    <div class="grid-4">
      <StatCard label="累计入库" :value="num(summary.inWeight)" unit="kg" icon="Download" tone="accent" hint="订单完成自动入库" />
      <StatCard label="已打包" :value="num(summary.packedWeight)" unit="kg" icon="Box" tone="blue" hint="已锁定成本" />
      <StatCard label="已出库" :value="num(summary.outWeight)" unit="kg" icon="Upload" tone="amber" hint="销售出货累计" />
      <StatCard label="可用库存" :value="num(summary.availableWeight)" unit="kg" icon="Goods" tone="violet" hint="可继续打包" />
    </div>

    <div class="panel panel-pad mt-18">
      <el-tabs v-model="tab">
        <el-tab-pane label="库存台账" name="stock">
          <div class="toolbar">
            <el-select v-model="stationId" placeholder="全部站点" clearable style="width:160px" @change="loadStock">
              <el-option v-for="s in stations" :key="s.id" :label="s.name" :value="s.id" />
            </el-select>
            <span class="muted" style="font-size:12px">按站点 + 品类 + 批次汇总，可用量为当前可打包重量</span>
          </div>
          <el-table :data="stockRows" v-loading="loading">
            <el-table-column prop="station_name" label="站点" width="130" />
            <el-table-column prop="category_name" label="品类" min-width="130" />
            <el-table-column label="入库重量" width="120"><template #default="{ row }">{{ num(row.in_weight) }} kg</template></el-table-column>
            <el-table-column label="已打包" width="120"><template #default="{ row }">{{ num(row.packed_weight) }} kg</template></el-table-column>
            <el-table-column label="已出库" width="120"><template #default="{ row }">{{ num(row.out_weight) }} kg</template></el-table-column>
            <el-table-column label="可用量" width="140">
              <template #default="{ row }">
                <div style="display:flex;align-items:center;gap:8px">
                  <b>{{ num(row.available_weight) }}</b>
                  <el-progress :percentage="stockRate(row)" :stroke-width="5" :show-text="false" style="flex:1" color="#2f9e71" />
                </div>
              </template>
            </el-table-column>
            <el-table-column label="加权成本" width="120"><template #default="{ row }">¥{{ num(row.avg_cost, 4) }}/kg</template></el-table-column>
            <el-table-column label="在库金额" width="140">
              <template #default="{ row }"><span class="amount">{{ money(row.in_amount) }}</span></template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :disabled="Number(row.available_weight) <= 0" @click="openPack(row)">打包</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="入库流水" name="inbound">
          <el-table :data="inbounds" v-loading="loading">
            <el-table-column prop="inboundNo" label="入库单号" width="190">
              <template #default="{ row }"><span class="mono">{{ row.inboundNo }}</span></template>
            </el-table-column>
            <el-table-column prop="sourceNo" label="来源单号" width="190">
              <template #default="{ row }"><span class="mono">{{ row.sourceNo }}</span></template>
            </el-table-column>
            <el-table-column prop="categoryName" label="品类" width="120" />
            <el-table-column label="重量" width="110"><template #default="{ row }">{{ num(row.weight) }} kg</template></el-table-column>
            <el-table-column label="单价" width="100"><template #default="{ row }">¥{{ row.unitPrice }}</template></el-table-column>
            <el-table-column label="金额" width="120"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
            <el-table-column label="入库时间" width="170"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
            <el-table-column />
          </el-table>
          <el-pagination v-model:current-page="inboundQuery.page" v-model:page-size="inboundQuery.size" :total="inboundTotal"
            layout="total, prev, pager, next" @change="loadInbounds" />
        </el-tab-pane>

        <el-tab-pane label="打包批次" name="batch">
          <el-table :data="batches" v-loading="loading">
            <el-table-column prop="batchNo" label="批次号" width="160">
              <template #default="{ row }"><span class="mono">{{ row.batchNo }}</span></template>
            </el-table-column>
            <el-table-column prop="categoryName" label="品类" width="120" />
            <el-table-column label="打包净重" width="120"><template #default="{ row }">{{ num(row.weight) }} kg</template></el-table-column>
            <el-table-column label="已售" width="110"><template #default="{ row }">{{ num(row.soldWeight) }} kg</template></el-table-column>
            <el-table-column label="剩余" width="110"><template #default="{ row }"><b>{{ num(row.remainingWeight) }}</b> kg</template></el-table-column>
            <el-table-column label="成本均价" width="130"><template #default="{ row }">¥{{ num(row.avgCost, 4) }}</template></el-table-column>
            <el-table-column label="批次成本" width="130"><template #default="{ row }">{{ money(row.costAmount) }}</template></el-table-column>
            <el-table-column prop="packer" label="打包人" width="100" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }"><el-tag size="small" :type="batchStatus[row.status]?.type">{{ batchStatus[row.status]?.label }}</el-tag></template>
            </el-table-column>
            <el-table-column label="打包时间" width="160"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
          </el-table>
          <el-pagination v-model:current-page="batchQuery.page" v-model:page-size="batchQuery.size" :total="batchTotal"
            layout="total, prev, pager, next" @change="loadBatches" />
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="packVisible" title="打包生成批次" width="500px">
      <el-form :model="packForm" label-width="90px">
        <el-form-item label="站点">
          <el-select v-model="packForm.stationId" style="width:100%" @change="onStationChange">
            <el-option v-for="s in stations" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="品类">
          <el-select v-model="packForm.categoryId" style="width:100%" @change="onCategoryChange">
            <el-option v-for="s in packableStock" :key="s.category_id" :label="`${s.category_name}（可用 ${num(s.available_weight)} kg）`" :value="s.category_id" />
          </el-select>
        </el-form-item>
        <el-form-item label="打包净重">
          <el-input-number v-model="packForm.weight" :min="0.1" :max="maxPack" :precision="1" style="width:180px" />
          <span class="muted" style="margin-left:10px;font-size:12px">上限 {{ num(maxPack) }} kg</span>
        </el-form-item>
        <el-form-item label="打包人"><el-input v-model="packForm.packer" /></el-form-item>
        <el-form-item label="成本预估">
          <span class="amount">{{ money(Number(packForm.weight || 0) * packAvgCost) }}</span>
          <span class="muted" style="margin-left:8px;font-size:12px">按当前批次加权成本 ¥{{ num(packAvgCost, 4) }}/kg</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="packVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitPack">确认打包</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Box, Refresh } from '@element-plus/icons-vue'
import { tenantApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import { batchStatus, dateTime, money, num } from '../../utils/format'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const tab = ref('stock')
const loading = ref(false)
const saving = ref(false)
const summary = ref<any>({})
const stockRows = ref<any[]>([])
const stations = ref<any[]>([])
const stationId = ref<number>()
const inbounds = ref<any[]>([])
const inboundTotal = ref(0)
const inboundQuery = reactive({ page: 1, size: 10 })
const batches = ref<any[]>([])
const batchTotal = ref(0)
const batchQuery = reactive({ page: 1, size: 10 })
const packVisible = ref(false)
const packForm = reactive<any>({ stationId: undefined, categoryId: undefined, weight: 1, packer: auth.user?.displayName })

const packableStock = computed(() =>
  stockRows.value.filter((s) => s.station_id === packForm.stationId && Number(s.available_weight) > 0)
)
const maxPack = computed(() => {
  const row = stockRows.value.find((s) => s.station_id === packForm.stationId && s.category_id === packForm.categoryId)
  return row ? Number(row.available_weight) : 0
})
const packAvgCost = computed(() => {
  const row = stockRows.value.find((s) => s.station_id === packForm.stationId && s.category_id === packForm.categoryId)
  return row ? Number(row.avg_cost) : 0
})

const stockRate = (row: any) => {
  const total = Number(row.in_weight || 0)
  return total > 0 ? Math.min(100, Math.round((Number(row.available_weight || 0) / total) * 100)) : 0
}

const loadStock = async () => {
  loading.value = true
  try {
    const data: any = await tenantApi.inventory(stationId.value)
    summary.value = data.summary
    stockRows.value = data.rows
  } finally {
    loading.value = false
  }
}

const loadInbounds = async () => {
  const data: any = await tenantApi.inbounds(inboundQuery)
  inbounds.value = data.records
  inboundTotal.value = data.total
}

const loadBatches = async () => {
  const data: any = await tenantApi.batches(batchQuery)
  batches.value = data.records
  batchTotal.value = data.total
}

const loadAll = async () => {
  await Promise.all([loadStock(), loadInbounds(), loadBatches()])
}

const openPack = (row?: any) => {
  Object.assign(packForm, {
    stationId: row?.station_id || stations.value[0]?.id,
    categoryId: row?.category_id,
    weight: row ? Number(row.available_weight) : 1,
    packer: auth.user?.displayName
  })
  packVisible.value = true
}

const onStationChange = () => {
  packForm.categoryId = undefined
  packForm.weight = 1
}

const onCategoryChange = () => {
  packForm.weight = Math.min(Number(packForm.weight || 1), maxPack.value)
}

const submitPack = async () => {
  if (!packForm.categoryId || !packForm.weight) {
    ElMessage.warning('请选择品类并填写打包净重')
    return
  }
  if (Number(packForm.weight) > maxPack.value) {
    ElMessage.warning('打包重量超过可用库存')
    return
  }
  saving.value = true
  try {
    await tenantApi.pack(packForm)
    ElMessage.success('打包成功，批次成本已锁定')
    packVisible.value = false
    await loadAll()
    tab.value = 'batch'
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  stations.value = (await tenantApi.stations()) as any
  loadAll()
})
</script>
