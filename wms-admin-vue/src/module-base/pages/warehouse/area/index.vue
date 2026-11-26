<template>
  <SimpleCrud
    title="库区"
    :page-api="getAreaList"
    :add-api="addArea"
    :update-api="updateArea"
    :delete-api="deleteArea"
    :before-delete="guardDelete"
    :status-api="changeStatus"
    :columns="columns"
    :fields="fields"
    :filters="filters"
    dialog-width="580px"
    :actions-width="140"
  >
    <template #row-actions="{ row }">
      <el-button link type="primary" @click="openOverview(row)">总览</el-button>
    </template>
  </SimpleCrud>

  <el-dialog v-model="overviewVisible" title="库区总览" width="520px" destroy-on-close>
    <div v-loading="overviewLoading" class="overview">
      <div class="overview-title">{{ overview?.area?.code }} {{ overview?.area?.name }}</div>
      <div class="overview-grid">
        <div class="overview-item">
          <div class="overview-label">库位数</div>
          <div class="overview-value">{{ overview?.locationCount ?? 0 }}</div>
        </div>
        <div class="overview-item">
          <div class="overview-label">已占用</div>
          <div class="overview-value">{{ overview?.occupiedCount ?? 0 }}</div>
        </div>
        <div class="overview-item">
          <div class="overview-label">占用率</div>
          <div class="overview-value">{{ overview?.occupiedRate ?? 0 }}%</div>
        </div>
        <div class="overview-item">
          <div class="overview-label">库存件数</div>
          <div class="overview-value">{{ overview?.stockNum ?? 0 }}</div>
        </div>
      </div>
      <el-progress
        :percentage="Math.min(Number(overview?.occupiedRate || 0), 100)"
        :stroke-width="10"
        status="success"
      />
    </div>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import SimpleCrud from '@/components/simple-crud/index.vue'
import { addArea, deleteArea, getAreaList, getAreaOverview, updateArea } from '@/module-base/api/area'
import { getAllWarehouse } from '@/module-base/api/warehouse'

defineOptions({ name: 'Area' })

const warehouses = ref<any[]>([])
const overviewVisible = ref(false)
const overviewLoading = ref(false)
const overview = ref<any>(null)

function guardDelete(row: any) {
  return Number(row.includedNum || 0) > 0 ? '该库区下还有库位，请先删除库位后再删除库区' : null
}

async function openOverview(row: any) {
  overview.value = null
  overviewVisible.value = true
  overviewLoading.value = true
  try {
    const res: any = await getAreaOverview(row.id)
    overview.value = res.data || null
  } finally {
    overviewLoading.value = false
  }
}

const warehouseOptions = computed(() =>
  warehouses.value.map(item => ({ label: `${item.code} ${item.name}`, value: item.id }))
)

const warehouseMap = computed<Record<string, string>>(() => {
  const map: Record<string, string> = {}
  warehouses.value.forEach(item => {
    map[String(item.id)] = item.name
  })
  return map
})

const filters = computed(() => [
  { prop: 'warehouseId', label: '仓库', type: 'select' as const, options: warehouseOptions.value },
  { prop: 'like_code', label: '编码', type: 'input' as const },
  { prop: 'like_name', label: '名称', type: 'input' as const },
  {
    prop: 'status',
    label: '状态',
    type: 'select' as const,
    options: [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 }
    ]
  }
])

const columns = computed(() => [
  { prop: 'code', label: '编码 / 名称', minWidth: 200, type: 'stack' as const, subFields: [{ prop: 'name' }], fallback: '—' },
  { prop: 'warehouseId', label: '所属仓库', minWidth: 120, map: warehouseMap.value, fallback: '—' },
  { prop: 'purpose', label: '用途', minWidth: 90, fallback: '—' },
  { prop: 'surface', label: '面积(㎡)', width: 90, align: 'right' as const, fallback: '—' },
  { prop: 'includedNum', label: '库位数', width: 80, align: 'right' as const },
  { prop: 'status', label: '状态', width: 100, align: 'center' as const, type: 'status' as const },
  { prop: 'createTime', label: '创建时间', width: 140, type: 'time' as const }
])

const fields = computed(() => [
  { prop: 'warehouseId', label: '所属仓库', type: 'select' as const, options: warehouseOptions.value, required: true },
  { prop: 'code', label: '库区编码', required: true, maxlength: 50 },
  { prop: 'name', label: '库区名称', required: true, maxlength: 50 },
  { prop: 'surface', label: '面积(㎡)', type: 'number' as const, precision: 2 },
  { prop: 'purpose', label: '用途', maxlength: 50 },
  { prop: 'status', label: '状态', type: 'switch' as const },
  { prop: 'remark', label: '备注', type: 'textarea' as const, maxlength: 255 }
])

function changeStatus(row: any, enabled: boolean) {
  const { __loading, ...rest } = row
  return updateArea({ ...rest, status: enabled ? 1 : 0 })
}

onMounted(async () => {
  const res: any = await getAllWarehouse({})
  warehouses.value = res.data || []
})
</script>

<style scoped>
.overview-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 16px;
}
.overview-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 18px;
}
.overview-item {
  background: #f8fafc;
  border: 1px solid #eef2f7;
  border-radius: 8px;
  padding: 12px 14px;
}
.overview-label {
  font-size: 12px;
  color: #8a94a6;
}
.overview-value {
  margin-top: 4px;
  font-size: 22px;
  font-weight: 600;
  color: #1f2937;
}
</style>
