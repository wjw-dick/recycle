<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>品类管理</h2>
        <p>三级品类树（大类 / 细类 / 规格）。危废黑名单为系统内置，不可删除、不可下单。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openEdit(null, 0)">新增大类</el-button>
    </div>

    <div class="panel panel-pad">
      <el-table :data="tree" row-key="id" default-expand-all :tree-props="{ children: 'children' }">
        <el-table-column label="品类名称" min-width="240">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:8px">
              <span :style="{ fontWeight: row.level === 1 ? 700 : 500, color: row.level === 1 ? '#143127' : '#3f5a4c' }">{{ row.name }}</span>
              <el-tag v-if="row.hazmat === 1" size="small" type="danger" effect="plain">危废拦截</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="层级" width="100">
          <template #default="{ row }">
            <span class="pill grey">{{ ['', '大类', '细类', '规格'][row.level] }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="unit" label="计价单位" width="100" />
        <el-table-column label="基准价" width="120">
          <template #default="{ row }">
            <span v-if="row.basePrice" class="amount">¥{{ row.basePrice }}</span>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.level < 3 && row.hazmat !== 1" link type="primary" @click="openEdit(null, row.id)">添加子类</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.hazmat !== 1" link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑品类' : '新增品类'" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="上级品类">
          <el-select v-model="form.parentId" style="width:100%" :disabled="!!form.id">
            <el-option label="无（作为大类）" :value="0" />
            <el-option v-for="c in parentOptions" :key="c.id" :label="`${'　'.repeat(c.level - 1)}${c.name}`" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="品类名称" required><el-input v-model="form.name" placeholder="如：纸箱" /></el-form-item>
        <el-form-item label="计价单位">
          <el-select v-model="form.unit" style="width:100%">
            <el-option label="千克 kg" value="kg" />
            <el-option label="台" value="台" />
            <el-option label="件" value="件" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" /></el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item v-if="form.hazmat === 1" label="提示">
          <span class="text-danger">危废品类由系统内置，保持停用且不可删除</span>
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

const tree = ref<any[]>([])
const visible = ref(false)
const saving = ref(false)
const form = reactive<any>({})

const flatten = (nodes: any[], result: any[] = []) => {
  for (const n of nodes) {
    result.push(n)
    if (n.children?.length) flatten(n.children, result)
  }
  return result
}

const parentOptions = computed(() => flatten(tree.value).filter((n) => n.level < 3 && n.hazmat !== 1))

const load = async () => {
  tree.value = (await tenantApi.categories()) as any
}

const openEdit = (row: any, parentId?: number) => {
  Object.assign(form, row ? { ...row, children: undefined } : {
    parentId: parentId ?? 0, name: '', unit: 'kg', sort: 0, status: 1, hazmat: 0
  })
  if (row) form.parentId = row.parentId
  visible.value = true
}

const save = async () => {
  if (!form.name) {
    ElMessage.warning('请输入品类名称')
    return
  }
  saving.value = true
  try {
    await tenantApi.saveCategory({ ...form })
    ElMessage.success('品类已保存')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

const remove = async (row: any) => {
  await ElMessageBox.confirm(`确认删除品类「${row.name}」？已被订单使用的品类不可删除。`, '删除品类', { type: 'warning' })
  await tenantApi.deleteCategory(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
