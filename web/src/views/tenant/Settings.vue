<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>系统设置</h2>
        <p>企业信息、系统参数、账号权限与审计日志。写操作全量留痕，参数修改即时生效。</p>
      </div>
    </div>

    <div class="panel panel-pad">
      <el-tabs v-model="tab">
        <el-tab-pane label="企业信息" name="tenant">
          <div class="grid-2">
            <div>
              <div class="panel-title"><h3>基本信息</h3></div>
              <el-form :model="tenantForm" label-width="90px" style="max-width:460px">
                <el-form-item label="企业名称"><el-input v-model="tenantForm.name" /></el-form-item>
                <el-form-item label="联系人"><el-input v-model="tenantForm.contact" /></el-form-item>
                <el-form-item label="联系电话"><el-input v-model="tenantForm.phone" /></el-form-item>
                <el-form-item label="企业编码"><el-input :model-value="tenantInfo.tenant_code" disabled /></el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="saving" @click="saveTenant">保存企业信息</el-button>
                </el-form-item>
              </el-form>
            </div>
            <div>
              <div class="panel-title"><h3>套餐与配额</h3></div>
              <div class="plan-summary">
                <div>
                  <div class="muted" style="font-size:12px">当前套餐</div>
                  <div style="font-size:22px;font-weight:800;color:#143127;margin-top:4px">{{ tenantInfo.plan_name || '-' }}</div>
                </div>
                <div style="text-align:right">
                  <el-tag :type="tenantStatus[tenantInfo.status]?.type">{{ tenantStatus[tenantInfo.status]?.label }}</el-tag>
                  <div class="muted" style="font-size:11px;margin-top:6px">到期 {{ dateOnly(tenantInfo.expire_at) }}</div>
                </div>
              </div>
              <div v-for="q in quotas" :key="q.key" style="margin-top:14px">
                <div style="display:flex;justify-content:space-between;font-size:12px;color:#6d8178;margin-bottom:5px">
                  <span>{{ q.label }}</span><b style="color:#2a463a">{{ q.used }} / {{ q.limit }}</b>
                </div>
                <el-progress :percentage="q.rate" :stroke-width="7" :color="q.rate >= 90 ? '#d9534f' : '#2f9e71'" />
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="系统参数" name="params">
          <div class="grid-2">
            <div v-for="group in configGroups" :key="group.name" class="config-card">
              <h4>{{ group.name }}</h4>
              <div v-for="item in group.items" :key="item.id" class="config-row">
                <div class="config-label">
                  <div>{{ item.remark || item.configKey }}</div>
                  <div class="mono muted" style="font-size:10px;margin-top:2px">{{ item.configKey }}</div>
                </div>
                <el-switch v-if="item.configValue === 'true' || item.configValue === 'false'"
                  v-model="item.configValue" active-value="true" inactive-value="false" />
                <el-input v-else v-model="item.configValue" size="small" style="width:180px" />
              </div>
            </div>
          </div>
          <div style="margin-top:18px">
            <el-button type="primary" :loading="saving" @click="saveConfigs">保存全部参数</el-button>
          </div>
        </el-tab-pane>

        <el-tab-pane label="账号与权限" name="users">
          <div class="toolbar">
            <span class="muted" style="font-size:12px">租户内账号与角色，数据权限按站点隔离</span>
            <div class="spacer"></div>
            <el-button type="primary" size="small" :icon="Plus" @click="openUser">新增账号</el-button>
          </div>
          <el-table :data="users" v-loading="loading">
            <el-table-column prop="username" label="登录账号" width="140" />
            <el-table-column prop="nickname" label="姓名" width="150" />
            <el-table-column label="角色" width="130">
              <template #default="{ row }"><span class="pill grey">{{ roleText[row.roleCode] || row.roleCode }}</span></template>
            </el-table-column>
            <el-table-column prop="lastLoginAt" label="最近登录" width="170">
              <template #default="{ row }">{{ row.lastLoginAt ? dateTime(row.lastLoginAt) : '从未登录' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }"><el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '正常' : '停用' }}</el-tag></template>
            </el-table-column>
            <el-table-column label="创建时间" width="170"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
            <el-table-column label="操作" width="110" fixed="right">
              <template #default="{ row }">
                <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="toggleUser(row)">
                  {{ row.status === 1 ? '停用' : '启用' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="审计日志" name="audit">
          <el-table :data="audits" v-loading="loading">
            <el-table-column prop="operator" label="操作人" width="120" />
            <el-table-column prop="module" label="模块" width="150" />
            <el-table-column prop="action" label="动作" width="170" />
            <el-table-column prop="detail" label="详情" min-width="360" show-overflow-tooltip>
              <template #default="{ row }"><span class="muted">{{ row.detail }}</span></template>
            </el-table-column>
            <el-table-column prop="ip" label="IP" width="130" />
            <el-table-column label="时间" width="170"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
          </el-table>
          <el-pagination v-model:current-page="auditQuery.page" v-model:page-size="auditQuery.size" :total="auditTotal"
            layout="total, prev, pager, next" @change="loadAudits" />
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="userVisible" title="新增租户账号" width="480px">
      <el-form :model="userForm" label-width="90px">
        <el-form-item label="登录账号" required><el-input v-model="userForm.username" /></el-form-item>
        <el-form-item label="初始密码" required><el-input v-model="userForm.password" placeholder="至少 6 位" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="userForm.nickname" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="userForm.roleCode" style="width:100%">
            <el-option label="租户管理员" value="TENANT_ADMIN" />
            <el-option label="调度员" value="DISPATCHER" />
            <el-option label="财务" value="FINANCE" />
            <el-option label="回收员" value="COLLECTOR" />
          </el-select>
        </el-form-item>
        <el-form-item label="归属站点">
          <el-select v-model="userForm.stationId" clearable style="width:100%">
            <el-option v-for="s in stations" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveUser">创建账号</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { tenantApi } from '../../api'
import { dateOnly, dateTime, roleText, tenantStatus } from '../../utils/format'

const tab = ref('tenant')
const saving = ref(false)
const loading = ref(false)
const tenantInfo = ref<any>({})
const tenantForm = reactive<any>({ name: '', contact: '', phone: '' })
const configs = ref<any[]>([])
const users = ref<any[]>([])
const audits = ref<any[]>([])
const auditTotal = ref(0)
const auditQuery = reactive({ page: 1, size: 10 })
const stations = ref<any[]>([])
const userVisible = ref(false)
const userForm = reactive<any>({ username: '', password: '', nickname: '', roleCode: 'DISPATCHER', stationId: undefined })

const quotas = computed(() => {
  const t = tenantInfo.value
  const list = [
    { key: 'seat', label: '账号席位', used: t.used_seat, limit: t.seat_limit },
    { key: 'store', label: '站点', used: t.used_store, limit: t.store_limit },
    { key: 'storage', label: '存储 (GB)', used: t.used_storage, limit: t.storage_gb },
    { key: 'sms', label: '短信 / 月', used: t.used_sms, limit: t.sms_quota },
    { key: 'api', label: 'API / 月', used: t.used_api, limit: t.api_quota }
  ]
  return list.map((i) => ({ ...i, rate: i.limit ? Math.min(100, Math.round((Number(i.used || 0) / Number(i.limit)) * 100)) : 0 }))
})

const configGroups = computed(() => {
  const map: Record<string, any[]> = {}
  for (const c of configs.value) {
    const g = c.groupName || '基础设置'
    map[g] = map[g] || []
    map[g].push(c)
  }
  return Object.keys(map).map((name) => ({ name, items: map[name] }))
})

const loadBase = async () => {
  tenantInfo.value = await tenantApi.tenantInfo()
  Object.assign(tenantForm, {
    name: tenantInfo.value.name,
    contact: tenantInfo.value.contact,
    phone: tenantInfo.value.phone
  })
  configs.value = (await tenantApi.configs()) as any
  stations.value = (await tenantApi.stations()) as any
}

const loadUsers = async () => {
  const data: any = await tenantApi.users({ page: 1, size: 100 })
  users.value = data.records
}

const loadAudits = async () => {
  loading.value = true
  try {
    const data: any = await tenantApi.audits(auditQuery)
    audits.value = data.records
    auditTotal.value = data.total
  } finally {
    loading.value = false
  }
}

const saveTenant = async () => {
  saving.value = true
  try {
    await tenantApi.updateTenant(tenantForm)
    ElMessage.success('企业信息已更新')
    loadBase()
  } finally {
    saving.value = false
  }
}

const saveConfigs = async () => {
  saving.value = true
  try {
    const map: Record<string, string> = {}
    configs.value.forEach((c) => (map[c.configKey] = c.configValue))
    await tenantApi.saveConfigs(map)
    ElMessage.success('系统参数已保存并即时生效')
  } finally {
    saving.value = false
  }
}

const openUser = () => {
  Object.assign(userForm, { username: '', password: '', nickname: '', roleCode: 'DISPATCHER', stationId: stations.value[0]?.id })
  userVisible.value = true
}

const saveUser = async () => {
  if (!userForm.username || !userForm.password) {
    ElMessage.warning('请填写登录账号与密码')
    return
  }
  saving.value = true
  try {
    await tenantApi.createUser({ ...userForm })
    ElMessage.success('账号已创建')
    userVisible.value = false
    loadUsers()
  } finally {
    saving.value = false
  }
}

const toggleUser = async (row: any) => {
  const next = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(`确认${next === 1 ? '启用' : '停用'}账号「${row.username}」？`, '变更账号状态', { type: 'warning' })
  await tenantApi.updateUserStatus(row.id, next)
  ElMessage.success('账号状态已更新')
  loadUsers()
}

onMounted(async () => {
  await loadBase()
  loadUsers()
  loadAudits()
})
</script>

<style scoped>
.plan-summary {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 18px; border-radius: 12px; background: #f6faf7; border: 1px solid #e6efe9;
}
.config-card { border: 1px solid var(--line); border-radius: 14px; padding: 18px 20px; }
.config-card h4 { margin: 0 0 14px; font-size: 14px; }
.config-row { display: flex; align-items: center; justify-content: space-between; padding: 9px 0; border-bottom: 1px dashed #eef3ef; }
.config-row:last-child { border-bottom: none; }
.config-label { font-size: 12.5px; color: #3f5a4c; }
</style>
