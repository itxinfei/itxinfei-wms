<template>
  <SimpleCrud
    title="库区"
    :page-api="getAreaList"
    :add-api="addArea"
    :update-api="updateArea"
    :delete-api="deleteArea"
    :status-api="changeStatus"
    :columns="columns"
    :fields="fields"
    :filters="filters"
    dialog-width="580px"
  />
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import SimpleCrud from '@/components/simple-crud/index.vue'
import { addArea, deleteArea, getAreaList, updateArea } from '@/module-base/api/area'
import { getAllWarehouse } from '@/module-base/api/warehouse'

defineOptions({ name: 'Area' })

const warehouses = ref<any[]>([])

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
  { prop: 'code', label: '编码', width: 130 },
  { prop: 'name', label: '名称', minWidth: 140 },
  { prop: 'warehouseId', label: '所属仓库', minWidth: 140, map: warehouseMap.value },
  { prop: 'purpose', label: '用途', minWidth: 100 },
  { prop: 'surface', label: '面积(㎡)', width: 100, align: 'right' as const },
  { prop: 'includedNum', label: '库位数', width: 90, align: 'right' as const },
  { prop: 'status', label: '状态', width: 90, align: 'center' as const, type: 'status' as const },
  { prop: 'createTime', label: '创建时间', width: 160, type: 'time' as const }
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
