<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="来源单号" clearable class="filter-item" @keyup.enter="search" />
        <el-select v-model="query.type" placeholder="业务动作" clearable class="filter-item">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="query.way" placeholder="触发模块" clearable class="filter-item">
          <el-option v-for="item in wayOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-input v-model="query.goodsName" placeholder="货品名称" clearable class="filter-item" @keyup.enter="search" />
        <el-input v-model="query.createName" placeholder="操作人" clearable class="filter-item" @keyup.enter="search" />
        <el-date-picker
          v-model="query.dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
        />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="wms-toolbar-right">
          <el-button :loading="exporting" @click="exportRows">导出 CSV</el-button>
        </div>
      </div>
    </div>
    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column prop="createTime" label="时间" min-width="100">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main">{{ fmt(row.createTime).slice(0, 10) }}</span>
              <span class="wms-cell-sub">{{ fmt(row.createTime).slice(11, 19) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="type" label="业务动作" min-width="94" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="row.type === 'INBOUND' || row.type === 'UNFREEZE' ? 'success' : row.type === 'OUTBOUND' || row.type === 'FREEZE' ? 'warning' : 'info'">
              {{ typeMap[row.type] || '其他' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="way" label="模块" min-width="72" align="center">
          <template #default="{ row }">{{ wayMap[row.way] || '其他' }}</template>
        </el-table-column>
        <el-table-column prop="code" label="来源单号" min-width="150">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.code">{{ row.code || '—' }}</span>
              <span v-if="row.remark" class="wms-cell-sub" :title="row.remark">{{ row.remark }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="locationName" label="库位" min-width="118" show-overflow-tooltip />
        <el-table-column label="货品 / 批次" min-width="162">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.goodsName">{{ row.goodsName || '—' }}</span>
              <span class="wms-cell-sub" :title="row.batchNo">{{ row.batchNo || '无批次' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="original" label="变动前" min-width="60" align="right" />
        <el-table-column prop="alteration" label="变动" min-width="60" align="right">
          <template #default="{ row }">
            <span :class="Number(row.alteration) < 0 ? 'minus' : 'plus'">{{ row.alteration }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="result" label="变动后" min-width="60" align="right" />
        <el-table-column prop="resultFree" label="可用" min-width="60" align="right" />
        <el-table-column prop="createName" label="操作人" min-width="68" show-overflow-tooltip />
        <template #empty>
          <el-empty description="当前条件下没有库存流水" :image-size="80" />
        </template>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
        :page-sizes="[10,20,50]" background layout="total, sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'
import { downloadCsv } from '@/utils/export-csv'

defineOptions({ name: 'StockRecord' })
const loading = ref(false)
const exporting = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 20 })
const query = reactive<any>({
  like_code: '',
  type: '',
  way: '',
  goodsName: '',
  createName: '',
  dateRange: [] as string[]
})
const fmt = (v?: string) => (v ? v.replace('T', ' ').slice(0, 19) : '—')

const typeOptions = [
  { label: '全部动作', value: '' },
  { label: '入库上架', value: 'INBOUND' },
  { label: '出库交接', value: 'OUTBOUND' },
  { label: '损益调整', value: 'ADJUST' },
  { label: '跨仓调拨', value: 'TRANSFER' },
  { label: '同仓移库', value: 'MOVE' },
  { label: '人工冻结', value: 'FREEZE' },
  { label: '人工解冻', value: 'UNFREEZE' }
]
const typeMap: Record<string, string> = {
  INBOUND: '入库上架',
  OUTBOUND: '出库交接',
  ADJUST: '损益调整',
  TRANSFER: '跨仓调拨',
  MOVE: '同仓移库',
  FREEZE: '人工冻结',
  UNFREEZE: '人工解冻'
}
const wayOptions = [
  { label: '全部模块', value: '' },
  { label: '上架', value: 'GROUNDING' },
  { label: '交接', value: 'HANDOVER' },
  { label: '拣货', value: 'PICKING' },
  { label: '盘点', value: 'CHECK' },
  { label: '跨仓调拨', value: 'TRANSFER' },
  { label: '同仓移库', value: 'MOVE' },
  { label: '人工', value: 'MANUAL' }
]
const wayMap: Record<string, string> = {
  GROUNDING: '上架',
  HANDOVER: '交接',
  PICKING: '拣货',
  CHECK: '盘点',
  TRANSFER: '跨仓调拨',
  MOVE: '同仓移库',
  MANUAL: '人工'
}

function params(includePage = true) {
  const [start, end] = query.dateRange || []
  return {
    ...(includePage ? { current: page.current, size: page.size } : {}),
    like_code: query.like_code || undefined,
    type: query.type || undefined,
    way: query.way || undefined,
    like_goodsName: query.goodsName || undefined,
    like_createName: query.createName || undefined,
    ge_createTime: start ? `${start} 00:00:00` : undefined,
    le_createTime: end ? `${end} 23:59:59` : undefined
  }
}

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/stockRecord/page', method: 'get', params: params() })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => {
  Object.assign(query, { like_code: '', type: '', way: '', goodsName: '', createName: '', dateRange: [] })
  search()
}

async function exportRows() {
  exporting.value = true
  try {
    const res: any = await request({ url: '/stockRecord/list', method: 'get', params: params(false) })
    const data = res.data || []
    if (!data.length) {
      ElMessage.warning('当前筛选没有可导出的流水')
      return
    }
    downloadCsv(`库存流水-${new Date().toISOString().slice(0, 10)}.csv`, data, [
      { key: 'createTime', label: '时间', format: row => fmt(row.createTime) },
      { key: 'type', label: '业务动作', format: row => typeMap[row.type] || '其他' },
      { key: 'way', label: '触发模块', format: row => wayMap[row.way] || '其他' },
      { key: 'code', label: '来源单号' },
      { key: 'locationName', label: '库位' },
      { key: 'goodsName', label: '货品' },
      { key: 'batchNo', label: '批次' },
      { key: 'original', label: '变动前' },
      { key: 'alteration', label: '变动' },
      { key: 'result', label: '变动后' },
      { key: 'resultFree', label: '可用后' },
      { key: 'createName', label: '操作人' }
    ])
  } finally {
    exporting.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.filter-item { width: 130px; }
@media (max-width: 1400px) {
  .filter-item { width: 110px; }
}
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.plus { color: var(--wms-success-strong); font-weight: 600; }
.minus { color: var(--wms-danger-strong); font-weight: 600; }
</style>

