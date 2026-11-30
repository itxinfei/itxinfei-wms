<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="任务号" clearable class="filter-item" @keyup.enter="search" />
        <el-input v-model="query.like_checkCode" placeholder="盘点单号" clearable class="filter-item" @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="任务状态" clearable class="filter-item">
          <el-option label="全部状态" value="" />
          <el-option label="待盘点" :value="0" /><el-option label="盘点中" :value="1" /><el-option label="已完成" :value="2" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>
    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column label="盘点任务" min-width="210">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.code">{{ row.code || '—' }}</span>
              <span class="wms-cell-sub" :title="`${row.checkCode || '—'}，${row.checkNum === 2 ? '复盘' : '初盘'}`">
                {{ row.checkCode || '—' }}，{{ row.checkNum === 2 ? '复盘' : '初盘' }}
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="仓库 / 库区" min-width="180">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.warehouseName">{{ row.warehouseName || '—' }}</span>
              <span class="wms-cell-sub" :title="row.areaName">{{ row.areaName || '未指定库区' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="stockTotal" label="库存" min-width="64" align="right" />
        <el-table-column prop="checkTotal" label="已盘" min-width="64" align="right" />
        <el-table-column prop="differenceNum" label="差异" min-width="64" align="right">
          <template #default="{ row }"><span :class="diffClass(row)">{{ diffText(row) }}</span></template>
        </el-table-column>
        <el-table-column prop="personName" label="盘点员" min-width="75" show-overflow-tooltip>
          <template #default="{ row }">{{ row.personName || (row.status === 2 ? '—' : '未分派') }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" min-width="92" align="center">
          <template #default="{ row }"><el-tag size="small" effect="plain" :type="['info','warning','success'][row.status]">{{ ['待盘点','盘点中','已完成'][row.status] || '未知' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" min-width="160">
          <template #default="{ row }">
            <el-button v-if="row.status !== 2" link type="primary" @click="distribute(row)">分派</el-button>
            <el-button v-if="row.status !== 2" link type="primary" @click="openEntry(row)">录入实盘</el-button>
            <el-button v-if="row.status === 2 && row.checkNum === 1 && row.differenceNum > 0" link type="warning" @click="doubleCheck(row)">生成复盘</el-button>
            <el-button v-if="row.status === 2 && row.checkNum === 2" link type="danger" @click="createLoss(row)">生成损益</el-button>
            <el-button link type="info" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
        :page-sizes="[10,20,50]" background layout="total, sizes, prev, pager, next" @current-change="load" @size-change="search" /></div>
    </div>

    <el-drawer v-model="detail.visible" title="盘点任务详情" size="620px">
      <div v-loading="detail.loading">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="任务号">{{ detail.row?.code || '—' }}</el-descriptions-item>
          <el-descriptions-item label="盘点单号">{{ detail.row?.checkCode || '—' }}</el-descriptions-item>
          <el-descriptions-item label="轮次">{{ detail.row?.checkNum === 2 ? '复盘' : '初盘' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ ['待盘点', '盘点中', '已完成'][detail.row?.status] || '未知' }}</el-descriptions-item>
          <el-descriptions-item label="仓库">{{ detail.row?.warehouseName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="库区">{{ detail.row?.areaName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="盘点员">{{ detail.row?.personName || '未分派' }}</el-descriptions-item>
          <el-descriptions-item label="库存 / 已盘 / 差异">{{ taskProgress(detail.row) }}</el-descriptions-item>
        </el-descriptions>
        <div class="drawer-section-title">盘点明细</div>
        <el-table :data="detail.lines" border size="small" max-height="420">
          <el-table-column prop="goodsCode" label="货品编码" width="120" show-overflow-tooltip />
          <el-table-column prop="goodsName" label="货品名称" min-width="130" show-overflow-tooltip />
          <el-table-column prop="locationName" label="库位" width="100" show-overflow-tooltip />
          <el-table-column prop="batchNo" label="批次" width="120" show-overflow-tooltip />
          <el-table-column v-if="!blindActive(detail.row)" prop="stockNum" label="库存" width="70" align="right" />
          <el-table-column prop="checkNum" label="实盘" width="70" align="right" />
          <el-table-column v-if="!blindActive(detail.row)" label="差异" width="70" align="right">
            <template #default="{ row }">{{ diff(row) }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="100" show-overflow-tooltip />
          <template #empty><el-empty description="暂无盘点明细" :image-size="60" /></template>
        </el-table>
      </div>
      <template #footer><el-button @click="detail.visible = false">关闭</el-button></template>
    </el-drawer>

    <el-dialog v-model="entryVisible" title="录入实盘数量" width="960px">
      <el-alert v-if="blindActive(currentTask)" title="盲盘模式：提交前不显示账面数量，请逐行填写实盘数量；差异超过 5% 时必须在差异说明里写原因" type="warning" :closable="false" class="blind-tip" />
      <el-table :data="entryRows" border size="small" max-height="440">
        <el-table-column prop="locationCode" label="库位" width="90" />
        <el-table-column prop="goodsCode" label="货品编码" width="104" />
        <el-table-column prop="goodsName" label="货品名称" min-width="120" />
        <el-table-column prop="batchNo" label="批次" width="90" />
        <el-table-column v-if="!blindActive(currentTask)" prop="stockNum" label="账面" width="72" align="right" />
        <el-table-column label="实盘" width="108">
          <template #default="{ row }"><el-input-number v-model="row.checkNum" :min="0" :precision="3" :controls="false" class="w-full" /></template>
        </el-table-column>
        <el-table-column v-if="!blindActive(currentTask)" label="差异" width="64" align="right">
          <template #default="{ row }">{{ diff(row) }}</template>
        </el-table-column>
        <el-table-column label="差异说明" width="140">
          <template #default="{ row }"><el-input v-model="row.diffReason" placeholder="超 5% 必填" /></template>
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
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'
import { promptDialog } from '@/utils/dialog'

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
const detail = reactive<{ visible: boolean; loading: boolean; row: any | null; lines: any[] }>({
  visible: false,
  loading: false,
  row: null,
  lines: []
})

const diff = (row: any) => Number((Number(row.checkNum || 0) - Number(row.stockNum || 0)).toFixed(3))
const blindActive = (row: any) => Boolean(row?.blind) && Number(row?.status) !== 2
const taskProgress = (row: any) => {
  const base = `${row?.stockTotal ?? 0} 行 / 已盘 ${row?.checkTotal ?? 0}`
  return blindActive(row) ? `${base} / 差异 盲盘` : `${base} / 差异 ${row?.differenceNum ?? 0}`
}
/** 后端差异值为绝对值，按 实盘-账面 方向补正负号 */
const diffValue = (row: any) => {
  const magnitude = Math.abs(Number(row.differenceNum || 0))
  if (!magnitude) return 0
  return Number(row.checkTotal || 0) - Number(row.stockTotal || 0) < 0 ? -magnitude : magnitude
}
const diffText = (row: any) => {
  if (blindActive(row) || Number(row.status) === 0) return '—'
  const value = diffValue(row)
  return value > 0 ? `+${value}` : String(value)
}
const diffClass = (row: any) => ({
  'diff-profit': !blindActive(row) && diffValue(row) > 0,
  'diff-loss': !blindActive(row) && diffValue(row) < 0
})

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
  const value = await promptDialog('请填写盘点员', '分派盘点任务', { inputValue: row.personName || '' })
  if (value === null) {
    return
  }
  await request({ url: '/checkTask/distribute', method: 'put', data: { id: row.id, personName: value } })
  ElMessage.success('已分派')
  load()
}
async function openDetail(row: any) {
  detail.row = row
  detail.lines = []
  detail.visible = true
  detail.loading = true
  try {
    const res: any = await request({ url: '/checkList/list', method: 'get', params: { taskId: row.id } })
    detail.lines = res.data || []
  } finally {
    detail.loading = false
  }
}
async function openEntry(row: any) {
  currentTask.value = row
  const res: any = await request({ url: '/checkList/list', method: 'get', params: { taskId: row.id } })
  const hideBook = blindActive(row)
  entryRows.value = (res.data || []).map((i: any) => ({
    ...i,
    checkNum: hideBook ? null : (i.checkNum ?? i.stockNum ?? 0)
  }))
  entryVisible.value = true
}
async function saveEntry() {
  if (blindActive(currentTask.value)
    && entryRows.value.some(row => row.checkNum === null || row.checkNum === '' || Number.isNaN(Number(row.checkNum)))) {
    ElMessage.error('盲盘模式下必须逐行填写实盘数量')
    return
  }
  entrySaving.value = true
  try {
    for (const row of entryRows.value) {
      await request({ url: '/checkList', method: 'put', data: { id: row.id, checkNum: row.checkNum, diffReason: row.diffReason, remark: row.remark } })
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
.filter-item { width: 160px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.diff-profit { color: var(--wms-success-strong); font-weight: 600; }
.diff-loss { color: var(--wms-danger-strong); font-weight: 600; }
.drawer-section-title {
  margin: 16px 0 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--wms-text-secondary);
}
.blind-tip { margin-bottom: var(--space-3); }
</style>

