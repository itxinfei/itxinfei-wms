<template>
  <SimpleCrud
    ref="crudRef"
    title="库位"
    :page-api="getLocationPaging"
    :add-api="createLocation"
    :update-api="updateLocation"
    :delete-api="deleteLocation"
    :before-delete="guardDelete"
    :status-api="changeStatus"
    :columns="columns"
    :fields="fields"
    :filters="filters"
    dialog-width="620px"
    :actions-width="160"
  >
    <template #toolbar>
      <el-button @click="importVisible = true">导入库位</el-button>
    </template>
    <template #row-actions="{ row }">
      <el-button link type="primary" @click="openBarcode(row)">条码</el-button>
    </template>
  </SimpleCrud>

  <BarcodeLabelDialog ref="barcodeDialog" />

  <el-dialog v-model="importVisible" title="导入库位" width="540px">
    <el-form label-width="80px">
      <el-form-item label="库区" required>
        <el-select v-model="importAreaId" filterable placeholder="选择导入到的库区" class="w-full">
          <el-option
            v-for="item in areaOptions"
            :key="String(item.value)"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="文件">
        <el-upload
          ref="uploadRef"
          drag
          :auto-upload="false"
          :limit="1"
          accept=".xlsx,.xls"
          :on-change="onFileChange"
          :on-remove="() => (importFile = null)"
        >
          <div class="upload-text">拖拽或点击选择 xlsx/xls 文件</div>
          <div class="upload-tip">必填列：编码；可选列：名称、行、列、层、类型、最大件数</div>
        </el-upload>
      </el-form-item>
    </el-form>
    <el-alert
      v-if="importResult"
      :type="importResult.errors.length ? 'warning' : 'success'"
      :closable="false"
      show-icon
      :title="`成功 ${importResult.success} 条，失败 ${importResult.errors.length} 条`"
    >
      <div v-for="item in importResult.errors" :key="item.row" class="import-error">
        第 {{ item.row }} 行：{{ item.message }}
      </div>
    </el-alert>
    <template #footer>
      <el-button @click="importVisible = false">关闭</el-button>
      <el-button type="primary" :loading="importing" @click="submitImport">开始导入</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import SimpleCrud from '@/components/simple-crud/index.vue'
import BarcodeLabelDialog from '@/components/barcode-label/index.vue'
import { changeLocationStatus, deleteLocation, getLocationPaging } from '@/module-base/api/location'
import { getAllAreaList } from '@/module-base/api/area'
import request, { createFormAPI } from '@/utils/request'

defineOptions({ name: 'Location' })

const crudRef = ref<any>()
const barcodeDialog = ref<any>()
const importVisible = ref(false)
const importAreaId = ref<any>('')
const importFile = ref<File | null>(null)
const importResult = ref<{ success: number; errors: any[] } | null>(null)
const importing = ref(false)
const uploadRef = ref<any>()

const areas = ref<any[]>([])

function guardDelete(row: any) {
  if (Number(row.status) === 2) {
    return '该库位已占用，请先移库后再删除'
  }
  if (Number(row.status) === 3) {
    return '该库位已盘点锁定，请先解锁后再删除'
  }
  return null
}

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
  { prop: 'code', label: '编码', width: 150, fallback: '—' },
  { prop: 'areaId', label: '所属库区', minWidth: 120, type: 'tag' as const, map: areaMap.value },
  { prop: 'rowNo', label: '行', width: 52, align: 'right' as const },
  { prop: 'colNo', label: '列', width: 52, align: 'right' as const },
  { prop: 'layerNo', label: '层', width: 52, align: 'right' as const },
  { prop: 'type', label: '类型', width: 80, type: 'tag' as const, map: typeMap },
  { prop: 'maxNum', label: '最大件数', width: 100, align: 'right' as const },
  {
    prop: 'status',
    label: '状态',
    width: 100,
    align: 'center' as const,
    type: 'status' as const,
    statusMap: {
      '0': { label: '停用', type: 'info' as const },
      '1': { label: '启用', type: 'success' as const },
      '2': { label: '占用', type: 'warning' as const },
      '3': { label: '盘点锁定', type: 'danger' as const }
    }
  },
  { prop: 'createTime', label: '创建时间', width: 150, type: 'time' as const }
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
  {
    prop: 'status',
    label: '状态',
    type: 'select' as const,
    defaultValue: 1,
    disabled: (form: Record<string, any>) => Number(form.status) >= 2,
    options: [
      { label: '停用', value: 0 },
      { label: '启用', value: 1 },
      { label: '占用', value: 2, disabled: true },
      { label: '盘点锁定', value: 3, disabled: true }
    ]
  }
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

function onFileChange(file: any) {
  importFile.value = file.raw || null
  importResult.value = null
}

async function submitImport() {
  if (!importAreaId.value) {
    ElMessage.warning('请先选择库区')
    return
  }
  if (!importFile.value) {
    ElMessage.warning('请先选择 xlsx/xls 文件')
    return
  }
  const area = areas.value.find(item => String(item.id) === String(importAreaId.value))
  const form = new FormData()
  form.append('file', importFile.value)
  form.append('areaId', String(importAreaId.value))
  if (area?.warehouseId) {
    form.append('warehouseId', String(area.warehouseId))
  }
  importing.value = true
  try {
    const res: any = await createFormAPI('/location/upload', 'post', form)
    const data = res.data || {}
    importResult.value = {
      success: Number(data.successCount || 0),
      errors: data.errors || []
    }
    if (importResult.value.success > 0) {
      crudRef.value?.reload?.()
    }
    if (importResult.value.errors.length === 0) {
      ElMessage.success(`导入成功 ${importResult.value.success} 条`)
    } else {
      ElMessage.warning(`成功 ${importResult.value.success} 条，失败 ${importResult.value.errors.length} 条`)
    }
  } finally {
    importing.value = false
  }
}

function openBarcode(row: any) {
  const areaName = areaMap.value[String(row.areaId)] || ''
  barcodeDialog.value?.open({
    title: row.name || row.code,
    subtitle: areaName ? `${row.code} · ${areaName}` : row.code,
    code: row.code,
    barcode: row.code,
    meta: [
      typeMap[row.type] ? `类型：${typeMap[row.type]}` : '',
      `坐标：${row.rowNo ?? '-'}-${row.colNo ?? '-'}-${row.layerNo ?? '-'}`
    ].filter(Boolean)
  })
}

onMounted(async () => {
  const res: any = await getAllAreaList({})
  areas.value = res.data || []
})
</script>

<style scoped>
.upload-text { color: #374151; font-size: 14px; line-height: 1.6; }
.upload-tip { color: #9ca3af; font-size: 12px; margin-top: 6px; }
.import-error { color: #b45309; font-size: 12px; line-height: 1.7; }
</style>
