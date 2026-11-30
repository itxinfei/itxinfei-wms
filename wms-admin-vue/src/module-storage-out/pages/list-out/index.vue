<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="出库单号" clearable class="filter-lg" @keyup.enter="search" />
        <el-input v-model="query.like_ownerName" placeholder="货主名称" clearable class="filter-md" @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="wms-toolbar-right">
          <el-button :disabled="selectedRows.length < 2" @click="createWaveFromSelection">生成波次</el-button>
          <el-button type="primary" @click="router.push('/outbound/create')">新增出库单</el-button>
        </div>
      </div>
      <DocumentStageFilter
        v-model="query.status"
        :options="statusOptions"
        :counts="statusCounts"
        :total="total"
        @change="handleStageChange"
      />
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small" row-key="id"
        @selection-change="onSelectionChange">
        <el-table-column type="selection" width="46" :selectable="row => row.status === 1" />
        <el-table-column type="index" label="序号" width="52" />
        <el-table-column prop="code" label="出库单号" width="132" show-overflow-tooltip />
        <el-table-column prop="ownerName" label="货主" min-width="128" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="仓库" min-width="128" show-overflow-tooltip />
        <el-table-column label="承运商" width="76" show-overflow-tooltip>
          <template #default="{ row }">{{ row.carrierName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="goodsNum" label="数量" width="60" align="right" />
        <el-table-column label="计划出库" width="128">
          <template #default="{ row }">{{ formatTime(row.planOutTime) || '—' }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/outbound/detail/${row.id}`)">详情</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="createPicking(row)">生成拣货</el-button>
            <el-button v-if="row.status === 1 || row.status === 2" link type="danger" @click="cancel(row)">取消</el-button>
            <el-button v-if="row.status === 1 || row.status === 3" link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="没有符合条件的出库单" :image-size="80" /></template>
      </el-table>
      <div class="wms-pager">
        <el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
          :page-sizes="[10, 20, 50]" background layout="total, sizes, prev, pager, next"
          @current-change="load" @size-change="search" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import DocumentStageFilter from '@/components/document-stage-filter/index.vue'
import request from '@/utils/request_1'
import { getOutboundStatus } from '@/module-storage-out/api/out'
import { createWave } from '@/module-storage-out/api/wave'
import { confirmDialog, promptDialog } from '@/utils/dialog'

defineOptions({ name: 'OutboundList' })
const router = useRouter()
const loading = ref(false)
const rows = ref<any[]>([])
const selectedRows = ref<any[]>([])
const total = ref(0)
const statusCounts = ref<Record<string, number>>({})
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', like_ownerName: '', status: '' })

const statusOptions = [
  { label: '新建', value: 1 }, { label: '拣货中', value: 2 }, { label: '拣货完成', value: 4 },
  { label: '交接中', value: 5 }, { label: '交接完成', value: 6 }, { label: '已取消', value: 3 }
]
const statusText = (s: number) => statusOptions.find(i => i.value === s)?.label || '-'
const statusType = (s: number) => s === 3 ? 'info' : s === 6 ? 'success' : s === 2 || s === 5 ? 'warning' : 'primary'
const formatTime = (v?: string) => (v || '').replace('T', ' ').slice(0, 16)

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/outbound/pageDetail', method: 'get',
      params: { current: page.current, size: page.size, ...query } })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally { loading.value = false }
}
async function loadStatusCounts() {
  try {
    const res: any = await getOutboundStatus({
      code: query.like_code || undefined,
      ownerName: query.like_ownerName || undefined
    })
    statusCounts.value = res.data || {}
  } catch {
    statusCounts.value = {}
  }
}

async function refresh() {
  await Promise.all([load(), loadStatusCounts()])
}

function search() { page.current = 1; refresh() }
function handleStageChange() { page.current = 1; load() }
function reset() { query.like_code = ''; query.like_ownerName = ''; query.status = ''; search() }

function onSelectionChange(value: any[]) {
  selectedRows.value = value
}

async function createWaveFromSelection() {
  if (selectedRows.value.length < 2) {
    ElMessage.warning('至少选择 2 张出库单')
    return
  }
  if (!(await confirmDialog(`将选中的 ${selectedRows.value.length} 张出库单合并为波次并锁定库存？`, '生成波次'))) {
    return
  }
  const res: any = await createWave({ ids: selectedRows.value.map(row => row.id) })
  ElMessage.success(`已生成波次 ${res.data?.code || ''}`)
  await refresh()
  router.push('/wave')
}

async function createPicking(row: any) {
  if (!(await confirmDialog(`为「${row.code}」生成拣货任务并锁定库存？`, '生成拣货'))) {
    return
  }
  const res: any = await request({ url: '/outbound/picking', method: 'post', data: [row.id] })
  ElMessage.success(`已生成拣货任务：${(res.data?.results || []).join(',')}`)
  await refresh()
}
async function cancel(row: any) {
  const value = await promptDialog('请填写取消原因', '取消出库单', { inputValue: '手工取消' })
  if (value === null) {
    return
  }
  await request({ url: '/outbound/cancel', method: 'put', data: { id: row.id, reason: value } })
  ElMessage.success('已取消并释放锁定库存')
  await refresh()
}
async function remove(row: any) {
  if (!(await confirmDialog(`确认删除「${row.code}」？`, '删除出库单'))) {
    return
  }
  await request({ url: '/outbound', method: 'delete', params: { id: row.id } })
  ElMessage.success('已删除')
  await refresh()
}

onMounted(refresh)
</script>

<style scoped>
.filter-lg {
  width: 180px;
}

.filter-md {
  width: 150px;
}
</style>

