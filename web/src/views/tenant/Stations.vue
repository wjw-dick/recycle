<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>站点管理</h2>
        <p>站点地址、服务半径、营业时间与负责人。站点是收货、库存与结算的最小经营单元。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openEdit()">新增站点</el-button>
    </div>

    <div class="grid-2">
      <div v-for="s in stations" :key="s.id" class="panel station-card">
        <div class="station-map">
          <div class="map-grid"></div>
          <div class="map-pin">
            <el-icon><LocationFilled /></el-icon>
          </div>
          <span class="map-coord">{{ s.lng }}, {{ s.lat }}</span>
          <span class="pill" :class="s.status === 1 ? 'green' : 'grey'" style="position:absolute;top:14px;right:14px">
            {{ s.status === 1 ? '营业中' : '已停用' }}
          </span>
        </div>
        <div class="station-body">
          <div style="display:flex;align-items:center;justify-content:space-between">
            <h3 style="margin:0;font-size:17px">{{ s.name }}</h3>
            <el-button size="small" @click="openEdit(s)">编辑</el-button>
          </div>
          <div class="muted" style="font-size:12.5px;margin-top:8px;display:flex;align-items:center;gap:6px">
            <el-icon><Location /></el-icon>{{ s.address }}
          </div>
          <div class="station-meta">
            <div><span>负责人</span><b>{{ s.manager || '-' }}</b></div>
            <div><span>联系电话</span><b>{{ s.phone || '-' }}</b></div>
            <div><span>营业时间</span><b>{{ s.businessHours }}</b></div>
            <div><span>服务半径</span><b>{{ (Number(s.serviceRadius) / 1000).toFixed(1) }} km</b></div>
          </div>
        </div>
      </div>
    </div>
    <div v-if="!stations.length" class="panel panel-pad empty-hint">暂无站点，请先新增站点</div>

    <el-dialog v-model="visible" :title="form.id ? '编辑站点' : '新增站点'" width="540px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="站点名称" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="详细地址"><el-input v-model="form.address" /></el-form-item>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:0 16px">
          <el-form-item label="经度"><el-input-number v-model="form.lng" :precision="6" :step="0.0001" style="width:100%" /></el-form-item>
          <el-form-item label="纬度"><el-input-number v-model="form.lat" :precision="6" :step="0.0001" style="width:100%" /></el-form-item>
        </div>
        <el-form-item label="服务半径">
          <el-input-number v-model="form.serviceRadius" :min="500" :step="500" style="width:160px" />
          <span class="muted" style="margin-left:8px;font-size:12px">米</span>
        </el-form-item>
        <el-form-item label="营业时间"><el-input v-model="form.businessHours" placeholder="08:00-18:00" /></el-form-item>
        <el-form-item label="负责人"><el-input v-model="form.manager" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="营业" inactive-text="停用" />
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
import { ElMessage } from 'element-plus'
import { Location, LocationFilled, Plus } from '@element-plus/icons-vue'
import { tenantApi } from '../../api'

const stations = ref<any[]>([])
const visible = ref(false)
const saving = ref(false)
const form = reactive<any>({})

const load = async () => {
  stations.value = (await tenantApi.stations()) as any
}

const openEdit = (row?: any) => {
  Object.assign(form, row ? { ...row } : {
    name: '', address: '', lng: 120.1, lat: 30.28, serviceRadius: 5000,
    businessHours: '08:00-18:00', manager: '', phone: '', status: 1
  })
  visible.value = true
}

const save = async () => {
  if (!form.name) {
    ElMessage.warning('请输入站点名称')
    return
  }
  saving.value = true
  try {
    await tenantApi.saveStation({ ...form }, form.id)
    ElMessage.success('站点已保存')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.station-card { overflow: hidden; padding: 0; }
.station-map {
  height: 128px; position: relative; overflow: hidden;
  background:
    radial-gradient(280px 160px at 70% 30%, rgba(143, 191, 63, 0.16), transparent 65%),
    linear-gradient(135deg, #0b2e22, #144a36);
}
.map-grid {
  position: absolute; inset: 0;
  background-image: linear-gradient(rgba(255,255,255,.06) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,.06) 1px, transparent 1px);
  background-size: 34px 34px;
}
.map-pin {
  position: absolute; left: 50%; top: 48%; transform: translate(-50%, -50%);
  width: 42px; height: 42px; border-radius: 50%;
  background: rgba(168, 212, 90, 0.18); color: #cbe89a;
  display: grid; place-items: center; font-size: 20px;
  box-shadow: 0 0 0 10px rgba(168, 212, 90, 0.08);
}
.map-coord {
  position: absolute; bottom: 12px; left: 14px; font-size: 11px; color: #8fb3a2;
  font-family: ui-monospace, monospace;
}
.station-body { padding: 18px 20px 20px; }
.station-meta {
  margin-top: 16px; display: grid; grid-template-columns: 1fr 1fr; gap: 10px 18px;
  font-size: 12px;
}
.station-meta span { color: #86998f; margin-right: 8px; }
.station-meta b { color: #2a463a; font-weight: 600; }
</style>
