<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>回收员管理</h2>
        <p>一线档案、账号绑定、品类能力与诚信分。新建回收员自动创建登录账号（c{编号} / Collector@123）。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openEdit()">新增回收员</el-button>
    </div>

    <div class="grid-4">
      <StatCard label="在岗回收员" :value="activeCount" unit="人" icon="Avatar" tone="accent" hint="账号状态正常" />
      <StatCard label="累计完成单量" :value="totalOrders" unit="单" icon="Finished" tone="blue" hint="全团队累计" />
      <StatCard label="累计回收重量" :value="num(totalWeight)" unit="kg" icon="Box" tone="amber" hint="全团队累计" />
      <StatCard label="平均诚信分" :value="avgScore" unit="分" icon="Star" tone="violet" hint="初始 100 分" />
    </div>

    <div class="panel panel-pad mt-18">
      <el-table :data="rows" v-loading="loading">
        <el-table-column label="回收员" min-width="180">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:10px">
              <div class="c-avatar">{{ row.name.slice(0, 1) }}</div>
              <div>
                <div style="font-weight:600;color:#2a463a">{{ row.name }}</div>
                <div class="muted" style="font-size:11px;margin-top:2px">{{ row.phone }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="stationName" label="所属站点" width="130" />
        <el-table-column prop="vehicle" label="交通工具" width="120" />
        <el-table-column label="可收品类" min-width="180">
          <template #default="{ row }">
            <el-tag v-for="c in (row.categories || '').split(',').filter(Boolean)" :key="c" size="small" effect="plain" style="margin-right:4px">{{ c }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="诚信分" width="150">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:8px">
              <el-progress :percentage="row.creditScore" :stroke-width="6" :show-text="false" :color="row.creditScore >= 90 ? '#2f9e71' : '#d99a2b'" style="flex:1" />
              <b style="font-size:12px">{{ row.creditScore }}</b>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="累计业绩" width="150">
          <template #default="{ row }">
            <div style="font-weight:600">{{ row.totalOrders }} 单</div>
            <div class="muted" style="font-size:11px">{{ num(row.totalWeight) }} kg</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '在岗' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="toggle(row)">
              {{ row.status === 1 ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑回收员' : '新增回收员'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="姓名" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="手机号" required><el-input v-model="form.phone" maxlength="11" /></el-form-item>
        <el-form-item label="所属站点">
          <el-select v-model="form.stationId" style="width:100%">
            <el-option v-for="s in stations" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="交通工具">
          <el-select v-model="form.vehicle" style="width:100%">
            <el-option label="电动三轮车" value="电动三轮车" />
            <el-option label="小货车" value="小货车" />
            <el-option label="面包车" value="面包车" />
            <el-option label="手推车" value="手推车" />
          </el-select>
        </el-form-item>
        <el-form-item label="可收品类">
          <el-input v-model="form.categories" placeholder="用英文逗号分隔，如：废纸,废塑料" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="账号提示">
          <span class="muted" style="font-size:12px">保存后自动生成账号 c{编号}，初始密码 Collector@123</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { tenantApi } from '../../api'
import StatCard from '../../components/StatCard.vue'
import { num } from '../../utils/format'

const rows = ref<any[]>([])
const stations = ref<any[]>([])
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const form = reactive<any>({})

const activeCount = computed(() => rows.value.filter((r) => r.status === 1).length)
const totalOrders = computed(() => rows.value.reduce((s, r) => s + Number(r.totalOrders || 0), 0))
const totalWeight = computed(() => rows.value.reduce((s, r) => s + Number(r.totalWeight || 0), 0))
const avgScore = computed(() => (rows.value.length ? Math.round(rows.value.reduce((s, r) => s + Number(r.creditScore || 0), 0) / rows.value.length) : 0))

const load = async () => {
  loading.value = true
  try {
    rows.value = (await tenantApi.collectors()) as any
  } finally {
    loading.value = false
  }
}

const openEdit = (row?: any) => {
  Object.assign(form, row ? { ...row } : {
    name: '', phone: '', stationId: stations.value[0]?.id, vehicle: '电动三轮车', categories: '废纸,废塑料', status: 1
  })
  visible.value = true
}

const save = async () => {
  if (!form.name || !form.phone) {
    ElMessage.warning('请填写姓名与手机号')
    return
  }
  saving.value = true
  try {
    if (form.id) {
      await tenantApi.updateCollector(form.id, form)
    } else {
      await tenantApi.createCollector(form)
    }
    ElMessage.success('回收员已保存')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const toggle = async (row: any) => {
  const next = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(`确认${next === 1 ? '启用' : '停用'}回收员「${row.name}」？`, '变更状态', { type: 'warning' })
  await tenantApi.updateCollectorStatus(row.id, next)
  ElMessage.success('状态已更新')
  load()
}

onMounted(async () => {
  stations.value = (await tenantApi.stations()) as any
  load()
})
</script>

<style scoped>
.c-avatar {
  width: 36px; height: 36px; border-radius: 12px; flex: none;
  background: linear-gradient(140deg, #e7f4ee, #cfe8dc); color: #0e6b50;
  display: grid; place-items: center; font-weight: 700;
}
</style>
