<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2>平台审计</h2>
        <p>平台侧写操作全量留痕，只读不可删，可按操作人 / 模块 / 时间检索。</p>
      </div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="panel panel-pad">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="搜索操作人 / 模块" clearable style="width:260px" @keyup.enter="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" @click="search">查询</el-button>
        <div class="spacer"></div>
        <el-tag type="info" effect="plain">保留 3 年 · 只读</el-tag>
      </div>

      <el-table :data="rows" v-loading="loading">
        <el-table-column prop="operator" label="操作人" width="120" />
        <el-table-column prop="module" label="模块" width="150" />
        <el-table-column prop="action" label="动作" width="170" />
        <el-table-column prop="detail" label="详情" min-width="380" show-overflow-tooltip>
          <template #default="{ row }"><span class="muted">{{ row.detail }}</span></template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column label="操作时间" width="170">
          <template #default="{ row }">{{ dateTime(row.created_at) }}</template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" :total="total"
        :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="load" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { platformApi } from '../../api'
import { dateTime } from '../../utils/format'

const rows = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, keyword: '' })

const load = async () => {
  loading.value = true
  try {
    const data: any = await platformApi.audits(query)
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

onMounted(load)
</script>
