<template>
  <SimpleCrud
    title="货品类型"
    :page-api="getGoodsType"
    :add-api="addGoodsType"
    :update-api="updateGoodsType"
    :delete-api="deleteGoodsType"
    :columns="columns"
    :fields="fields"
  />
</template>

<script setup lang="ts">
import SimpleCrud from '@/components/simple-crud/index.vue'
import { addGoodsType, deleteGoodsType, getGoodsType, updateGoodsType } from '@/module-base/api/goods'

defineOptions({ name: 'GoodsType' })

const columns = [
  { prop: 'code', label: '类型编码', width: 200 },
  { prop: 'name', label: '类型名称', minWidth: 220 },
  {
    prop: 'allocationStrategy',
    label: '出库分配',
    width: 130,
    type: 'tag' as const,
    map: { FIFO: '先进先出', FEFO: '效期优先' },
    fallback: '跟随货主'
  },
  { prop: 'status', label: '状态', width: 90, align: 'center' as const, type: 'tag' as const, map: { 1: '启用', 0: '停用' } },
  { prop: 'createTime', label: '创建时间', width: 160, type: 'time' as const }
]

const fields = [
  { prop: 'code', label: '类型编码', required: true, maxlength: 50 },
  { prop: 'name', label: '类型名称', required: true, maxlength: 50 },
  {
    prop: 'allocationStrategy',
    label: '出库分配',
    type: 'select' as const,
    placeholder: '跟随货主',
    options: [
      { label: '跟随货主', value: '' },
      { label: '效期优先（FEFO）', value: 'FEFO' },
      { label: '先进先出（FIFO）', value: 'FIFO' }
    ]
  },
  { prop: 'status', label: '状态', type: 'switch' as const },
  { prop: 'remark', label: '备注', type: 'textarea' as const, maxlength: 255 }
]
</script>
