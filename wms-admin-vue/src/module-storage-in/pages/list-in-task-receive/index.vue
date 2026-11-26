<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="任务号" clearable class="filter-item" @keyup.enter="handleSearch" />
        <el-select v-model="query.status" placeholder="状态" clearable class="filter-item">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small" row-key="id">
        <el-table-column label="收货任务" min-width="210">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.code">{{ row.code || '—' }}</span>
              <span class="wms-cell-sub" :title="receiptMap[String(row.receiptId)]">
                {{ receiptMap[String(row.receiptId)] || '未关联入库单' }}
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="planNum" label="计划" min-width="80" align="right" />
        <el-table-column prop="receivedNum" label="实收" min-width="80" align="right" />
        <el-table-column label="状态" min-width="86">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="statusTagType(row.status)">{{ statusMap[row.status] || '未知' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="作业员" min-width="80" show-overflow-tooltip>
          <template #default="{ row }">{{ row.operatorName || '未分派' }}</template>
        </el-table-column>
        <el-table-column label="作业时间" min-width="170">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main">{{ row.startTime ? fmtTime(row.startTime) : (row.endTime ? fmtTime(row.endTime) : '未开始') }}</span>
              <span class="wms-cell-sub">{{ row.endTime ? (row.startTime ? `至 ${fmtTime(row.endTime)}` : '完成') : (row.startTime ? '进行中' : '') }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="150">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="primary" @click="openDistribute(row)">分派</el-button>
            <el-button v-if="row.status === 1" link type="primary" @click="openReceive(row)">收货</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="handleComplete(row)">完成</el-button>
            <el-button link type="info" @click="openDetail(row)">查看</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无收货任务" :image-size="80" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="page.current"
          v-model:page-size="page.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          background
          layout="total, sizes, prev, pager, next"
          @current-change="loadData"
          @size-change="handleSearch"
        />
      </div>
    </div>

    <el-drawer v-model="detail.visible" title="收货任务详情" size="560px">
      <div v-loading="detail.loading">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="任务号">{{ detail.row?.code || '—' }}</el-descriptions-item>
          <el-descriptions-item label="入库单号">{{ receiptMap[String(detail.row?.receiptId)] || '—' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusMap[detail.row?.status] || '未知' }}</el-descriptions-item>
          <el-descriptions-item label="作业员">{{ detail.row?.operatorName || '未分派' }}</el-descriptions-item>
          <el-descriptions-item label="计划数量">{{ detail.row?.planNum ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="实收数量">{{ detail.row?.receivedNum ?? 0 }}</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ fmtTime(detail.row?.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ fmtTime(detail.row?.endTime) }}</el-descriptions-item>
        </el-descriptions>
        <div class="drawer-section-title">收货明细</div>
        <el-table :data="detail.lines" border size="small" max-height="420">
          <el-table-column prop="goodsCode" label="货品编码" width="120" show-overflow-tooltip />
          <el-table-column prop="goodsName" label="货品名称" min-width="140" show-overflow-tooltip />
          <el-table-column prop="planNum" label="计划" width="75" align="right" />
          <el-table-column prop="receivedNum" label="已收" width="75" align="right" />
          <el-table-column prop="batchNo" label="批次" width="140" show-overflow-tooltip />
          <template #empty><el-empty description="暂无收货明细" :image-size="60" /></template>
        </el-table>
      </div>
      <template #footer><el-button @click="detail.visible = false">关闭</el-button></template>
    </el-drawer>

    <el-dialog v-model="distribute.visible" title="分派收货任务" width="420px">
      <el-form label-width="80px">
        <el-form-item label="作业员">
          <el-input v-model="distribute.operatorName" placeholder="请输入作业员姓名" maxlength="50" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="distribute.visible = false">取消</el-button>
        <el-button type="primary" :loading="distribute.saving" @click="submitDistribute">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="receive.visible" title="录入收货数量" width="720px">
      <el-table :data="receive.lines" border size="small">
        <el-table-column prop="goodsCode" label="货品编码" width="110" />
        <el-table-column prop="goodsName" label="货品名称" min-width="140" />
        <el-table-column prop="planNum" label="计划" width="70" align="right" />
        <el-table-column prop="receivedNum" label="已收" width="70" align="right" />
        <el-table-column label="本次收货" width="130">
          <template #default="{ row }">
            <el-input-number v-model="row.num" :min="0" :max="row.planNum - row.receivedNum" :controls="false" class="w-full" />
          </template>
        </el-table-column>
        <el-table-column label="批次号" width="150">
          <template #default="{ row }">
            <el-input v-model="row.batchNo" maxlength="50" />
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="receive.visible = false">取消</el-button>
        <el-button type="primary" :loading="receive.saving" @click="submitReceive">提交收货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  completeReceiving,
  distributeReceiving,
  getReceivingPage,
  receiveGoods
} from '@/module-storage-in/api/task-receive-v3'
import { getReceiptList, getAllReceipts } from '@/module-storage-in/api/receipt'

defineOptions({ name: 'ListInTaskReceive' })

const statusOptions = [
  { label: '全部状态', value: '' },
  { label: '待分配', value: 0 },
  { label: '收货中', value: 1 },
  { label: '收货完成', value: 2 },
  { label: '已取消', value: 3 }
]

const statusMap: Record<number, string> = { 0: '待分配', 1: '收货中', 2: '收货完成', 3: '已取消' }

function statusTagType(status: number) {
  if (status === 0) return 'info'
  if (status === 1) return 'warning'
  if (status === 3) return 'danger'
  return 'success'
}

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<Record<string, any>>({ like_code: '', status: '' })
const receiptMap = ref<Record<string, string>>({})
const detail = reactive<{ visible: boolean; loading: boolean; row: any | null; lines: any[] }>({
  visible: false,
  loading: false,
  row: null,
  lines: []
})

function fmtTime(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '—'
}

const distribute = reactive({ visible: false, saving: false, operatorName: '', taskId: 0 })
const receive = reactive<{ visible: boolean; saving: boolean; taskId: number; lines: any[] }>({
  visible: false,
  saving: false,
  taskId: 0,
  lines: []
})

async function loadData() {
  loading.value = true
  try {
    const res: any = await getReceivingPage({
      current: page.current,
      size: page.size,
      like_code: query.like_code || undefined,
      status: query.status === '' ? undefined : query.status
    })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.current = 1
  loadData()
}

function handleReset() {
  query.like_code = ''
  query.status = ''
  handleSearch()
}

function openDetail(row: any) {
  detail.row = row
  detail.lines = []
  detail.visible = true
  detail.loading = true
  getReceiptList(row.receiptId)
    .then((res: any) => {
      detail.lines = res.data || []
    })
    .finally(() => {
      detail.loading = false
    })
}

function openDistribute(row: any) {
  distribute.taskId = row.id
  distribute.operatorName = ''
  distribute.visible = true
}

async function submitDistribute() {
  if (!distribute.operatorName) {
    ElMessage.warning('请输入作业员')
    return
  }
  distribute.saving = true
  try {
    await distributeReceiving({ id: distribute.taskId, operatorName: distribute.operatorName })
    ElMessage.success('已分派')
    distribute.visible = false
    loadData()
  } finally {
    distribute.saving = false
  }
}

async function openReceive(row: any) {
  const res: any = await getReceiptList(row.receiptId)
  receive.taskId = row.id
  receive.lines = (res.data || []).map((item: any) => ({
    ...item,
    num: Math.max((item.planNum || 0) - (item.receivedNum || 0), 0),
    batchNo: item.batchNo || ''
  }))
  receive.visible = true
}

async function submitReceive() {
  const lines = receive.lines.filter(item => (item.num || 0) > 0)
  if (!lines.length) {
    ElMessage.warning('请填写本次收货数量')
    return
  }
  receive.saving = true
  try {
    for (const line of lines) {
      await receiveGoods({
        receivingId: receive.taskId,
        listId: line.id,
        num: line.num,
        batchNo: line.batchNo
      })
    }
    ElMessage.success('收货已提交')
    receive.visible = false
    loadData()
  } finally {
    receive.saving = false
  }
}

async function handleComplete(row: any) {
  try {
    await ElMessageBox.confirm(`确认收货完成？完成后生成上架任务。`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await completeReceiving(row.id)
  ElMessage.success('收货完成')
  loadData()
}

async function loadReceiptCodes() {
  const res: any = await getAllReceipts({})
  const map: Record<string, string> = {}
  ;(res.data || []).forEach((item: any) => (map[String(item.id)] = item.code))
  receiptMap.value = map
}

loadReceiptCodes()
loadData()
</script>

<style scoped>
.filter-item {
  width: 160px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.w-full {
  width: 100%;
}

.drawer-section-title {
  margin: 16px 0 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--wms-text-secondary);
}
</style>

