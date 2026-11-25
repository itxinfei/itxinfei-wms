<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-select v-model="warehouseId" placeholder="选择仓库" clearable class="filter-item">
          <el-option v-for="item in warehouses" :key="String(item.id)" :label="`${item.code} ${item.name}`" :value="item.id" />
        </el-select>
        <el-select v-model="areaId" placeholder="选择库区" clearable filterable class="filter-item" @change="loadLocations">
          <el-option v-for="item in areas" :key="String(item.id)" :label="`${item.code} ${item.name}`" :value="item.id" />
        </el-select>
        <el-button type="primary" :loading="loading" @click="loadLocations">刷新</el-button>
        <div class="legend">
          <span><i class="dot free"></i>空闲</span>
          <span><i class="dot occupied"></i>占用</span>
          <span><i class="dot locked"></i>盘点锁定</span>
          <span><i class="dot disabled"></i>停用</span>
          <span><i class="dot empty"></i>无库位</span>
        </div>
      </div>
    </div>

    <div class="wms-panel summary">
      <div class="stat"><span>库位总数</span><b>{{ stats.total }}</b></div>
      <div class="stat"><span>空闲</span><b class="green">{{ stats.free }}</b></div>
      <div class="stat"><span>占用</span><b class="blue">{{ stats.occupied }}</b></div>
      <div class="stat"><span>盘点锁定</span><b class="orange">{{ stats.locked }}</b></div>
      <div class="stat"><span>停用</span><b class="gray">{{ stats.disabled }}</b></div>
      <div class="stat"><span>占用率</span><b>{{ stats.rate }}%</b></div>
    </div>

    <div v-loading="loading" class="wms-panel map-panel">
      <div v-for="layer in layerGrids" :key="layer.layer" class="layer">
        <div class="layer-title">
          第 {{ layer.layer }} 层
          <span class="layer-sub">{{ layer.count }} 个库位 · {{ layer.rows }} 行 × {{ layer.cols }} 列</span>
        </div>
        <div class="grid" :style="{ gridTemplateColumns: `repeat(${layer.cols}, 46px)` }">
          <template v-for="cell in layer.cells" :key="cell.key">
            <el-tooltip v-if="cell.location" placement="top" :show-after="120">
              <template #content>
                <div class="tip">
                  <div><b>{{ cell.location.code }}</b> {{ cell.location.name || '' }}</div>
                  <div>位置：{{ cell.location.rowNo || '-' }} 排 {{ cell.location.colNo || '-' }} 列 {{ cell.location.layerNo || '-' }} 层</div>
                  <div>类型：{{ typeText(cell.location.type) }} · 最大 {{ cell.location.maxNum ?? '-' }} 件</div>
                  <div>状态：{{ statusText(cell.location.status) }}</div>
                </div>
              </template>
              <div :class="['cell', statusClass(cell.location.status)]">
                {{ cell.location.rowNo }}-{{ cell.location.colNo }}
              </div>
            </el-tooltip>
            <div v-else class="cell empty"></div>
          </template>
        </div>
      </div>
      <el-empty v-if="!layerGrids.length && !loading" description="该库区暂无库位" :image-size="90" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { getAllWarehouse } from '@/module-base/api/warehouse'
import { getAllAreaList } from '@/module-base/api/area'
import request from '@/utils/request'

defineOptions({ name: 'LocationView' })

const warehouses = ref<any[]>([])
const areas = ref<any[]>([])
const warehouseId = ref<any>('')
const areaId = ref<any>('')
const locations = ref<any[]>([])
const loading = ref(false)

const stats = computed(() => {
  const total = locations.value.length
  const free = locations.value.filter(item => item.status === 1).length
  const occupied = locations.value.filter(item => item.status === 2).length
  const locked = locations.value.filter(item => item.status === 3).length
  const disabled = locations.value.filter(item => item.status === 0).length
  const rate = total ? Math.round(((occupied + locked) / total) * 1000) / 10 : 0
  return { total, free, occupied, locked, disabled, rate }
})

