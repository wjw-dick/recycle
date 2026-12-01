<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>套餐管理</h2>
        <p>五类配额与月/年价格。已被租户使用的套餐只能停售，不可删除。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openEdit()">新增套餐</el-button>
    </div>

    <div class="grid-4">
      <div v-for="p in plans" :key="p.id" class="plan-card" :class="{ recommended: p.name === '专业版' }">
        <span v-if="p.name === '专业版'" class="plan-badge">推荐</span>
        <div class="plan-name">{{ p.name }} <el-tag v-if="p.status !== 1" size="small" type="info" style="margin-left:6px">已停售</el-tag></div>
        <div class="plan-price">¥{{ p.priceMonth }}<small> / 月</small></div>
        <div class="muted" style="font-size:12px">年付 ¥{{ p.priceYear }}</div>
        <div class="plan-features">
          <div><el-icon><CircleCheck /></el-icon>{{ p.seatLimit >= 9999 ? '不限' : p.seatLimit }} 个账号席位</div>
          <div><el-icon><CircleCheck /></el-icon>{{ p.storeLimit >= 9999 ? '不限' : p.storeLimit }} 个站点</div>
          <div><el-icon><CircleCheck /></el-icon>{{ p.storageGb }} GB 存储空间</div>
          <div><el-icon><CircleCheck /></el-icon>{{ Number(p.smsQuota).toLocaleString() }} 条短信 / 月</div>
          <div><el-icon><CircleCheck /></el-icon>{{ Number(p.apiQuota).toLocaleString() }} 次 API / 月</div>
        </div>
        <div style="display:flex;gap:8px">
          <el-button style="flex:1" @click="openEdit(p)">编辑</el-button>
          <el-button style="flex:1" type="danger" plain @click="removePlan(p)">删除</el-button>
        </div>
      </div>
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑套餐' : '新增套餐'" width="520px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="套餐名称"><el-input v-model="form.name" placeholder="如：标准版" /></el-form-item>
        <el-form-item label="账号席位"><el-input-number v-model="form.seatLimit" :min="1" /></el-form-item>
        <el-form-item label="站点上限"><el-input-number v-model="form.storeLimit" :min="1" /></el-form-item>
        <el-form-item label="存储 (GB)"><el-input-number v-model="form.storageGb" :min="1" /></el-form-item>
        <el-form-item label="短信 / 月"><el-input-number v-model="form.smsQuota" :min="0" :step="100" /></el-form-item>
        <el-form-item label="API / 月"><el-input-number v-model="form.apiQuota" :min="0" :step="10000" /></el-form-item>
        <el-form-item label="月价 (元)"><el-input-number v-model="form.priceMonth" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="年价 (元)"><el-input-number v-model="form.priceYear" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="试用天数"><el-input-number v-model="form.trialDays" :min="0" :max="90" /></el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="在售" inactive-text="停售" />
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
import { Plus } from '@element-plus/icons-vue'
import { platformApi } from '../../api'

const plans = ref<any[]>([])
const visible = ref(false)
const saving = ref(false)
const form = reactive<any>({})

const load = async () => {
  plans.value = (await platformApi.plans()) as any
}

const openEdit = (p?: any) => {
  Object.assign(form, p || {
    name: '', seatLimit: 30, storeLimit: 5, storageGb: 50, smsQuota: 5000,
    apiQuota: 500000, priceMonth: 399, priceYear: 3990, trialDays: 14, status: 1, isDefault: 0
  })
  visible.value = true
}

const save = async () => {
  if (!form.name) {
    ElMessage.warning('请输入套餐名称')
    return
  }
  saving.value = true
  try {
    await platformApi.savePlan({ ...form })
    ElMessage.success('套餐已保存')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const removePlan = async (p: any) => {
  await ElMessageBox.confirm(`确认删除套餐「${p.name}」？已被租户使用的套餐将无法删除。`, '删除套餐', { type: 'warning' })
  await platformApi.deletePlan(p.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
