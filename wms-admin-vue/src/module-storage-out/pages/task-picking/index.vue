<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="拣货任务号" clearable class="filter-item" @keyup.enter="search" />
        <el-input v-model="query.like_outboundCode" placeholder="出库单号" clearable class="filter-item" @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="任务状态" clearable class="filter-item">
          <el-option label="待分配" :value="0" /><el-option label="进行中" :value="1" /><el-option label="已完成" :value="2" /><el-option label="已取消" :value="3" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="#" width="33" />
        <el-table-column prop="code" label="任务号" width="145" show-overflow-tooltip />
        <el-table-column prop="outboundCode" label="出库单号" width="145" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="仓库" min-width="135" show-overflow-tooltip />
        <el-table-column prop="ownerName" label="货主" min-width="135" show-overflow-tooltip />
        <el-table-column prop="pickingNum" label="应拣数量" width="76" align="right" />
        <el-table-column prop="realNum" label="实拣数量" width="76" align="right" />
        <el-table-column prop="personName" label="拣货员" width="70">
          <template #default="{ row }">{{ row.personName || (row.status === 2 ? '—' : '未分派') }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="78" align="center">
          <template #default="{ row }"><el-tag size="small" effect="plain" :type="['info','warning','success','info'][row.status]">{{ ['待分配','进行中','已完成','已取消'][row.status] }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="130">
          <template #default="{ row }">
            <el-button link type="primary" @click="showDetail(row)">明细</el-button>
            <el-button v-if="row.status === 0 || row.status === 1" link type="primary" @click="distribute(row)">分派</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="complete(row)">完成</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="wms-pager"><el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
        :page-sizes="[10, 20, 50]" background layout="total, sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </div>

    <el-dialog v-model="detailVisible" title="拣货明细" width="720px">
      <el-table :data="detailRows" border size="small">
        <el-table-column prop="goodsCode" label="货品编码" width="140" />
        <el-table-column prop="goodsName" label="货品名称" min-width="160" />
        <el-table-column prop="outboundNum" label="应拣" width="90" align="right" />
        <el-table-column prop="batchNo" label="批次" width="110" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'
import { promptDialog } from '@/utils/dialog'

defineOptions({ name: 'PickingTask' })
const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', like_outboundCode: '', status: '' })
const detailVisible = ref(false)
const detailRows = ref<any[]>([])

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/picking/pageDetail', method: 'get', params: { current: page.current, size: page.size, ...query } })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => { Object.assign(query, { like_code: '', like_outboundCode: '', status: '' }); search() }

async function showDetail(row: any) {
  const res: any = await request({ url: '/outboundList/list', method: 'get', params: { masterId: row.masterId } })
  detailRows.value = res.data || []
  detailVisible.value = true
}
async function distribute(row: any) {
  const value = await promptDialog('请填写拣货员', '分派拣货任务', { inputValue: row.personName || '' })
  if (value === null) {
    return
  }
  await request({ url: '/picking/distribute', method: 'put', data: { id: row.id, personName: value } })
  ElMessage.success('已分派')
  load()
}
async function complete(row: any) {
  const value = await promptDialog(`应拣数量 ${row.pickingNum}，请填写实拣数量`, '拣货完成', {
    inputValue: String(row.pickingNum ?? 0), inputPattern: /^\d+(\.\d{1,3})?$/, inputErrorMessage: '请输入数字'
  })
  if (value === null) {
    return
  }
  await request({ url: '/picking/complete', method: 'put', data: { id: row.id, realNum: Number(value) } })
  ElMessage.success('拣货完成，已生成交接任务')
  load()
}
onMounted(load)
</script>

<style scoped></style>

