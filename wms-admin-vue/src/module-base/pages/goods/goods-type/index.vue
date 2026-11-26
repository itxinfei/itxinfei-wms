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
  { prop: 'code', label: '类型编码', width: 220 },
  { prop: 'name', label: '类型名称', minWidth: 260 },
  { prop: 'status', label: '状态', width: 90, align: 'center' as const, type: 'tag' as const, map: { 1: '启用', 0: '停用' } },
  { prop: 'createTime', label: '创建时间', width: 160, type: 'time' as const }
]

const fields = [
  { prop: 'code', label: '类型编码', required: true, maxlength: 50 },
  { prop: 'name', label: '类型名称', required: true, maxlength: 50 },
  { prop: 'status', label: '状态', type: 'switch' as const },
  { prop: 'remark', label: '备注', type: 'textarea' as const, maxlength: 255 }
]
</script>
