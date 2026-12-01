<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>会员管理</h2>
        <p>C 端居民与商户会员档案、地址与消费沉淀。手机号列表脱敏展示。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增会员</el-button>
    </div>

    <div class="panel panel-pad">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索昵称 / 手机号" clearable style="width:260px" @keyup.enter="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" plain @click="search">查询</el-button>
        <el-button :icon="Refresh" @click="load">刷新</el-button>
        <div class="spacer"></div>
        <span class="muted" style="font-size:12px">共 {{ total }} 位会员</span>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column label="会员" min-width="190">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:10px">
              <div class="m-avatar">{{ row.nickname?.slice(0, 1) || '客' }}</div>
              <div>
                <div style="font-weight:600;color:#2a463a">{{ row.nickname }}</div>
                <div class="muted" style="font-size:11px;margin-top:2px">{{ row.phone }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="来源" width="100">
          <template #default="{ row }">
            <span class="pill grey">{{ row.source === 'MINIAPP' ? '小程序' : row.source === 'H5' ? 'H5' : '后台录入' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="stationName" label="归属站点" width="130" />
        <el-table-column label="分层" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.level === '高频' ? 'success' : row.level === '活跃' ? 'warning' : 'info'" effect="plain">{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="累计重量" width="120"><template #default="{ row }">{{ num(row.totalWeight) }} kg</template></el-table-column>
        <el-table-column label="累计金额" width="130"><template #default="{ row }"><span class="amount">{{ money(row.totalAmount) }}</span></template></el-table-column>
        <el-table-column prop="points" label="积分" width="90" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'NORMAL' ? 'success' : row.status === 'FROZEN' ? 'warning' : 'danger'">
              {{ row.status === 'NORMAL' ? '正常' : row.status === 'FROZEN' ? '冻结' : '黑名单' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="加入时间" width="150"><template #default="{ row }">{{ dateTime(row.createdAt) }}</template></el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'NORMAL'" link type="warning" @click="changeStatus(row, 'FROZEN')">冻结</el-button>
            <el-button v-else link type="success" @click="changeStatus(row, 'NORMAL')">恢复</el-button>
            <el-button v-if="row.status !== 'BLACKLIST'" link type="danger" @click="changeStatus(row, 'BLACKLIST')">拉黑</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
        :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
    </div>

    <el-dialog v-model="visible" title="新增会员" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="昵称" required><el-input v-model="form.nickname" placeholder="如：张阿姨 / 某物业" /></el-form-item>
        <el-form-item label="手机号" required><el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" /></el-form-item>
        <el-form-item label="归属站点">
          <el-select v-model="form.stationId" style="width:100%">
            <el-option v-for="s in stations" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="会员来源">
          <el-select v-model="form.source" style="width:100%">
            <el-option label="后台录入" value="ADMIN" />
            <el-option label="小程序" value="MINIAPP" />
            <el-option label="H5" value="H5" />
          </el-select>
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search } from '@element-plus/icons-vue'
import { tenantApi } from '../../api'
import { dateTime, money, num } from '../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const stations = ref<any[]>([])
const query = reactive({ page: 1, size: 10, keyword: '' })
const form = reactive<any>({ nickname: '', phone: '', stationId: undefined, source: 'ADMIN' })

const load = async () => {
  loading.value = true
  try {
    const data: any = await tenantApi.members(query)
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

const openCreate = () => {
  Object.assign(form, { nickname: '', phone: '', stationId: stations.value[0]?.id, source: 'ADMIN' })
  visible.value = true
}

const save = async () => {
  if (!form.nickname || !form.phone) {
    ElMessage.warning('请填写昵称与手机号')
    return
  }
  saving.value = true
  try {
    await tenantApi.createMember(form)
    ElMessage.success('会员创建成功')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const changeStatus = async (row: any, status: string) => {
  const text: any = { FROZEN: '冻结', NORMAL: '恢复', BLACKLIST: '拉黑' }
  await ElMessageBox.confirm(`确认${text[status]}会员「${row.nickname}」？`, `${text[status]}会员`, { type: 'warning' })
  await tenantApi.updateMemberStatus(row.id, status)
  ElMessage.success('状态已更新')
  load()
}

onMounted(async () => {
  stations.value = (await tenantApi.stations()) as any
  load()
})
</script>

<style scoped>
.m-avatar {
  width: 36px; height: 36px; border-radius: 50%; flex: none;
  background: linear-gradient(140deg, #e7f4ee, #d3ebdf); color: #0e6b50;
  display: grid; place-items: center; font-weight: 700;
}
</style>
