<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="来源单号" clearable style="width: 170px" @keyup.enter="search" />
        <el-select v-model="query.type" placeholder="类型" clearable style="width: 130px">
          <el-option label="入库" value="IN" /><el-option label="出库" value="OUTBOUND" /><el-option label="调整" value="ADJUST" />
        </el-select>
        <el-select v-model="query.way" placeholder="来源" clearable style="width: 130px">
          <el-option label="上架" value="GROUNDING" /><el-option label="拣货" value="PICKING" /><el-option label="盘点" value="CHECK" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>
    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="createTime" label="时间" width="160"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column prop="type" label="类型" width="100" />
        <el-table-column prop="way" label="来源" width="100" />
        <el-table-column prop="code" label="来源单号" width="170" />
        <el-table-column prop="locationName" label="库位" width="120" />
        <el-table-column prop="goodsName" label="货品" min-width="160" />
        <el-table-column prop="batchNo" label="批次" width="120" />
        <el-table-column prop="original" label="原数量" width="90" align="right" />
        <el-table-column prop="alteration" label="变动" width="90" align="right" />
        <el-table-column prop="result" label="结果" width="90" align="right" />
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

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/stockRecord/page', method: 'get', params: { current: page.current, size: page.size, ...query } })
    rows.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => { Object.assign(query, { like_code: '', type: '', way: '' }); search() }
onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>
