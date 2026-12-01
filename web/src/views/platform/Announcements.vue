<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>平台公告</h2>
        <p>面向租户发布版本更新、政策提醒与运营通知，支持定向可见与定时发布。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openEdit()">发布公告</el-button>
    </div>

    <div class="panel panel-pad">
      <el-table :data="rows" v-loading="loading">
        <el-table-column label="公告" min-width="320">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:8px">
              <el-tag v-if="row.pinned === 1" size="small" type="danger">置顶</el-tag>
              <span style="font-weight:600;color:#223c30">{{ row.title }}</span>
            </div>
            <div class="muted" style="font-size:12px;margin-top:4px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:520px">{{ row.content }}</div>
          </template>
        </el-table-column>
        <el-table-column label="可见范围" width="130">
          <template #default="{ row }">
            {{ row.targetType === 'ALL' ? '全部租户' : row.targetType === 'PLAN' ? '指定套餐' : '指定租户' }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'PUBLISHED' ? 'success' : 'info'">
              {{ row.status === 'PUBLISHED' ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="170">
          <template #default="{ row }">{{ dateTime(row.publishAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
        :page-sizes="[10, 20]" layout="total, sizes, prev, pager, next" @change="load" />
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑公告' : '发布公告'" width="620px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="标题"><el-input v-model="form.title" placeholder="公告标题" maxlength="120" show-word-limit /></el-form-item>
        <el-form-item label="正文">
          <el-input v-model="form.content" type="textarea" :rows="7" placeholder="支持纯文本，建议控制在一屏内" />
        </el-form-item>
        <el-form-item label="可见范围">
          <el-select v-model="form.targetType" style="width:180px">
            <el-option label="全部租户" value="ALL" />
            <el-option label="指定套餐" value="PLAN" />
            <el-option label="指定租户" value="TENANT" />
          </el-select>
          <el-input v-if="form.targetType === 'PLAN'" v-model="form.targetValue" placeholder="套餐名称，如：专业版" style="width:200px;margin-left:10px" />
          <el-input v-if="form.targetType === 'TENANT'" v-model="form.targetValue" placeholder="租户编码，多个用逗号分隔" style="width:250px;margin-left:10px" />
        </el-form-item>
        <el-form-item label="发布时间">
          <el-date-picker v-model="form.publishAt" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="留空立即发布" style="width:100%" />
        </el-form-item>
        <el-form-item label="选项">
          <el-checkbox v-model="pinned">置顶显示</el-checkbox>
          <el-checkbox v-model="published" style="margin-left:16px">立即发布（取消则为草稿）</el-checkbox>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存公告</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { platformApi } from '../../api'
import { dateTime } from '../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const query = reactive({ page: 1, size: 10 })
const form = reactive<any>({})
const pinned = ref(false)
const published = ref(true)

const load = async () => {
  loading.value = true
  try {
    const data: any = await platformApi.announcements(query)
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const openEdit = (row?: any) => {
  Object.assign(form, row || { title: '', content: '', targetType: 'ALL', targetValue: '', publishAt: null })
  pinned.value = row?.pinned === 1
  published.value = row ? row.status === 'PUBLISHED' : true
  visible.value = true
}

const save = async () => {
  if (!form.title) {
    ElMessage.warning('请输入公告标题')
    return
  }
  saving.value = true
  try {
    await platformApi.saveAnnouncement({
      ...form,
      pinned: pinned.value ? 1 : 0,
      status: published.value ? 'PUBLISHED' : 'DRAFT'
    })
    ElMessage.success('公告已保存')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const remove = async (row: any) => {
  await ElMessageBox.confirm(`确认删除公告「${row.title}」？`, '删除公告', { type: 'warning' })
  await platformApi.deleteAnnouncement(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
