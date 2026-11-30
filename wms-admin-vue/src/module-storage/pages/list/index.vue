<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="盘点单号" clearable class="filter-item" @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="单据状态" clearable class="filter-md">
          <el-option v-for="i in statusOptions" :key="i.value" :label="i.label" :value="i.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="wms-toolbar-right"><el-button type="primary" @click="router.push('/check/create')">新增盘点单</el-button></div>
      </div>
    </div>
    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="#" width="44" />
        <el-table-column label="盘点单" min-width="180">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.code">{{ row.code || '—' }}</span>
              <span class="wms-cell-sub">{{ checkMeta(row) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="仓库 / 货主" min-width="220">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.warehouseName">{{ row.warehouseName || '—' }}</span>
              <span class="wms-cell-sub" :title="row.ownerName">{{ row.ownerName || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="范围" width="100">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main">{{ row.goodsTotal ?? 0 }} 货品</span>
              <span class="wms-cell-sub">{{ row.locationTotal ?? 0 }} 库位</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="planCheckTime" label="计划时间" width="140"><template #default="{ row }">{{ fmt(row.planCheckTime) || '—' }}</template></el-table-column>
        <el-table-column prop="status" label="状态" width="96" align="center">
          <template #default="{ row }"><el-tag size="small" effect="plain" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="190">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/check/detail/${row.id}`)">详情</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="createTask(row)">生成任务</el-button>
            <el-button v-if="row.status === 1 || row.status === 2 || row.status === 4" link type="danger" @click="cancel(row)">取消</el-button>
            <el-button v-if="row.status === 1 || row.status === 6" link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
        :page-sizes="[10,20,50]" background layout="total, sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'
import { confirmDialog, promptDialog } from '@/utils/dialog'

defineOptions({ name: 'CheckList' })
const router = useRouter()
const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', status: '' })
const statusOptions = [
  { label: '新建', value: 1 }, { label: '一盘', value: 2 }, { label: '一盘完成', value: 3 },
  { label: '复盘', value: 4 }, { label: '复盘完成', value: 5 }, { label: '已取消', value: 6 }
]
const statusText = (s: number) => statusOptions.find(i => i.value === s)?.label || '—'
const statusType = (s: number) => s === 6 ? 'info' : s === 5 ? 'success' : 'warning'
const fmt = (v?: string) => (v || '').replace('T', ' ').slice(0, 16)
const checkTypeText = (v?: string) => {
  if (!v) return '—'
  return String(v).toLowerCase() === 'all' ? '全盘' : v
}
const checkDimensionText = (v?: string) => {
  if (!v) return '—'
  return v === 'HP' ? '货品' : v
}
const checkMeta = (row: any) => `${row.blind ? '盲盘 · ' : ''}${checkTypeText(row.type)}，${checkDimensionText(row.dimension)}`

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/check/pageDetail', method: 'get', params: { current: page.current, size: page.size, ...query } })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => { query.like_code = ''; query.status = ''; search() }
async function createTask(row: any) {
  const res: any = await request({ url: '/check/task', method: 'post', data: [row.id] })
  if (res.data?.errors?.length) ElMessage.warning(res.data.errors.join('；'))
  else ElMessage.success('已生成盘点任务')
  load()
}
async function cancel(row: any) {
  const value = await promptDialog('请填写取消原因', '取消盘点单', { inputValue: '手工取消' })
  if (value === null) {
    return
  }
  await request({ url: '/check/cancel', method: 'put', data: { id: row.id, reason: value } })
  ElMessage.success('已取消')
  load()
}
async function remove(row: any) {
  if (!(await confirmDialog(`确认删除「${row.code}」？`, '删除'))) {
    return
  }
  await request({ url: '/check', method: 'delete', params: { id: row.id } })
  ElMessage.success('已删除')
  load()
}
onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>

