<template>
  <SimpleCrud
    v-if="ready"
    title="货品"
    add-text="新增货品"
    :page-api="getGoodsList"
    :add-api="addGoods"
    :update-api="updateGoods"
    :delete-api="deleteGoods"
    :columns="columns"
    :fields="fields"
    :filters="filters"
    dialog-width="640px"
  >
    <template #row-actions="{ row }">
      <el-button link type="primary" @click="openBarcode(row)">条码</el-button>
    </template>
  </SimpleCrud>
  <BarcodeLabelDialog ref="barcodeDialog" />
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import SimpleCrud from '@/components/simple-crud/index.vue'
import BarcodeLabelDialog from '@/components/barcode-label/index.vue'
import { addGoods, deleteGoods, getGoodsList, getGoodsTypeList, updateGoods } from '@/module-base/api/goods'

defineOptions({ name: 'Goods' })

const barcodeDialog = ref<any>()

const types = ref<any[]>([])
const ready = ref(false)

const typeOptions = computed(() => types.value.map(item => ({ label: item.name, value: item.id })))
const filterTypeOptions = computed(() => [{ label: '全部类型', value: '' }, ...typeOptions.value])

const typeMap = computed<Record<string, string>>(() => {
  const map: Record<string, string> = {}
  types.value.forEach(item => {
    map[String(item.id)] = item.name
  })
  return map
})

const storageTypeOptions = [
  { label: '常温', value: 'NORMAL' },
  { label: '冷藏', value: 'COLD' },
  { label: '冷冻', value: 'FROZEN' },
  { label: '干仓', value: 'DRY' }
]

const storageTypeMap: Record<string, string> = {
  NORMAL: '常温',
  COLD: '冷藏',
  FROZEN: '冷冻',
  DRY: '干仓'
}

const filters = computed(() => [
  { prop: 'like_code', label: '货品编码', type: 'input' as const },
  { prop: 'like_name', label: '货品名称', type: 'input' as const },
  { prop: 'typeId', label: '货品类型', type: 'select' as const, options: filterTypeOptions.value }
])

const columns = computed(() => [
  {
    prop: 'name',
    label: '货品',
    minWidth: 195,
    type: 'stack' as const,
    subFields: [
      { prop: 'code', label: '编码' },
      { prop: 'barcode', label: '条码' }
    ]
  },
  { prop: 'typeId', label: '类型', minWidth: 100, type: 'tag' as const, map: typeMap.value, fallback: '未分类' },
  { prop: 'spec', label: '规格', minWidth: 85 },
  { prop: 'unit', label: '单位', minWidth: 55 },
  { prop: 'shelfLifeDays', label: '保质期(天)', minWidth: 90, align: 'right' as const },
  { prop: 'safetyStock', label: '安全库存', minWidth: 95, align: 'right' as const, type: 'number' as const },
  { prop: 'status', label: '状态', minWidth: 70, align: 'center' as const, type: 'tag' as const, map: { 1: '启用', 0: '停用' }, fallback: '未知' },
  { prop: 'createTime', label: '创建时间', minWidth: 130, type: 'time' as const }
])

const fields = computed(() => [
  { prop: 'code', label: '货品编码', required: true, maxlength: 50 },
  { prop: 'barcode', label: '条码（多个用逗号分隔）', maxlength: 255 },
  { prop: 'name', label: '货品名称', required: true, maxlength: 100 },
  { prop: 'typeId', label: '货品类型', type: 'select' as const, options: typeOptions.value },
  { prop: 'spec', label: '规格', maxlength: 100 },
  { prop: 'unit', label: '单位', maxlength: 20 },
  { prop: 'volume', label: '体积(m³)', type: 'number' as const, precision: 4 },
  { prop: 'weight', label: '重量(kg)', type: 'number' as const, precision: 3 },
  { prop: 'shelfLifeDays', label: '保质期(天)', type: 'number' as const },
  { prop: 'safetyStock', label: '安全库存', type: 'number' as const, precision: 3, defaultValue: 0 },
  { prop: 'storageType', label: '存储条件', type: 'select' as const, options: storageTypeOptions, defaultValue: 'NORMAL' },
  { prop: 'status', label: '状态', type: 'switch' as const },
  { prop: 'remark', label: '备注', type: 'textarea' as const, maxlength: 255 }
])

function openBarcode(row: any) {
  const barcodes = String(row.barcode || '')
    .split(/[,，]/)
    .map(value => value.trim())
    .filter(Boolean)
  const meta = [
    typeMap.value[row.typeId] ? `类型：${typeMap.value[row.typeId]}` : '',
    row.spec ? `规格：${row.spec}` : '',
    row.unit ? `单位：${row.unit}` : ''
  ].filter(Boolean)
  barcodeDialog.value?.open({
    title: row.name || row.code,
    subtitle: row.code,
    code: row.code,
    barcode: barcodes[0] || row.code,
    meta
  })
}

onMounted(async () => {
  try {
    const res: any = await getGoodsTypeList({ name: '' })
    types.value = Array.isArray(res.data) ? res.data : []
  } finally {
    ready.value = true
  }
})
</script>
