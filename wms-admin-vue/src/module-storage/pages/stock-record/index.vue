<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="来源单号" clearable style="width: 170px" @keyup.enter="search" />
        <el-select v-model="query.type" placeholder="类型" clearable style="width: 130px">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="query.way" placeholder="来源" clearable style="width: 130px">
          <el-option v-for="item in wayOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>
    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="createTime" label="时间" width="160"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column prop="type" label="类型" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.type === 'INBOUND' ? 'success' : row.type === 'OUTBOUND' ? 'warning' : 'info'">
              {{ typeMap[row.type] || row.type }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="way" label="来源" width="90" align="center">
          <template #default="{ row }">{{ wayMap[row.way] || row.way }}</template>
        </el-table-column>
        <el-table-column prop="code" label="来源单号" width="170" />
        <el-table-column prop="locationName" label="库位" width="120" />
        <el-table-column prop="goodsName" label="货品" min-width="150" />
        <el-table-column prop="batchNo" label="批次" width="120" />
        <el-table-column prop="original" label="变动前" width="90" align="right" />
        <el-table-column prop="alteration" label="变动" width="90" align="right">
          <template #default="{ row }">
            <span :class="Number(row.alteration) < 0 ? 'minus' : 'plus'">{{ row.alteration }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="result" label="变动后" width="90" align="right" />
        <el-table-column prop="originalFree" label="可用变动前" width="100" align="right" />
        <el-table-column prop="resultFree" label="可用变动后" width="100" align="right" />
        <el-table-column prop="createName" label="操作人" width="110" />
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
        :page-sizes="[10,20,50]" background layout="total, sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import request from '@/utils/request_1'

defineOptions({ name: 'StockRecord' })
const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', type: '', way: '' })
const fmt = (v?: string) => (v || '').replace('T', ' ').slice(0, 19)

const typeOptions = [
  { label: '入库上架', value: 'INBOUND' },
  { label: '出库交接', value: 'OUTBOUND' },
  { label: '损益调整', value: 'ADJUST' }
]
const typeMap: Record<string, string> = {
  INBOUND: '入库上架',
  OUTBOUND: '出库交接',
  ADJUST: '损益调整'
}
const wayOptions = [
  { label: '上架', value: 'GROUNDING' },
  { label: '交接', value: 'HANDOVER' },
  { label: '拣货', value: 'PICKING' },
  { label: '盘点', value: 'CHECK' }
]
const wayMap: Record<string, string> = {
  GROUNDING: '上架',
  HANDOVER: '交接',
  PICKING: '拣货',
  CHECK: '盘点'
}

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/stockRecord/page', method: 'get', params: { current: page.current, size: page.size, ...query } })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => { Object.assign(query, { like_code: '', type: '', way: '' }); search() }
onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.plus { color: #0f9f8f; font-weight: 600; }
.minus { color: #d9534f; font-weight: 600; }
</style>