const layerGrids = computed(() => {
  const byLayer = new Map<number, any[]>()
  locations.value.forEach(item => {
    const layer = Number(item.layerNo || 1)
    if (!byLayer.has(layer)) byLayer.set(layer, [])
    byLayer.get(layer)!.push(item)
  })
  return Array.from(byLayer.entries())
    .sort((a, b) => a[0] - b[0])
    .map(([layer, list]) => {
      const rows = Math.max(...list.map(item => Number(item.rowNo || 1)), 1)
      const cols = Math.max(...list.map(item => Number(item.colNo || 1)), 1)
      const cellMap = new Map<string, any>()
      list.forEach(item => cellMap.set(`${Number(item.rowNo || 1)}-${Number(item.colNo || 1)}`, item))
      const cells: any[] = []
      for (let row = 1; row <= rows; row++) {
        for (let col = 1; col <= cols; col++) {
          const key = `${row}-${col}`
          cells.push({ key: `${layer}-${key}`, location: cellMap.get(key) || null })
        }
      }
      return { layer, rows, cols, count: list.length, cells }
    })
})

function statusClass(status: number) {
  return status === 0 ? 'disabled' : status === 3 ? 'locked' : status === 2 ? 'occupied' : 'free'
}
function statusText(status: number) {
  return status === 0 ? '停用' : status === 1 ? '空闲' : status === 2 ? '占用' : status === 3 ? '盘点锁定' : '未知'
}
function typeText(type: string) {
  return ({ STORAGE: '存储', TEMP: '暂存', PICK: '拣选', EXCEPT: '异常' } as any)[type] || type || '-'
}

async function loadWarehouses() {
  const res: any = await getAllWarehouse({})
  warehouses.value = res.data || []
  if (warehouses.value.length === 1) {
    warehouseId.value = warehouses.value[0].id
  }
}

async function onWarehouseChange() {
  areaId.value = ''
  locations.value = []
  areas.value = []
  if (!warehouseId.value) {
    return
  }
  const res: any = await getAllAreaList({ warehouseId: warehouseId.value })
  areas.value = res.data || []
  if (areas.value.length) {
    areaId.value = areas.value[0].id
    await loadLocations()
  }
}

async function loadLocations() {
  if (!areaId.value) {
    locations.value = []
    return
  }
  loading.value = true
  try {
    const res: any = await request({ url: '/location/list', method: 'get', params: { areaId: areaId.value } })
    locations.value = res.data || []
  } finally {
    loading.value = false
  }
}

watch(warehouseId, onWarehouseChange)

onMounted(async () => {
  await loadWarehouses()
  if (!warehouseId.value && warehouses.value.length) {
    warehouseId.value = warehouses.value[0].id
  }
})
</script>

<style scoped>
.wms-page { padding: 0; }
.wms-panel { background: #fff; border-radius: 6px; padding: 16px; margin-bottom: 12px; }
.wms-toolbar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.filter-item { width: 220px; }
.legend { margin-left: auto; display: flex; gap: 14px; font-size: 13px; color: #6b7280; }
.legend span { display: inline-flex; align-items: center; gap: 6px; }
.dot { width: 12px; height: 12px; border-radius: 3px; display: inline-block; }
.dot.free, .cell.free { background: #34c38f; }
.dot.occupied, .cell.occupied { background: #4b7bec; }
.dot.locked, .cell.locked { background: #f59e0b; }
.dot.disabled, .cell.disabled { background: #b0b7c3; }
.dot.empty, .cell.empty { background: #f1f3f7; border: 1px dashed #dfe3eb; }
.summary { display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; }
.stat { display: flex; flex-direction: column; gap: 4px; padding: 8px 12px; background: #f8fafc; border-radius: 4px; }
.stat span { font-size: 12px; color: #6b7280; }
.stat b { font-size: 22px; color: #1f2937; }
.stat b.green { color: #0f9d70; }
.stat b.blue { color: #3b6fe0; }
.stat b.orange { color: #d97706; }
.stat b.gray { color: #7b8494; }
.map-panel { min-height: 200px; }
.layer { margin-bottom: 22px; overflow-x: auto; }
.layer-title { font-size: 14px; font-weight: 600; color: #1f2937; margin-bottom: 10px; }
.layer-sub { font-size: 12px; font-weight: 400; color: #9ca3af; margin-left: 8px; }
.grid { display: grid; gap: 6px; }
.cell { width: 46px; height: 40px; border-radius: 4px; color: #fff; font-size: 11px; display: flex; align-items: center; justify-content: center; cursor: default; user-select: none; }
.cell.empty { color: #b6bdc9; cursor: default; }
.cell.disabled { color: #fff; }
.tip { line-height: 1.7; font-size: 12px; }
</style>
