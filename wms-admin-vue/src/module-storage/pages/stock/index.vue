<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-select v-model="query.warehouseId" placeholder="仓库" clearable filterable style="width: 150px">
          <el-option v-for="i in warehouses" :key="i.id" :label="i.name" :value="i.id" />
        </el-select>
        <el-select v-model="query.ownerId" placeholder="货主" clearable filterable style="width: 150px">
          <el-option v-for="i in owners" :key="i.id" :label="i.name" :value="i.id" />
        </el-select>
        <el-input v-model="query.like_goodsCode" placeholder="货品编码" clearable style="width: 140px" @keyup.enter="search" />
        <el-input v-model="query.like_locationCode" placeholder="库位编码" clearable style="width: 130px" @keyup.enter="search" />
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>
    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="warehouseName" label="仓库" width="110" />
        <el-table-column prop="areaName" label="库区" width="110" />
        <el-table-column prop="locationCode" label="库位" width="110" />
        <el-table-column prop="ownerName" label="货主" min-width="130" />
        <el-table-column prop="goodsCode" label="货品编码" width="140" />
        <el-table-column prop="goodsName" label="货品名称" min-width="160" />
        <el-table-column prop="batchNo" label="批次" width="120" />
        <el-table-column prop="total" label="库存总数" width="100" align="right" />
        <el-table-column prop="frozen" label="冻结" width="90" align="right" />
        <el-table-column prop="free" label="可用" width="90" align="right" />
        <el-table-column prop="status" label="状态" width="80" align="center">
          <template #default="{ row }"><el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '正常' : '冻结' }}</el-tag></template>
        </el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
        :page-sizes="[10,20,50]" background layout="total, sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import request from '@/utils/request_1'

defineOptions({ name: 'StockList' })
const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const warehouses = ref<any[]>([])
const owners = ref<any[]>([])
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ warehouseId: '', ownerId: '', like_goodsCode: '', like_locationCode: '' })

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/stock/page', method: 'get', params: { current: page.current, size: page.size, ...query } })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => { Object.assign(query, { warehouseId: '', ownerId: '', like_goodsCode: '', like_locationCode: '' }); search() }
onMounted(async () => {
  const [w, o] = await Promise.all([
    request({ url: '/warehouse/list', method: 'get' }),
    request({ url: '/owner/list', method: 'get' })
  ])
  warehouses.value = w.data || []
  owners.value = o.data || []
  load()
})
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>

