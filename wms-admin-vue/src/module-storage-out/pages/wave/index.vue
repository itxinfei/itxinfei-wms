<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="波次号" clearable class="filter-item" @keyup.enter="search" />
        <el-input v-model="query.like_warehouseName" placeholder="仓库名称" clearable class="filter-item" @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="波次状态" clearable class="filter-md">
          <el-option label="拣货中" :value="1" />
          <el-option label="已完成" :value="2" />
          <el-option label="已取消" :value="3" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="wms-toolbar-right">
          <el-button type="primary" @click="openCreate">新建波次</el-button>
        </div>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small">
        <el-table-column type="index" label="序号" width="52" />
        <el-table-column prop="code" label="波次号" width="140" show-overflow-tooltip />
        <el-table-column label="仓库 / 货主" min-width="200">
          <template #default="{ row }">
            <div class="wave-cell-stack">
              <span>{{ row.warehouseName || '—' }}</span>
              <span class="wave-cell-sub">{{ row.ownerName || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="orderNum" label="出库单" width="62" align="right" />
        <el-table-column prop="pickingNum" label="应拣总数" min-width="76" align="right" />
        <el-table-column prop="realNum" label="实拣总数" min-width="76" align="right" />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="132">
          <template #default="{ row }">{{ formatTime(row.createTime) || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button link type="primary" @click="showDetail(row)">合并清单</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="complete(row)">完成</el-button>
            <el-button v-if="row.status === 1" link type="danger" @click="cancel(row)">取消</el-button>
          </template>
        </el-table-column>
        <template #empty><el-empty description="没有符合条件的波次" :image-size="80" /></template>
      </el-table>
      <div class="wms-pager">
        <el-pagination v-model:current-page="page.current" v-model:page-size="page.size" :total="total"
          :page-sizes="[10, 20, 50]" background layout="total, sizes, prev, pager, next"
          @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-dialog v-model="createVisible" title="新建波次" width="900px" destroy-on-close>
      <el-alert type="info" :closable="false" show-icon
        title="只勾选同一仓库、同一货主的新建出库单；生成波次会同时锁定库存并生成一单一拣货任务。" />
      <div class="wave-create-bar">
        <span>已选出库单 {{ selectedRows.length }} 张</span>
        <el-button type="primary" size="small" :disabled="selectedRows.length < 2 || creating" :loading="creating" @click="submitCreate">生成波次</el-button>
      </div>
      <el-table v-loading="createLoading" :data="createRows" border size="small" max-height="420"
        row-key="id" @selection-change="onSelectionChange">
        <el-table-column type="selection" width="46" :selectable="row => row.status === 1" />
        <el-table-column prop="code" label="出库单号" width="150" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="仓库" min-width="130" show-overflow-tooltip />
        <el-table-column prop="ownerName" label="货主" min-width="130" show-overflow-tooltip />
        <el-table-column prop="goodsNum" label="数量" width="70" align="right" />
        <el-table-column label="计划出库" width="150">
          <template #default="{ row }">{{ formatTime(row.planOutTime) || '—' }}</template>
        </el-table-column>
        <template #empty><el-empty description="没有可加入波次的新建出库单" :image-size="80" /></template>
      </el-table>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="波次合并拣货清单" width="min(960px, 94%)" destroy-on-close>
      <div v-if="detailHeader" class="wave-summary">
        <span>波次：<strong>{{ detailHeader.code }}</strong></span>
        <span>仓库：{{ detailHeader.warehouseName }}</span>
        <span>货主：{{ detailHeader.ownerName }}</span>
        <span>出库单：{{ detailHeader.orderNum }} 张</span>
        <span>应拣：{{ detailHeader.pickingNum }}</span>
        <span>状态：{{ statusText(detailHeader.status) }}</span>
      </div>
      <div class="wave-section-title">出库单</div>
      <el-table :data="detailOrders" border size="small" max-height="180">
        <el-table-column prop="code" label="出库单号" width="150" show-overflow-tooltip />
        <el-table-column prop="goodsNum" label="数量" width="70" align="right" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ outboundStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="waveCode" label="波次号" min-width="150" show-overflow-tooltip />
      </el-table>
      <div class="wave-section-title">按库位 + 货品合并</div>
      <el-table :data="detailGroups" border size="small" row-key="key" default-expand-all
        :tree-props="{ children: 'children' }" max-height="430">
        <el-table-column prop="locationCode" label="库位" width="110" show-overflow-tooltip />
        <el-table-column prop="goodsCode" label="货品编码" width="125" show-overflow-tooltip />
        <el-table-column prop="goodsName" label="货品名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="batchNo" label="批次" width="95" show-overflow-tooltip />
        <el-table-column prop="planNum" label="应拣" width="75" align="right" />
        <el-table-column label="来源" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.children?.length">{{ row.children.length }} 张单合并</span>
            <span v-else>{{ row.outboundCode }} / {{ row.pickingTaskCode }}</span>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <div class="wms-form-footer">
          <el-button @click="detailVisible = false">关闭</el-button>
          <el-button v-if="detailHeader?.status === 1" type="success" :loading="completing" @click="complete(detailHeader)">按应拣数量完成波次</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getOutboundList } from '@/module-storage-out/api/out'
import { cancelWave, completeWave, createWave, getWaveDetail, getWavePage } from '@/module-storage-out/api/wave'
import { confirmDialog, promptDialog } from '@/utils/dialog'

defineOptions({ name: 'WaveList' })
const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({ like_code: '', like_warehouseName: '', status: '' })

const createVisible = ref(false)
const createLoading = ref(false)
const createRows = ref<any[]>([])
const selectedRows = ref<any[]>([])
const creating = ref(false)

const detailVisible = ref(false)
const detailHeader = ref<any>(null)
const detailOrders = ref<any[]>([])
const detailGroups = ref<any[]>([])
const completing = ref(false)

const statusText = (s: number) => ({ 1: '拣货中', 2: '已完成', 3: '已取消' } as Record<number, string>)[s] || '—'
const statusType = (s: number) => s === 2 ? 'success' : s === 3 ? 'info' : 'warning'
const outboundStatusText = (s: number) => ({ 1: '新建', 2: '拣货中', 3: '已取消', 4: '拣货完成', 5: '交接中', 6: '交接完成' } as Record<number, string>)[s] || '—'
const formatTime = (v?: string) => (v || '').replace('T', ' ').slice(0, 16)

async function load() {
  loading.value = true
  try {
    const res: any = await getWavePage({ current: page.current, size: page.size, ...query })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally {
    loading.value = false
  }
}
const search = () => { page.current = 1; load() }
const reset = () => { Object.assign(query, { like_code: '', like_warehouseName: '', status: '' }); search() }

async function openCreate() {
  createVisible.value = true
  selectedRows.value = []
  createLoading.value = true
  try {
    const res: any = await getOutboundList({ current: 1, size: 100, status: 1 })
    createRows.value = res.data?.records || []
  } finally {
    createLoading.value = false
  }
}
function onSelectionChange(rows: any[]) {
  selectedRows.value = rows
}
async function submitCreate() {
  if (selectedRows.value.length < 2) {
    ElMessage.warning('至少选择 2 张出库单')
    return
  }
  const first = selectedRows.value[0]
  const mixed = selectedRows.value.some(row => row.warehouseId !== first.warehouseId || row.ownerId !== first.ownerId)
  if (mixed) {
    ElMessage.warning('同一波次只能选择同一仓库、同一货主的出库单')
    return
  }
  creating.value = true
  try {
    const res: any = await createWave({ ids: selectedRows.value.map(row => row.id) })
    ElMessage.success(`已生成波次 ${res.data?.code || ''}，库存已锁定`)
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
  const res: any = await getWaveDetail(row.id)
  detailHeader.value = res.data?.header || null
  detailOrders.value = res.data?.orders || []
  detailGroups.value = res.data?.groups || []
  detailVisible.value = true
}

async function complete(row: any) {
  if (!(await confirmDialog(`按应拣数量完成波次「${row.code}」？完成后会为每张出库单生成交接任务。`, '完成波次'))) {
    return
  }
  completing.value = true
  try {
    await completeWave(row.id)
    ElMessage.success('波次已完成')
    detailVisible.value = false
    await load()
  } finally {
    completing.value = false
  }
}

async function cancel(row: any) {
  const value = await promptDialog('请填写取消原因', '取消波次', { inputValue: '波次取消' })
  if (value === null) {
    return
  }
  await cancelWave(row.id, value)
  ElMessage.success('波次已取消，库存已释放')
  await load()
}

onMounted(load)
</script>

<style scoped>
.wave-cell-stack {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  line-height: var(--line-18);
}

.wave-cell-sub {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.wave-create-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: var(--space-3) 0 var(--space-2);
}

.wave-summary {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  padding: var(--space-3);
  background: var(--wms-panel);
  border: 1px solid var(--wms-border);
  border-radius: var(--radius-sm);
}

.wave-section-title {
  margin: var(--space-4) 0 var(--space-2);
  font-weight: 600;
  color: var(--wms-text-1);
}
</style>
