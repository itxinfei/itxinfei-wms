<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="调拨单号" clearable class="filter-item" @keyup.enter="search" />
        <el-select v-model="query.sourceWarehouseId" placeholder="源仓" clearable filterable class="filter-md">
          <el-option v-for="item in warehouses" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="query.targetWarehouseId" placeholder="目标仓" clearable filterable class="filter-md">
          <el-option v-for="item in warehouses" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable class="filter-sm">
          <el-option label="待执行" :value="1" />
          <el-option label="已完成" :value="2" />
          <el-option label="已取消" :value="3" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="wms-toolbar-right">
          <el-button type="primary" @click="openCreate">新建调拨/移库</el-button>
        </div>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="序号" width="52" />
        <el-table-column prop="code" label="调拨单号" width="140" show-overflow-tooltip />
        <el-table-column label="调拨路径" min-width="240">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="`${row.sourceWarehouseName || ''} → ${row.targetWarehouseName || ''}`">
                {{ row.sourceWarehouseName || '—' }} → {{ row.targetWarehouseName || '—' }}
              </span>
              <span class="wms-cell-sub" :title="row.ownerName">{{ modeText(row) }} · 货主：{{ row.ownerName || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="明细 / 数量" width="105">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main">{{ row.itemNum || 0 }} 条</span>
              <span class="wms-cell-sub">{{ formatNum(row.totalQty) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="140">
          <template #default="{ row }">{{ formatTime(row.createTime) || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="170">
          <template #default="{ row }">
            <el-button link type="primary" @click="showDetail(row)">详情</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="execute(row)">执行</el-button>
            <el-button v-if="row.status === 1" link type="danger" @click="cancel(row)">取消</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="没有符合条件的单据" :image-size="80" /></template>
      </el-table>
      <div class="wms-pager">
        <el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
          :page-sizes="[10, 20, 50]" background layout="total, sizes, prev, pager, next"
          @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-dialog v-model="createVisible" title="新建调拨/移库单" width="min(960px, 94%)" destroy-on-close>
      <el-alert type="info" :closable="false" show-icon
        :title="createHint" />
      <div class="transfer-form">
        <div class="transfer-field">
          <span class="transfer-label">源仓</span>
          <el-select v-model="form.sourceWarehouseId" placeholder="选择调出仓库" filterable class="w-full"
            @change="onSourceScopeChange">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </div>
        <div class="transfer-field">
          <span class="transfer-label">目标仓</span>
          <el-select v-model="form.targetWarehouseId" placeholder="同仓移库可选本仓" filterable class="w-full"
            @change="onTargetWarehouseChange">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </div>
        <div class="transfer-field">
          <span class="transfer-label">货主</span>
          <el-select v-model="form.ownerId" placeholder="选择货主" filterable class="w-full"
            @change="onSourceScopeChange">
            <el-option v-for="item in owners" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </div>
        <div class="transfer-field transfer-field-wide">
          <span class="transfer-label">备注</span>
          <el-input v-model="form.remark" placeholder="调拨/移库原因、运输说明等" maxlength="255" />
        </div>
      </div>

      <div class="transfer-section">
        <div class="transfer-section-head">
          <span>调拨/移库明细</span>
          <el-button link type="primary" @click="addItem">添加明细</el-button>
        </div>
        <el-table :data="items" border size="small" row-key="uid">
          <el-table-column label="源库存" min-width="300">
            <template #default="{ row }">
              <el-select v-model="row.stockId" placeholder="选库存：货品 / 库位 / 批次 / 可用" filterable
                class="w-full" :loading="stockLoading" @change="onStockChange(row)">
                <el-option v-for="item in stocks" :key="item.id" :value="item.id" :label="stockLabel(item)" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="可用" width="80" align="right">
            <template #default="{ row }">{{ row.stock ? formatNum(row.stock.free) : '—' }}</template>
          </el-table-column>
          <el-table-column label="目标库位" width="210">
            <template #default="{ row }">
              <el-select v-model="row.targetLocationId" placeholder="选择调入库位" filterable class="w-full"
                :disabled="!form.targetWarehouseId">
                <el-option v-for="item in targetLocations" :key="item.id" :value="item.id"
                  :label="`${item.code} ${item.name || ''}`"
                  :disabled="!!row.stock && item.id === row.stock.locationId" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="转移数量" width="110">
            <template #default="{ row }">
              <el-input-number v-model="row.planNum" :min="0" :precision="3" :controls="false" class="w-full" />
            </template>
          </el-table-column>
          <el-table-column label="" width="50" align="center">
            <template #default="{ $index }">
              <el-button link type="danger" :disabled="items.length <= 1" @click="removeItem($index)">移除</el-button>
            </template>
          </el-table-column>
          <template #empty><el-empty description="至少选择一条源库存" :image-size="60" /></template>
        </el-table>
      </div>

      <template #footer>
        <div class="wms-form-footer">
          <el-button @click="createVisible = false">取消</el-button>
          <el-button type="primary" :loading="creating" @click="submitCreate">生成单据</el-button>
        </div>
      </template>
    </el-dialog>

    <el-drawer v-model="detail.visible" title="调拨/移库单详情" size="min(760px, 94%)" destroy-on-close>
      <div v-loading="detail.loading">
        <el-descriptions v-if="detail.header" :column="2" border size="small">
          <el-descriptions-item label="单据类型">{{ modeText(detail.header) }}</el-descriptions-item>
          <el-descriptions-item label="调拨单号">{{ detail.header.code }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusText(detail.header.status) }}</el-descriptions-item>
          <el-descriptions-item label="源仓">{{ detail.header.sourceWarehouseName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="目标仓">{{ detail.header.targetWarehouseName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="货主">{{ detail.header.ownerName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="明细 / 数量">
            {{ detail.header.itemNum || 0 }} 条 · {{ formatNum(detail.header.totalQty) }}
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatTime(detail.header.createTime) || '—' }}</el-descriptions-item>
          <el-descriptions-item label="完成时间">{{ formatTime(detail.header.completeTime) || '—' }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ detail.header.remark || '—' }}</el-descriptions-item>
        </el-descriptions>

        <div class="transfer-section-head">调拨/移库明细</div>
        <el-table :data="detail.items" border size="small" max-height="260">
          <el-table-column label="货品" min-width="190">
            <template #default="{ row }">
              <div class="wms-cell-stack">
                <span class="wms-cell-main" :title="row.goodsName">{{ row.goodsName || '—' }}</span>
                <span class="wms-cell-sub">{{ row.goodsCode || '—' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="批次 / 效期" width="120">
            <template #default="{ row }">
              <div class="wms-cell-stack">
                <span class="wms-cell-main" :title="row.batchNo">{{ row.batchNo || '无批次' }}</span>
                <span class="wms-cell-sub">{{ row.expireDate || '无效期' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="调出库位" width="110" show-overflow-tooltip>
            <template #default="{ row }">{{ row.sourceLocationCode || '—' }}</template>
          </el-table-column>
          <el-table-column label="调入库位" width="110" show-overflow-tooltip>
            <template #default="{ row }">{{ row.targetLocationCode || '—' }}</template>
          </el-table-column>
          <el-table-column prop="planNum" label="数量" width="80" align="right" />
          <template #empty><el-empty description="无调拨明细" :image-size="60" /></template>
        </el-table>

        <div class="transfer-section-head">库存流水</div>
        <el-table :data="detail.records" border size="small" max-height="240">
          <el-table-column label="方向" width="90">
            <template #default="{ row }">{{ recordWayText(row) }}</template>
          </el-table-column>
          <el-table-column prop="goodsName" label="货品" min-width="150" show-overflow-tooltip />
          <el-table-column prop="locationName" label="库位" width="110" show-overflow-tooltip />
          <el-table-column label="变动" width="85" align="right">
            <template #default="{ row }">{{ signed(row.alteration) }}</template>
          </el-table-column>
          <el-table-column label="结存" width="80" align="right">
            <template #default="{ row }">{{ formatNum(row.result) }}</template>
          </el-table-column>
          <el-table-column label="时间" width="130">
            <template #default="{ row }">{{ formatTime(row.createTime) || '—' }}</template>
          </el-table-column>
          <template #empty><el-empty description="执行后生成库存流水" :image-size="60" /></template>
        </el-table>
      </div>
      <template #footer>
        <div class="wms-form-footer">
          <el-button @click="detail.visible = false">关闭</el-button>
          <el-button v-if="detail.header?.status === 1" type="danger" plain @click="cancel(detail.header)">取消</el-button>
          <el-button v-if="detail.header?.status === 1" type="success" :loading="detail.executing"
            @click="execute(detail.header)">
            执行单据
          </el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'
import {
  cancelTransfer,
  completeTransfer,
  createTransfer,
  getTransferDetail,
  getTransferPage
} from '@/module-storage/api/transfer'
import { confirmDialog, promptDialog } from '@/utils/dialog'

defineOptions({ name: 'TransferList' })

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', sourceWarehouseId: '', targetWarehouseId: '', status: '' })

const createVisible = ref(false)
const creating = ref(false)
const form = reactive<any>({ sourceWarehouseId: '', targetWarehouseId: '', ownerId: '', remark: '' })
const items = ref<any[]>([])
const warehouses = ref<any[]>([])
const owners = ref<any[]>([])
const stocks = ref<any[]>([])
const targetLocations = ref<any[]>([])
const stockLoading = ref(false)
let rowSeq = 0

const isSameWarehouse = computed(
  () => !!form.sourceWarehouseId && form.sourceWarehouseId === form.targetWarehouseId
)
const createHint = computed(() =>
  isSameWarehouse.value
    ? '源仓与目标仓相同，按同仓移库处理；目标库位必须与源库位不同，货主不变。'
    : '调拨只转移库存所在仓库，货主不变；源仓扣减可用库存，目标仓库位同步增加库存。'
)

const detail = reactive<any>({
  visible: false,
  loading: false,
  executing: false,
  header: null,
  items: [],
  records: []
})

const statusText = (status: number) => ({ 1: '待执行', 2: '已完成', 3: '已取消' } as Record<number, string>)[status] || '—'
const statusType = (status: number) => status === 2 ? 'success' : status === 3 ? 'info' : 'warning'
const formatNum = (value: any) => {
  const num = Number(value || 0)
  if (!num) return '0'
  return num.toFixed(3).replace(/\.?0+$/, '')
}
const signed = (value: any) => {
  const num = Number(value || 0)
  return num > 0 ? `+${formatNum(num)}` : formatNum(num)
}
const formatTime = (value?: string) => (value || '').replace('T', ' ').slice(0, 16)

async function load() {
  loading.value = true
  try {
    const res: any = await getTransferPage({ current: page.current, size: page.size, ...query })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally {
    loading.value = false
  }
}
const search = () => { page.current = 1; load() }
const reset = () => {
  Object.assign(query, { like_code: '', sourceWarehouseId: '', targetWarehouseId: '', status: '' })
  search()
}

async function loadMasters() {
  const [w, o]: any = await Promise.all([
    request({ url: '/warehouse/list', method: 'get' }),
    request({ url: '/owner/list', method: 'get' })
  ])
  warehouses.value = w.data || []
  owners.value = o.data || []
}

async function loadStocks() {
  if (!form.sourceWarehouseId || !form.ownerId) {
    stocks.value = []
    return
  }
  stockLoading.value = true
  try {
    const res: any = await request({
      url: '/stock/list',
      method: 'get',
      params: { warehouseId: form.sourceWarehouseId, ownerId: form.ownerId, status: 1 }
    })
    stocks.value = (res.data || []).filter((item: any) => Number(item.free || 0) > 0)
  } finally {
    stockLoading.value = false
  }
}

async function loadTargetLocations() {
  if (!form.targetWarehouseId) {
    targetLocations.value = []
    return
  }
  const res: any = await request({
    url: '/location/list',
    method: 'get',
    params: { warehouseId: form.targetWarehouseId }
  })
  targetLocations.value = res.data || []
}

const stockLabel = (item: any) => {
  const batch = item.batchNo || '无批次'
  return `${item.goodsCode || ''} ${item.goodsName || ''}｜${item.locationCode || '—'}｜${batch}｜可用 ${formatNum(item.free)}`
}

function newItem() {
  return { uid: ++rowSeq, stockId: '', stock: null, targetLocationId: '', planNum: 1 }
}

async function openCreate() {
  createVisible.value = true
  Object.assign(form, { sourceWarehouseId: '', targetWarehouseId: '', ownerId: '', remark: '' })
  stocks.value = []
  targetLocations.value = []
  items.value = [newItem()]
  if (!warehouses.value.length || !owners.value.length) {
    await loadMasters()
  }
}

async function onSourceScopeChange() {
  items.value.forEach(row => { row.stockId = ''; row.stock = null; row.planNum = 1 })
  await loadStocks()
}

async function onTargetWarehouseChange() {
  items.value.forEach(row => { row.targetLocationId = '' })
  await loadTargetLocations()
}

function onStockChange(row: any) {
  row.stock = stocks.value.find((item: any) => item.id === row.stockId) || null
  if (row.stock && row.targetLocationId === row.stock.locationId) {
    row.targetLocationId = ''
  }
  row.planNum = row.stock ? Number(row.stock.free || 0) : 1
}

const modeText = (row: any) =>
  row?.sourceWarehouseId && row.sourceWarehouseId === row.targetWarehouseId ? '同仓移库' : '跨仓调拨'

const recordWayText = (row: any) => {
  const isMove = row?.type === 'MOVE'
  if (Number(row?.alteration || 0) < 0) return isMove ? '移出扣减' : '调出扣减'
  return isMove ? '移入增加' : '调入增加'
}

function addItem() {
  items.value.push(newItem())
}
function removeItem(index: number) {
  if (items.value.length <= 1) return
  items.value.splice(index, 1)
}

async function submitCreate() {
  if (!form.sourceWarehouseId || !form.targetWarehouseId || !form.ownerId) {
    ElMessage.warning('请先选择源仓、目标仓和货主')
    return
  }
  const stockIds = new Set<any>()
  for (const row of items.value) {
    if (!row.stockId || !row.targetLocationId) {
      ElMessage.warning('请选择源库存和目标库位')
      return
    }
    if (row.stock && row.targetLocationId === row.stock.locationId) {
      ElMessage.warning('目标库位不能与源库位相同')
      return
    }
    if (stockIds.has(row.stockId)) {
      ElMessage.warning('同一库存不能重复调拨')
      return
    }
    stockIds.add(row.stockId)
    if (Number(row.planNum || 0) <= 0) {
      ElMessage.warning('转移数量必须大于 0')
      return
    }
    if (row.stock && Number(row.planNum || 0) > Number(row.stock.free || 0)) {
      ElMessage.warning(`转移数量超过可用库存：${row.stock.goodsName}`)
      return
    }
  }
  creating.value = true
  try {
    const res: any = await createTransfer({
      sourceWarehouseId: form.sourceWarehouseId,
      targetWarehouseId: form.targetWarehouseId,
      ownerId: form.ownerId,
      remark: form.remark,
      items: items.value.map(row => ({
        stockId: row.stockId,
        targetLocationId: row.targetLocationId,
        planNum: row.planNum
      }))
    })
    ElMessage.success(`已生成单据 ${res.data?.code || ''}`)
    createVisible.value = false
    await load()
    if (res.data?.id) {
      await showDetail(res.data)
    }
  } finally {
    creating.value = false
  }
}

async function showDetail(row: any) {
  detail.visible = true
  detail.loading = true
  try {
    const res: any = await getTransferDetail(row.id)
    detail.header = res.data?.header || null
    detail.items = res.data?.items || []
    detail.records = res.data?.records || []
  } finally {
    detail.loading = false
  }
}

async function execute(row: any) {
  const mode = modeText(row)
  if (!(await confirmDialog(`执行「${row.code}」将扣减源库位库存并增加到目标库位，确认？`, `执行${mode}`))) {
    return
  }
  detail.executing = true
  try {
    await completeTransfer(row.id)
    ElMessage.success(`${mode}已完成，库存已转移`)
    await load()
    if (detail.visible && detail.header?.id === row.id) {
      await showDetail(row)
    }
  } finally {
    detail.executing = false
  }
}

async function cancel(row: any) {
  const reason = await promptDialog('请填写取消原因', '取消单据', { inputValue: '单据取消' })
  if (reason === null) return
  await cancelTransfer(row.id, reason)
  ElMessage.success('单据已取消')
  if (detail.visible) detail.visible = false
  await load()
}

onMounted(async () => {
  await loadMasters()
  await load()
})
</script>

<style scoped>
.transfer-form {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-3);
  margin: var(--space-3) 0;
}

.transfer-field {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}

.transfer-field-wide {
  grid-column: 1 / -1;
}

.transfer-label {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.transfer-section {
  margin-top: var(--space-3);
}

.transfer-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: var(--space-3) 0 var(--space-2);
  font-weight: 600;
  color: var(--wms-text);
}
</style>
