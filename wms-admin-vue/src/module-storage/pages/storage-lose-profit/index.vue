<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="损益单号" clearable class="filter-item" @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="状态" clearable class="filter-item">
          <el-option label="待审核" :value="1" /><el-option label="已审核" :value="2" /><el-option label="已取消" :value="3" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="wms-toolbar-right"><span class="sum">累计损益金额：{{ Number(sum.money || 0).toFixed(2) }}</span></div>
      </div>
    </div>
    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="#" width="40" />
        <el-table-column label="损益单号 / 盘点任务" width="170">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.code">{{ row.code || '—' }}</span>
              <span class="wms-cell-sub" :title="row.taskCode">{{ row.taskCode || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="仓库 / 库区库位" width="215">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.warehouseName">{{ row.warehouseName || '—' }}</span>
              <span class="wms-cell-sub" :title="`${row.areaName || '—'}，${row.locationName || '—'}`">{{ row.areaName || '—' }}，{{ row.locationName || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="goodsName" label="货品" min-width="132" show-overflow-tooltip />
        <el-table-column label="损益类型" width="80" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="Number(row.idNum || 0) >= 0 ? 'success' : 'danger'">{{ lossType(row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="idNum" label="损益数量" width="78" align="right" />
        <el-table-column prop="idMoney" label="损益金额" width="80" align="right" />
        <el-table-column prop="status" label="状态 / 审核人" width="120" align="center">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <el-tag size="small" effect="plain" :type="['warning','success','info'][row.status - 1]">{{ ['待审核','已审核','已取消'][row.status - 1] }}</el-tag>
              <span v-if="row.status === 2" class="wms-cell-sub" :title="`${row.approver || '—'} ${formatTime(row.approveTime)}`">{{ row.approver || '—' }} {{ formatTime(row.approveTime) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110">
          <template #default="{ row }">
            <el-button v-if="row.status === 1" link type="success" @click="audit(row)">审核通过</el-button>
            <el-button v-if="row.status === 1" link type="danger" @click="cancel(row)">取消</el-button>
            <span v-else class="action-empty">—</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="wms-pager"><el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
        :page-sizes="[10,20,50]" background layout="total, sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'
import { confirmDialog } from '@/utils/dialog'

defineOptions({ name: 'StorageLossProfit' })
const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const sum = ref<any>({})
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', status: '' })

async function load() {
  loading.value = true
  try {
    const [res, s]: any = await Promise.all([
      request({ url: '/increaseDecrease/pageDetail', method: 'get', params: { current: page.current, size: page.size, ...query } }),
      request({ url: '/increaseDecrease/sum', method: 'get' })
    ])
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
    sum.value = s.data || {}
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => { query.like_code = ''; query.status = ''; search() }
const lossType = (row: any) => {
  const num = Number(row.idNum || 0)
  if (!num) return '—'
  return num > 0 ? '盘盈' : '盘亏'
}
const formatTime = (value: any) => {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(5, 16)
}
async function audit(row: any) {
  if (!(await confirmDialog(`审核「${row.code}」将按损益数量调整库存，确认？`, '审核损益单'))) {
    return
  }
  await request({ url: '/increaseDecrease/change', method: 'put', data: { id: row.id } })
  ElMessage.success('审核完成，库存已调整')
  load()
}
async function cancel(row: any) {
  if (!(await confirmDialog(`确认取消「${row.code}」？`, '取消'))) {
    return
  }
  await request({ url: '/increaseDecrease/cancel', method: 'put', data: { id: row.id } })
  ElMessage.success('已取消')
  load()
}
onMounted(load)
</script>

<style scoped>
.sum { font-size: var(--font-13); color: var(--wms-text-secondary); }
.action-empty { color: var(--wms-text-placeholder); }
</style>

