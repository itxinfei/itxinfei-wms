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
        <el-table-column label="上架任务" min-width="200">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.code">{{ row.code || '—' }}</span>
              <span class="wms-cell-sub" :title="receiptMap[String(row.receiptId)]">
                {{ receiptMap[String(row.receiptId)] || '未关联入库单' }}
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="货品" min-width="190">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.goodsName">{{ row.goodsName || '—' }}</span>
              <span class="wms-cell-sub" :title="`${row.goodsCode || ''} · ${row.batchNo || ''}`">
                {{ row.goodsCode || '—' }} · {{ row.batchNo || '无批次' }}
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="planNum" label="待上架" min-width="70" align="right" />
        <el-table-column prop="putNum" label="已上架" min-width="70" align="right" />
        <el-table-column label="库位" min-width="132">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main">{{ locationInfoMap[String(row.locationId)]?.code || '未分配' }}</span>
              <span class="wms-cell-sub">{{ locationInfoMap[String(row.locationId)]?.name || '' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="86">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="statusTagType(row.status)">{{ statusMap[row.status] || '未知' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="作业员" min-width="80" show-overflow-tooltip>
          <template #default="{ row }">{{ row.operatorName || '未分配' }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="130">
          <template #default="{ row }">
            <el-button v-if="row.status === 0 || row.status === 1" link type="primary" @click="openDistribute(row)">
              分配
            </el-button>
            <el-button v-if="row.status === 1" link type="success" @click="handleComplete(row)">完成</el-button>
            <el-button link type="info" @click="openDetail(row)">查看</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无上架任务" :image-size="80" />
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

    <el-drawer v-model="detail.visible" title="上架任务详情" size="560px">
      <div v-loading="detail.loading">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="任务号">{{ detail.row?.code || '—' }}</el-descriptions-item>
          <el-descriptions-item label="入库单号">{{ receiptMap[String(detail.row?.receiptId)] || '—' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusMap[detail.row?.status] || '未知' }}</el-descriptions-item>
          <el-descriptions-item label="作业员">{{ detail.row?.operatorName || '未分配' }}</el-descriptions-item>
          <el-descriptions-item label="货品">{{ detail.row?.goodsName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="批次">{{ detail.row?.batchNo || '—' }}</el-descriptions-item>
          <el-descriptions-item label="库位">{{ locationMap[String(detail.row?.locationId)] || '未分配' }}</el-descriptions-item>
          <el-descriptions-item label="待上架 / 已上架">{{ detail.row?.planNum ?? 0 }} / {{ detail.row?.putNum ?? 0 }}</el-descriptions-item>
        </el-descriptions>
        <div class="drawer-section-title">入库明细</div>
        <el-table :data="detail.lines" border size="small" max-height="420">
          <el-table-column prop="goodsCode" label="货品编码" width="120" show-overflow-tooltip />
          <el-table-column prop="goodsName" label="货品名称" min-width="140" show-overflow-tooltip />
          <el-table-column prop="planNum" label="计划" width="75" align="right" />
          <el-table-column prop="receivedNum" label="已收" width="75" align="right" />
          <el-table-column prop="batchNo" label="批次" width="140" show-overflow-tooltip />
          <template #empty><el-empty description="暂无入库明细" :image-size="60" /></template>
        </el-table>
      </div>
      <template #footer><el-button @click="detail.visible = false">关闭</el-button></template>
    </el-drawer>

    <el-dialog v-model="distribute.visible" title="分配库位" width="420px">
      <el-form label-width="80px">
        <el-form-item label="库位">
          <el-select v-model="distribute.locationId" filterable placeholder="请选择库位" class="w-full">
            <el-option
              v-for="item in locations"
              :key="item.id"
              :label="`${item.code} ${item.name || ''}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="distribute.visible = false">取消</el-button>
        <el-button type="primary" :loading="distribute.saving" @click="submitDistribute">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  completeGrounding,
  distributeGrounding,
  getGroundingPage
} from '@/module-storage-in/api/task-grounding'
import { getAllReceipts, getReceiptList } from '@/module-storage-in/api/receipt'
import { getAllLocationList } from '@/module-base/api/location'

defineOptions({ name: 'ListInTaskAdd' })

const statusOptions = [
  { label: '全部状态', value: '' },
  { label: '待分配', value: 0 },
  { label: '上架中', value: 1 },
  { label: '上架完成', value: 2 },
  { label: '已取消', value: 3 }
]

const statusMap: Record<number, string> = { 0: '待分配', 1: '上架中', 2: '上架完成', 3: '已取消' }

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
const locations = ref<any[]>([])

const locationMap = computed<Record<string, string>>(() => {
  const map: Record<string, string> = {}
  locations.value.forEach(item => (map[String(item.id)] = `${item.code} ${item.name || ''}`))
  return map
})

const locationInfoMap = computed<Record<string, { code: string; name: string }>>(() => {
  const map: Record<string, { code: string; name: string }> = {}
  locations.value.forEach(item => (map[String(item.id)] = { code: item.code, name: item.name || '' }))
  return map
})

const distribute = reactive({ visible: false, saving: false, locationId: '', taskId: 0 })
const detail = reactive<{ visible: boolean; loading: boolean; row: any | null; lines: any[] }>({
  visible: false,
  loading: false,
  row: null,
  lines: []
})

async function loadData() {
  loading.value = true
  try {
    const res: any = await getGroundingPage({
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
  distribute.locationId = row.locationId || ''
  distribute.visible = true
}

async function submitDistribute() {
  if (!distribute.locationId) {
    ElMessage.warning('请选择库位')
    return
  }
  distribute.saving = true
  try {
    await distributeGrounding({ id: distribute.taskId, locationId: distribute.locationId })
    ElMessage.success('已分配库位')
    distribute.visible = false
    loadData()
  } finally {
    distribute.saving = false
  }
}

async function handleComplete(row: any) {
  try {
    await ElMessageBox.confirm(`确认完成上架「${row.code}」？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await completeGrounding({ id: row.id })
  ElMessage.success('上架完成')
  loadData()
}

async function loadBaseData() {
  const [rc, loc] = (await Promise.all([getAllReceipts({}), getAllLocationList({})])) as any[]
  const map: Record<string, string> = {}
  ;(rc.data || []).forEach((item: any) => (map[String(item.id)] = item.code))
  receiptMap.value = map
  locations.value = loc.data || []
}

loadBaseData()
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

