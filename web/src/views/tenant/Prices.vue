<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>价格管理</h2>
        <p>租户基准价 + 站点覆盖价。调价生成新版本，旧版本失效但保留可查；历史订单始终按下单快照结算。</p>
      </div>
      <div style="display:flex;gap:10px">
        <el-button :icon="Clock" @click="openVersions">版本记录</el-button>
        <el-button type="primary" :icon="Check" :loading="saving" @click="openSave">保存调价</el-button>
      </div>
    </div>

    <div class="panel panel-pad">
      <div class="toolbar">
        <span class="muted" style="font-size:13px">价格视角</span>
        <el-select v-model="stationId" style="width:200px" @change="load">
          <el-option label="基准价（全租户）" :value="0" />
          <el-option v-for="s in stations" :key="s.id" :label="`${s.name}（站点覆盖）`" :value="s.id" />
        </el-select>
        <el-tag v-if="stationId === 0" type="success" effect="plain">编辑基准价</el-tag>
        <el-tag v-else type="warning" effect="plain">编辑站点覆盖价</el-tag>
        <div class="spacer"></div>
        <span class="muted" style="font-size:12px">标识 <span class="pill amber">覆盖</span> 表示该站点单独定价</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="parentName" label="大类" width="120" />
        <el-table-column prop="categoryName" label="细类" min-width="150">
          <template #default="{ row }">
            <span style="font-weight:600;color:#2a463a">{{ row.categoryName }}</span>
            <span class="muted" style="font-size:11px;margin-left:6px">{{ row.unit }}</span>
          </template>
        </el-table-column>
        <el-table-column label="当前基准价" width="130">
          <template #default="{ row }"><span class="amount">¥{{ row.basePrice }}</span></template>
        </el-table-column>
        <el-table-column label="站点覆盖价" width="150">
          <template #default="{ row }">
            <span v-if="row.stationPrice !== null" class="pill amber">覆盖 ¥{{ row.stationPrice }}</span>
            <span v-else class="muted">跟随基准价</span>
          </template>
        </el-table-column>
        <el-table-column label="生效价格（可编辑）" width="220">
          <template #default="{ row }">
            <el-input-number v-model="row.editPrice" :min="0" :precision="4" :step="0.01" size="small" style="width:160px" />
          </template>
        </el-table-column>
        <el-table-column label="价格版本" width="100">
          <template #default="{ row }"><span class="pill grey">v{{ row.version }}</span></template>
        </el-table-column>
        <el-table-column label="较基准" width="100">
          <template #default="{ row }">
            <span :class="diff(row) > 0 ? 'text-success' : diff(row) < 0 ? 'text-danger' : 'muted'">
              {{ diff(row) > 0 ? '↑' : diff(row) < 0 ? '↓' : '—' }} {{ Math.abs(diff(row)).toFixed(4) }}
            </span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="saveVisible" title="确认保存调价" width="460px">
      <p class="muted" style="margin-top:0">本次将对 {{ rows.length }} 个品类生效，系统将生成新价格版本，旧版本自动失效但保留可查。</p>
      <el-form label-width="90px">
        <el-form-item label="调价原因" required>
          <el-input v-model="reason" placeholder="如：今日废纸市场价上调" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="saveVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确认生效</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="versionsVisible" title="价格版本记录" size="520px">
      <el-table :data="versions">
        <el-table-column label="版本" width="90"><template #default="{ row }"><span class="pill green">v{{ row.version }}</span></template></el-table-column>
        <el-table-column label="生效时间"><template #default="{ row }">{{ dateTime(row.effective_at) }}</template></el-table-column>
        <el-table-column label="品类数" width="90"><template #default="{ row }">{{ row.item_count }} 项</template></el-table-column>
        <el-table-column label="视角" width="90"><template #default="{ row }">{{ row.station_id === 0 ? '基准价' : '站点价' }}</template></el-table-column>
      </el-table>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Check, Clock } from '@element-plus/icons-vue'
import { tenantApi } from '../../api'
import { dateTime } from '../../utils/format'

const rows = ref<any[]>([])
const stations = ref<any[]>([])
const stationId = ref(0)
const loading = ref(false)
const saving = ref(false)
const saveVisible = ref(false)
const versionsVisible = ref(false)
const versions = ref<any[]>([])
const reason = ref('')

const load = async () => {
  loading.value = true
  try {
    const data: any = await tenantApi.prices(stationId.value)
    rows.value = data.map((r: any) => ({
      ...r,
      editPrice: Number(stationId.value === 0 ? r.basePrice : r.effectivePrice)
    }))
  } finally {
    loading.value = false
  }
}

const diff = (row: any) => Number(row.editPrice || 0) - Number(row.basePrice || 0)

const openSave = () => {
  reason.value = ''
  saveVisible.value = true
}

const save = async () => {
  if (!reason.value) {
    ElMessage.warning('请填写调价原因')
    return
  }
  saving.value = true
  try {
    await tenantApi.savePrices({
      stationId: stationId.value,
      reason: reason.value,
      items: rows.value.map((r) => ({ categoryId: r.categoryId, price: r.editPrice }))
    })
    ElMessage.success('调价成功，新版本已生效')
    saveVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const openVersions = async () => {
  versions.value = (await tenantApi.priceVersions()) as any
  versionsVisible.value = true
}

onMounted(async () => {
  stations.value = (await tenantApi.stations()) as any
  load()
})
</script>
