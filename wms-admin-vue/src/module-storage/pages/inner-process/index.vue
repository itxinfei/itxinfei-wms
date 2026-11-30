<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="加工单号" clearable class="filter-item" @keyup.enter="search" />
        <el-select v-model="query.type" placeholder="业务类型" clearable class="filter-md">
          <el-option label="加工" :value="1" />
          <el-option label="拆分" :value="2" />
          <el-option label="合并" :value="3" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable class="filter-md">
          <el-option label="待执行" :value="1" />
          <el-option label="已完成" :value="2" />
          <el-option label="已取消" :value="3" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="wms-toolbar-right">
          <el-button type="primary" @click="openCreate">新建加工单</el-button>
        </div>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="序号" width="52" />
        <el-table-column prop="code" label="加工单号" width="145" show-overflow-tooltip />
        <el-table-column label="类型" width="76" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="row.type === 2 ? 'warning' : row.type === 3 ? 'info' : 'success'">
              {{ typeText(row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="仓库 / 货主" min-width="180">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.warehouseName">{{ row.warehouseName || '—' }}</span>
              <span class="wms-cell-sub" :title="row.ownerName">{{ row.ownerName || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="投料 / 产出" width="150">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main">投 {{ row.sourceNum }} 条 · {{ formatNum(row.sourceQty) }}</span>
              <span class="wms-cell-sub">产 {{ row.targetNum }} 条 · {{ formatNum(row.targetQty) }}</span>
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
        <template #empty><el-empty description="没有符合条件的加工单" :image-size="80" /></template>
      </el-table>
      <div class="wms-pager">
        <el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
          :page-sizes="[10, 20, 50]" background layout="total, sizes, prev, pager, next"
          @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-dialog v-model="createVisible" title="新建库内加工单" width="min(960px, 94%)" destroy-on-close>
      <el-alert type="info" :closable="false" show-icon :title="typeHint" />
      <div class="process-form">
        <div class="process-field">
          <span class="process-label">业务类型</span>
          <el-select v-model="form.type" class="w-full" @change="onTypeChange">
            <el-option label="加工" :value="1" />
            <el-option label="拆分" :value="2" />
            <el-option label="合并" :value="3" />
          </el-select>
        </div>
        <div class="process-field">
          <span class="process-label">仓库</span>
          <el-select v-model="form.warehouseId" placeholder="选择仓库" filterable class="w-full" @change="onScopeChange">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </div>
        <div class="process-field">
          <span class="process-label">货主</span>
          <el-select v-model="form.ownerId" placeholder="选择货主" filterable class="w-full" @change="onScopeChange">
            <el-option v-for="item in owners" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </div>
        <div class="process-field process-field-wide">
          <span class="process-label">备注</span>
          <el-input v-model="form.remark" placeholder="加工要求、损耗说明等" maxlength="255" />
        </div>
      </div>

      <div class="process-section">
        <div class="process-section-head">
          <span>投料明细</span>
          <el-button link type="primary" :disabled="form.type === 2 && sources.length >= 1" @click="addSource">添加投料</el-button>
        </div>
        <el-table :data="sources" border size="small" row-key="uid">
          <el-table-column label="投料库存" min-width="360">
            <template #default="{ row }">
              <el-select v-model="row.stockId" placeholder="选库存：货品 / 库位 / 批次 / 可用" filterable class="w-full"
                :loading="stockLoading" @change="onStockChange(row)">
                <el-option v-for="item in stocks" :key="item.id" :value="item.id" :label="stockLabel(item)" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="可用" width="90" align="right">
            <template #default="{ row }">{{ row.stock ? formatNum(row.stock.free) : '—' }}</template>
          </el-table-column>
          <el-table-column label="投料数量" width="130">
            <template #default="{ row }">
              <el-input-number v-model="row.planNum" :min="0" :precision="3" :controls="false" class="w-full" />
            </template>
          </el-table-column>
          <el-table-column label="" width="54" align="center">
            <template #default="{ $index }">
              <el-button link type="danger" :disabled="sources.length <= 1" @click="removeSource($index)">移除</el-button>
            </template>
          </el-table-column>
          <template #empty><el-empty description="至少选择一条投料库存" :image-size="60" /></template>
        </el-table>
      </div>

      <div class="process-section">
        <div class="process-section-head">
          <span>产出明细</span>
          <el-button link type="primary" :disabled="form.type !== 2 && targets.length >= 1" @click="addTarget">添加产出</el-button>
        </div>
        <el-table :data="targets" border size="small" row-key="uid">
          <el-table-column label="产出库位" width="160">
            <template #default="{ row }">
              <el-select v-model="row.locationId" placeholder="选择库位" filterable class="w-full">
                <el-option v-for="item in locations" :key="item.id" :value="item.id"
                  :label="`${item.code} ${item.name || ''}`" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="产出货品" min-width="175">
            <template #default="{ row }">
              <el-select v-model="row.goodsId" placeholder="选择货品" filterable class="w-full">
                <el-option v-for="item in goods" :key="item.id" :value="item.id"
                  :label="`${item.code} ${item.name || ''}`" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="批次" width="90">
            <template #default="{ row }">
              <el-input v-model="row.batchNo" placeholder="可空" maxlength="50" />
            </template>
          </el-table-column>
          <el-table-column label="产出数量" width="80">
            <template #default="{ row }">
              <el-input-number v-model="row.planNum" :min="0" :precision="3" :controls="false" class="w-full" />
            </template>
          </el-table-column>
          <el-table-column label="生产日期" width="105">
            <template #default="{ row }">
              <el-date-picker v-model="row.produceDate" type="date" value-format="YYYY-MM-DD" placeholder="可空" class="w-full" />
            </template>
          </el-table-column>
          <el-table-column label="效期" width="105">
            <template #default="{ row }">
              <el-date-picker v-model="row.expireDate" type="date" value-format="YYYY-MM-DD" placeholder="可空" class="w-full" />
            </template>
          </el-table-column>
          <el-table-column label="" width="50" align="center">
            <template #default="{ $index }">
              <el-button link type="danger"
                :disabled="form.type === 2 ? targets.length <= 2 : targets.length <= 1"
                @click="removeTarget($index)">移除</el-button>
            </template>
          </el-table-column>
          <template #empty><el-empty description="至少配置一条产出" :image-size="60" /></template>
        </el-table>
      </div>

      <template #footer>
        <div class="wms-form-footer">
          <el-button @click="createVisible = false">取消</el-button>
          <el-button type="primary" :loading="creating" @click="submitCreate">生成加工单</el-button>
        </div>
      </template>
    </el-dialog>

    <el-drawer v-model="detail.visible" title="库内加工单详情" size="min(760px, 94%)" destroy-on-close>
      <div v-loading="detail.loading">
        <el-descriptions v-if="detail.header" :column="2" border size="small">
          <el-descriptions-item label="加工单号">{{ detail.header.code }}</el-descriptions-item>
          <el-descriptions-item label="业务类型">{{ typeText(detail.header.type) }}</el-descriptions-item>
          <el-descriptions-item label="仓库">{{ detail.header.warehouseName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="货主">{{ detail.header.ownerName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusText(detail.header.status) }}</el-descriptions-item>
          <el-descriptions-item label="投料 / 产出">
            {{ detail.header.sourceNum }} 条 · {{ formatNum(detail.header.sourceQty) }}
            →
            {{ detail.header.targetNum }} 条 · {{ formatNum(detail.header.targetQty) }}
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatTime(detail.header.createTime) || '—' }}</el-descriptions-item>
          <el-descriptions-item label="完成时间">{{ formatTime(detail.header.completeTime) || '—' }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ detail.header.remark || '—' }}</el-descriptions-item>
        </el-descriptions>

        <div class="process-section-head">投料明细</div>
        <el-table :data="detail.sources" border size="small" max-height="220">
          <el-table-column prop="goodsCode" label="货品编码" width="120" show-overflow-tooltip />
          <el-table-column prop="goodsName" label="货品名称" min-width="150" show-overflow-tooltip />
          <el-table-column prop="locationCode" label="库位" width="110" show-overflow-tooltip />
          <el-table-column prop="batchNo" label="批次" width="110" show-overflow-tooltip />
          <el-table-column prop="planNum" label="投料" width="86" align="right" />
          <template #empty><el-empty description="无投料明细" :image-size="60" /></template>
        </el-table>

        <div class="process-section-head">产出明细</div>
        <el-table :data="detail.targets" border size="small" max-height="220">
          <el-table-column prop="goodsCode" label="货品编码" width="120" show-overflow-tooltip />
          <el-table-column prop="goodsName" label="货品名称" min-width="150" show-overflow-tooltip />
          <el-table-column prop="locationCode" label="库位" width="110" show-overflow-tooltip />
          <el-table-column prop="batchNo" label="批次" width="100" show-overflow-tooltip />
          <el-table-column label="效期" width="100">
            <template #default="{ row }">{{ row.expireDate || '—' }}</template>
          </el-table-column>
          <el-table-column prop="planNum" label="产出" width="86" align="right" />
          <template #empty><el-empty description="无产出明细" :image-size="60" /></template>
        </el-table>

        <div class="process-section-head">库存流水</div>
        <el-table :data="detail.records" border size="small" max-height="240">
          <el-table-column label="方向" width="90">
            <template #default="{ row }">{{ row.way === 'PROCESS_SOURCE' ? '投料扣减' : '产出入库' }}</template>
          </el-table-column>
          <el-table-column prop="goodsName" label="货品" min-width="150" show-overflow-tooltip />
          <el-table-column label="变动" width="90" align="right">
            <template #default="{ row }">{{ signed(row.alteration) }}</template>
          </el-table-column>
          <el-table-column label="结存" width="90" align="right">
            <template #default="{ row }">{{ formatNum(row.result) }}</template>
          </el-table-column>
          <el-table-column label="时间" width="140">
            <template #default="{ row }">{{ formatTime(row.createTime) || '—' }}</template>
          </el-table-column>
          <template #empty><el-empty description="执行后生成库存流水" :image-size="60" /></template>
        </el-table>
      </div>
      <template #footer>
        <div class="wms-form-footer">
          <el-button @click="detail.visible = false">关闭</el-button>
          <el-button v-if="detail.header?.status === 1" type="danger" plain @click="cancel(detail.header)">取消</el-button>
          <el-button v-if="detail.header?.status === 1" type="success" :loading="detail.executing" @click="execute(detail.header)">
            执行加工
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
  cancelProcess,
  completeProcess,
  createProcess,
  getProcessDetail,
  getProcessPage
} from '@/module-storage/api/inner-process'
import { confirmDialog, promptDialog } from '@/utils/dialog'

defineOptions({ name: 'InnerProcessList' })

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', type: '', status: '' })

const createVisible = ref(false)
const creating = ref(false)
const form = reactive<any>({ type: 1, warehouseId: '', ownerId: '', remark: '' })
const sources = ref<any[]>([])
const targets = ref<any[]>([])
const warehouses = ref<any[]>([])
const owners = ref<any[]>([])
const locations = ref<any[]>([])
const goods = ref<any[]>([])
const stocks = ref<any[]>([])
const stockLoading = ref(false)
let rowSeq = 0

const detail = reactive<any>({
  visible: false,
  loading: false,
  executing: false,
  header: null,
  sources: [],
  targets: [],
  records: []
})

const typeHint = computed(() => {
  if (form.type === 2) return '拆分：一条投料库存拆成至少两条产出，可产出不同货品或批次。'
  if (form.type === 3) return '合并：多条投料库存合成一条产出，投料必须同一仓库、同一货主。'
  return '加工：多种投料转成一条产出，投料会从可用库存直接扣减。'
})

const typeText = (type: number) => ({ 1: '加工', 2: '拆分', 3: '合并' } as Record<number, string>)[type] || '—'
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
    const res: any = await getProcessPage({ current: page.current, size: page.size, ...query })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally {
    loading.value = false
  }
}
const search = () => { page.current = 1; load() }
const reset = () => { Object.assign(query, { like_code: '', type: '', status: '' }); search() }

async function loadMasters() {
  const [w, o, g]: any = await Promise.all([
    request({ url: '/warehouse/list', method: 'get' }),
    request({ url: '/owner/list', method: 'get' }),
    request({ url: '/goods/list', method: 'get' })
  ])
  warehouses.value = w.data || []
  owners.value = o.data || []
  goods.value = g.data || []
}

async function loadLocations() {
  if (!form.warehouseId) {
    locations.value = []
    return
  }
  const res: any = await request({ url: '/location/list', method: 'get', params: { warehouseId: form.warehouseId } })
  locations.value = res.data || []
}

async function loadStocks() {
  if (!form.warehouseId || !form.ownerId) {
    stocks.value = []
    return
  }
  stockLoading.value = true
  try {
    const res: any = await request({
      url: '/stock/list',
      method: 'get',
      params: { warehouseId: form.warehouseId, ownerId: form.ownerId, status: 1 }
    })
    stocks.value = (res.data || []).filter((item: any) => Number(item.free || 0) > 0)
  } finally {
    stockLoading.value = false
  }
}

const stockLabel = (item: any) => {
  const batch = item.batchNo || '无批次'
  return `${item.goodsCode || ''} ${item.goodsName || ''}｜${item.locationCode || '—'}｜${batch}｜可用 ${formatNum(item.free)}`
}

function newSource() {
  return { uid: ++rowSeq, stockId: '', stock: null, planNum: 1 }
}
function newTarget() {
  return { uid: ++rowSeq, locationId: '', goodsId: '', batchNo: '', produceDate: '', expireDate: '', planNum: 1 }
}

function resetCreateRows() {
  if (form.type === 2) {
    sources.value = [newSource()]
    targets.value = [newTarget(), newTarget()]
  } else {
    sources.value = [newSource()]
    targets.value = [newTarget()]
  }
}

async function openCreate() {
  createVisible.value = true
  Object.assign(form, { type: 1, warehouseId: '', ownerId: '', remark: '' })
  stocks.value = []
  locations.value = []
  resetCreateRows()
  if (!warehouses.value.length) {
    await loadMasters()
  }
}

function onTypeChange() {
  resetCreateRows()
}

async function onScopeChange() {
  sources.value.forEach(row => { row.stockId = ''; row.stock = null })
  targets.value.forEach(row => { row.locationId = '' })
  await Promise.all([loadLocations(), loadStocks()])
}

function onStockChange(row: any) {
  row.stock = stocks.value.find((item: any) => item.id === row.stockId) || null
  if (row.stock?.batchNo && targets.value[0] && !targets.value[0].batchNo) {
    targets.value[0].batchNo = row.stock.batchNo
  }
}

function addSource() {
  if (form.type === 2) return
  sources.value.push(newSource())
}
function removeSource(index: number) {
  if (sources.value.length <= 1) return
  sources.value.splice(index, 1)
}
function addTarget() {
  if (form.type !== 2) return
  targets.value.push(newTarget())
}
function removeTarget(index: number) {
  if (form.type === 2 ? targets.value.length <= 2 : targets.value.length <= 1) return
  targets.value.splice(index, 1)
}

async function submitCreate() {
  if (!form.warehouseId || !form.ownerId) {
    ElMessage.warning('请先选择仓库和货主')
    return
  }
  if (form.type === 2 && sources.value.length !== 1) {
    ElMessage.warning('拆分只能保留一条投料')
    return
  }
  if (form.type !== 2 && targets.value.length !== 1) {
    ElMessage.warning('加工或合并只能保留一条产出')
    return
  }
  for (const row of sources.value) {
    if (!row.stockId) {
      ElMessage.warning('请选择投料库存')
      return
    }
    if (Number(row.planNum || 0) <= 0) {
      ElMessage.warning('投料数量必须大于 0')
      return
    }
    if (row.stock && Number(row.planNum || 0) > Number(row.stock.free || 0)) {
      ElMessage.warning(`投料数量超过可用库存：${row.stock.goodsName}`)
      return
    }
  }
  for (const row of targets.value) {
    if (!row.locationId || !row.goodsId) {
      ElMessage.warning('请配置完整的产出库位和货品')
      return
    }
    if (Number(row.planNum || 0) <= 0) {
      ElMessage.warning('产出数量必须大于 0')
      return
    }
  }
  creating.value = true
  try {
    const res: any = await createProcess({
      type: form.type,
      warehouseId: form.warehouseId,
      ownerId: form.ownerId,
      remark: form.remark,
      sources: sources.value.map(row => ({
        stockId: row.stockId,
        planNum: row.planNum
      })),
      targets: targets.value.map(row => ({
        locationId: row.locationId,
        goodsId: row.goodsId,
        batchNo: row.batchNo,
        produceDate: row.produceDate || null,
        expireDate: row.expireDate || null,
        planNum: row.planNum
      }))
    })
    ElMessage.success(`已生成加工单 ${res.data?.code || ''}`)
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
    const res: any = await getProcessDetail(row.id)
    detail.header = res.data?.header || null
    detail.sources = res.data?.sources || []
    detail.targets = res.data?.targets || []
    detail.records = res.data?.records || []
  } finally {
    detail.loading = false
  }
}

async function execute(row: any) {
  if (!(await confirmDialog(`执行「${row.code}」将扣减投料库存并增加产出库存，确认？`, '执行库内加工'))) {
    return
  }
  detail.executing = true
  try {
    await completeProcess(row.id)
    ElMessage.success('加工单已执行，库存已转换')
    await load()
    if (detail.visible && detail.header?.id === row.id) {
      await showDetail(row)
    }
  } finally {
    detail.executing = false
  }
}

async function cancel(row: any) {
  const reason = await promptDialog('请填写取消原因', '取消加工单', { inputValue: '加工单取消' })
  if (reason === null) return
  await cancelProcess(row.id, reason)
  ElMessage.success('加工单已取消')
  if (detail.visible) detail.visible = false
  await load()
}

onMounted(async () => {
  await loadMasters()
  await load()
})
</script>

<style scoped>
.process-form {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-3);
  margin: var(--space-3) 0;
}

.process-field {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  min-width: 0;
}

.process-field-wide {
  grid-column: 1 / -1;
}

.process-label {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.process-section {
  margin-top: var(--space-3);
}

.process-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: var(--space-3) 0 var(--space-2);
  font-weight: 600;
  color: var(--wms-text);
}
</style>
