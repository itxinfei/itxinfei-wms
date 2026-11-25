<template>
  <SimpleCrud
    title="库位"
    :page-api="getLocationPaging"
    :add-api="createLocation"
    :update-api="updateLocation"
    :delete-api="deleteLocation"
    :status-api="changeStatus"
    :columns="columns"
    :fields="fields"
    :filters="filters"
    dialog-width="620px"
  />
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import SimpleCrud from '@/components/simple-crud/index.vue'
import { changeLocationStatus, deleteLocation, getLocationPaging } from '@/module-base/api/location'
import { getAllAreaList } from '@/module-base/api/area'
import request from '@/utils/request'

defineOptions({ name: 'Location' })

const areas = ref<any[]>([])

const areaOptions = computed(() =>
  areas.value.map(item => ({ label: `${item.code} ${item.name}`, value: item.id }))
)

const areaMap = computed<Record<string, string>>(() => {
  const map: Record<string, string> = {}
  areas.value.forEach(item => {
    map[String(item.id)] = item.name
  })
  return map
})

const typeOptions = [
  { label: '存储', value: 'STORAGE' },
  { label: '暂存', value: 'TEMP' },
  { label: '拣选', value: 'PICK' },
  { label: '异常', value: 'EXCEPT' }
]

const typeMap: Record<string, string> = {
  STORAGE: '存储',
  TEMP: '暂存',
  PICK: '拣选',
  EXCEPT: '异常'
}

const filters = computed(() => [
  { prop: 'areaId', label: '库区', type: 'select' as const, options: areaOptions.value },
  { prop: 'like_code', label: '编码', type: 'input' as const },
  { prop: 'type', label: '类型', type: 'select' as const, options: typeOptions }
])

const columns = computed(() => [
  { prop: 'code', label: '编码', width: 140 },
  { prop: 'areaId', label: '所属库区', minWidth: 140, type: 'tag' as const, map: areaMap.value },
  { prop: 'rowNo', label: '行', width: 60, align: 'right' as const },
  { prop: 'colNo', label: '列', width: 60, align: 'right' as const },
  { prop: 'layerNo', label: '层', width: 60, align: 'right' as const },
  { prop: 'type', label: '类型', width: 90, type: 'tag' as const, map: typeMap },
  { prop: 'maxNum', label: '最大件数', width: 100, align: 'right' as const },
  {
    prop: 'status',
    label: '状态',
    width: 110,
    align: 'center' as const,
    type: 'status' as const,
    statusMap: {
      '0': { label: '停用', type: 'info' as const },
      '1': { label: '启用', type: 'success' as const },
      '2': { label: '占用', type: 'warning' as const },
      '3': { label: '盘点锁定', type: 'danger' as const }
    }
  },
  { prop: 'createTime', label: '创建时间', width: 160, type: 'time' as const }
])

const fields = computed(() => [
  { prop: 'areaId', label: '所属库区', type: 'select' as const, options: areaOptions.value, required: true },
  { prop: 'code', label: '库位编码', required: true, maxlength: 50 },
  { prop: 'name', label: '库位名称', maxlength: 50 },
  { prop: 'rowNo', label: '行', type: 'number' as const, defaultValue: 1 },
  { prop: 'colNo', label: '列', type: 'number' as const, defaultValue: 1 },
  { prop: 'layerNo', label: '层', type: 'number' as const, defaultValue: 1 },
  { prop: 'type', label: '类型', type: 'select' as const, options: typeOptions, defaultValue: 'STORAGE' },
  { prop: 'maxNum', label: '最大件数', type: 'number' as const },
  { prop: 'status', label: '状态', type: 'switch' as const }
])

/** 库位表同时要仓库 id 和库区 id，按所选库区补 warehouseId */
async function createLocation(data: any) {
  const area = areas.value.find(item => item.id === data.areaId)
  return request({ url: '/location', method: 'post', data: { ...data, warehouseId: area?.warehouseId } })
}

async function updateLocation(data: any) {
  const area = areas.value.find(item => item.id === data.areaId)
  return request({ url: '/location', method: 'put', data: { ...data, warehouseId: area?.warehouseId } })
}

function changeStatus(row: any, enabled: boolean) {
  const { __loading, ...rest } = row
  return changeLocationStatus({ ...rest, status: enabled ? 1 : 0 })
}

onMounted(async () => {
  const res: any = await getAllAreaList({})
  areas.value = res.data || []
})
</script>
