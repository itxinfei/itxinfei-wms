<template>
  <SimpleCrud
    title="货主"
    :page-api="getOwnerList"
    :add-api="addOwner"
    :update-api="updateOwner"
    :delete-api="deleteOwner"
    :columns="columns"
    :fields="fields"
    dialog-width="600px"
  />
</template>

<script setup lang="ts">
import SimpleCrud from '@/components/simple-crud/index.vue'
import { addOwner, deleteOwner, getOwnerList, updateOwner } from '@/module-business/api/owner'

defineOptions({ name: 'GoodsOwner' })

const columns = [
  { prop: 'code', label: '货主编码', width: 130 },
  { prop: 'name', label: '货主名称', minWidth: 160 },
  { prop: 'personName', label: '联系人', width: 110 },
  { prop: 'phone', label: '联系电话', width: 130 },
  { prop: 'address', label: '地址', minWidth: 180 },
  { prop: 'settleType', label: '结算方式', width: 110 },
  { prop: 'status', label: '状态', width: 90, align: 'center' as const, type: 'tag' as const, map: { 1: '启用', 0: '停用' } },
  { prop: 'createTime', label: '创建时间', width: 160, type: 'time' as const }
]

const fields = [
  { prop: 'code', label: '货主编码', required: true, maxlength: 50 },
  { prop: 'name', label: '货主名称', required: true, maxlength: 100 },
  { prop: 'personName', label: '联系人', maxlength: 50 },
  { prop: 'phone', label: '联系电话', maxlength: 20 },
  { prop: 'address', label: '地址', maxlength: 255 },
  { prop: 'settleType', label: '结算方式', maxlength: 50 },
  { prop: 'status', label: '状态', type: 'switch' as const },
  { prop: 'remark', label: '备注', type: 'textarea' as const, maxlength: 255 }
]
</script>
