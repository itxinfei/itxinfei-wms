<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="任务号" clearable style="width: 170px" @keyup.enter="search" />
        <el-input v-model="query.like_checkCode" placeholder="盘点单号" clearable style="width: 170px" @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="任务状态" clearable style="width: 130px">
          <el-option label="待盘点" :value="0" /><el-option label="盘点中" :value="1" /><el-option label="已完成" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>
    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column prop="code" label="任务号" width="170" />
        <el-table-column prop="checkCode" label="盘点单号" width="170" />
        <el-table-column prop="checkNum" label="轮次" width="80"><template #default="{ row }">{{ row.checkNum === 1 ? '初盘' : '复盘' }}</template></el-table-column>
        <el-table-column prop="warehouseName" label="仓库" min-width="110" />
        <el-table-column prop="areaName" label="库区" width="110" />
        <el-table-column prop="stockTotal" label="库存条数" width="95" align="right" />
        <el-table-column prop="checkTotal" label="已盘条数" width="95" align="right" />
        <el-table-column prop="differenceNum" label="差异条数" width="95" align="right" />
        <el-table-column prop="personName" label="盘点员" width="90" />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }"><el-tag size="small" :type="['info','warning','success'][row.status]">{{ ['待盘点','盘点中','已完成'][row.status] }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 2" link type="primary" @click="distribute(row)">分派</el-button>
            <el-button v-if="row.status !== 2" link type="primary" @click="openEntry(row)">录入实盘</el-button>
            <el-button v-if="row.status === 2 && row.checkNum === 1 && row.differenceNum > 0" link type="warning" @click="doubleCheck(row)">生成复盘</el-button>
            <el-button v-if="row.status === 2 && row.checkNum === 2" link type="danger" @click="createLoss(row)">生成损益</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
        :page-sizes="[10,20,50]" background layout="total, sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </div>

    <el-dialog v-model="entryVisible" title="录入实盘数量" width="820px">
      <el-table :data="entryRows" border size="small" max-height="440">
        <el-table-column prop="locationCode" label="库位" width="110" />
        <el-table-column prop="goodsCode" label="货品编码" width="130" />
        <el-table-column prop="goodsName" label="货品名称" min-width="150" />
        <el-table-column prop="batchNo" label="批次" width="110" />
        <el-table-column prop="stockNum" label="账面" width="90" align="right" />
        <el-table-column label="实盘" width="130">
          <template #default="{ row }"><el-input-number v-model="row.checkNum" :min="0" :precision="3" :controls="false" style="width: 100%" /></template>
        </el-table-column>
        <el-table-column label="差异" width="90" align="right">
          <template #default="{ row }">{{ diff(row) }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="entryVisible = false">取消</el-button>
        <el-button type="primary" :loading="entrySaving" @click="saveEntry">保存并完成任务</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request_1'

defineOptions({ name: 'CheckTask' })
const router = useRouter()
const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', like_checkCode: '', status: '' })
const entryVisible = ref(false)
const entrySaving = ref(false)
const entryRows = ref<any[]>([])
const currentTask = ref<any>({})

const diff = (row: any) => Number((Number(row.checkNum || 0) - Number(row.stockNum || 0)).toFixed(3))

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/checkTask/pageDetail', method: 'get', params: { current: page.current, size: page.size, ...query } })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally { loading.value = false }
}
const search = () => { page.current = 1; load() }
const reset = () => { Object.assign(query, { like_code: '', like_checkCode: '', status: '' }); search() }

async function distribute(row: any) {
  const { value } = await ElMessageBox.prompt('请填写盘点员', '分派盘点任务', { inputValue: row.personName || '' })
  await request({ url: '/checkTask/distribute', method: 'put', data: { id: row.id, personName: value } })
  ElMessage.success('已分派')
  load()
}
async function openEntry(row: any) {
  currentTask.value = row
  const res: any = await request({ url: '/checkList/list', method: 'get', params: { taskId: row.id } })
  entryRows.value = (res.data || []).map((i: any) => ({ ...i, checkNum: i.checkNum ?? i.stockNum ?? 0 }))
  entryVisible.value = true
}
async function saveEntry() {
  entrySaving.value = true
  try {
    for (const row of entryRows.value) {
      await request({ url: '/checkList', method: 'put', data: { id: row.id, checkNum: row.checkNum, remark: row.remark } })
    }
    const res: any = await request({ url: '/checkTask/complete', method: 'put', data: [currentTask.value.id] })
    if (res.data?.errors?.length) ElMessage.warning(res.data.errors.join('；'))
    else ElMessage.success('盘点任务已完成')
    entryVisible.value = false
    load()
  } finally { entrySaving.value = false }
}
async function doubleCheck(row: any) {
  const res: any = await request({ url: '/checkTask/task', method: 'post', data: [row.id] })
  if (res.data?.errors?.length) ElMessage.warning(res.data.errors.join('；'))
  else ElMessage.success('已生成复盘任务')
  load()
}
async function createLoss(row: any) {
  const res: any = await request({ url: '/checkTask/increaseDecrease', method: 'post', data: [row.id] })
  if (res.data?.errors?.length) ElMessage.warning(res.data.errors.join('；'))
  else { ElMessage.success('已生成损益单'); router.push('/check/loss-profit') }
  load()
}
onMounted(load)
</script>

<style scoped>
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
</style>

