<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>配额监控</h2>
        <p>席位、站点、存储、短信与 API 五类配额使用率排行，80% / 100% 双档预警。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="grid-3">
      <StatCard label="监控租户" :value="rows.length" unit="家" icon="OfficeBuilding" tone="accent" hint="全量租户" />
      <StatCard label="使用率 ≥ 80%" :value="warnCount" unit="家" icon="Warning" tone="amber" hint="建议提前通知升级" />
      <StatCard label="已超 100%" :value="overCount" unit="家" icon="CircleClose" tone="violet" hint="已触发写入拦截" />
    </div>

    <div class="panel panel-pad mt-18">
      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="name" label="租户" min-width="190" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><el-tag size="small" :type="tenantStatus[row.status]?.type">{{ tenantStatus[row.status]?.label }}</el-tag></template>
        </el-table-column>
        <el-table-column v-for="q in quotas" :key="q.key" :label="q.label" width="160">
          <template #default="{ row }">
            <div style="font-size:11px;color:#7b8f84;margin-bottom:4px">{{ row[q.key]?.used }} / {{ row[q.key]?.limit }}</div>
            <el-progress :percentage="rate(row[q.key])" :stroke-width="6" :show-text="false" :color="usageColor(rate(row[q.key]))" />
          </template>
        </el-table-column>
        <el-table-column label="最高使用率" width="130" fixed="right">
          <template #default="{ row }">
            <span :class="row.maxRate >= 90 ? 'text-danger' : row.maxRate >= 80 ? 'text-warning' : 'text-success'" style="font-weight:700">
              {{ row.maxRate }}%
            </span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { platformApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import { tenantStatus } from '../../utils/format'

const rows = ref<any[]>([])
const loading = ref(false)
const quotas = [
  { key: 'seat', label: '账号席位' },
  { key: 'store', label: '站点' },
  { key: 'storage', label: '存储 (GB)' },
  { key: 'sms', label: '短信 / 月' },
  { key: 'api', label: 'API / 月' }
]

const warnCount = computed(() => rows.value.filter((r) => r.maxRate >= 80).length)
const overCount = computed(() => rows.value.filter((r) => r.maxRate >= 100).length)

const rate = (q: any) => (q && q.limit ? Math.min(100, Math.round((q.used / q.limit) * 100)) : 0)
const usageColor = (n: number) => (n >= 90 ? '#d9534f' : n >= 80 ? '#d99a2b' : '#2f9e71')

const load = async () => {
  loading.value = true
  try {
    rows.value = (await platformApi.quotas()) as any
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
