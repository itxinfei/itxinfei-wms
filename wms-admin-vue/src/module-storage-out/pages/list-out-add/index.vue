<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="page-title">新增出库单</div>
      <el-form :model="form" label-width="96px" class="form-grid">
        <el-form-item label="仓库" required>
          <el-select v-model="form.warehouseId" placeholder="请选择仓库" filterable style="width: 100%">
            <el-option v-for="item in warehouses" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="货主" required>
          <el-select v-model="form.ownerId" placeholder="请选择货主" filterable style="width: 100%">
            <el-option v-for="item in owners" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="承运商">
          <el-select v-model="form.carrierId" placeholder="请选择承运商" clearable filterable style="width: 100%">
            <el-option v-for="item in carriers" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="出库类型">
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="销售出库" value="销售出库" />
            <el-option label="退供出库" value="退供出库" />
            <el-option label="调拨出库" value="调拨出库" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划出库">
          <el-date-picker v-model="form.planOutTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="收货人"><el-input v-model="form.receiverName" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="form.receiverPhone" /></el-form-item>
        <el-form-item label="收货地址" class="span-2"><el-input v-model="form.receiverAddress" /></el-form-item>
        <el-form-item label="备注" class="span-2"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
    </div>

    <div class="wms-panel">
      <div class="wms-toolbar"><span class="page-title">出库明细</span>
        <div class="wms-toolbar-right"><el-button type="primary" plain @click="addRow">添加明细</el-button></div>
      </div>
      <el-table :data="form.lists" border size="small">
        <el-table-column type="index" label="#" width="50" />
        <el-table-column label="货品" min-width="220">
          <template #default="{ row }">
            <el-select v-model="row.goodsId" placeholder="选择货品" filterable style="width: 100%" @change="(id: any) => onGoodsChange(row, id)">
              <el-option v-for="g in goods" :key="g.id" :label="`${g.code} ${g.name}`" :value="g.id" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="数量" width="150">
          <template #default="{ row }"><el-input-number v-model="row.outboundNum" :min="0.001" :precision="3" :controls="false" style="width: 100%" /></template>
        </el-table-column>
        <el-table-column label="备注" min-width="160">
          <template #default="{ row }"><el-input v-model="row.remark" /></template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ $index }"><el-button link type="danger" @click="form.lists.splice($index, 1)">删除</el-button></template>
        </el-table-column>
      </el-table>
    </div>

    <div class="wms-panel footer">
      <el-button @click="router.back()">返回</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存出库单</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'

defineOptions({ name: 'OutboundCreate' })
const router = useRouter()
const saving = ref(false)
const warehouses = ref<any[]>([])
const owners = ref<any[]>([])
const carriers = ref<any[]>([])
const goods = ref<any[]>([])
const form = reactive<any>({
  warehouseId: '', ownerId: '', carrierId: '', type: '销售出库',
  planOutTime: '', receiverName: '', receiverPhone: '', receiverAddress: '', remark: '',
  lists: []
})
function addRow() { form.lists.push({ goodsId: '', goodsCode: '', goodsName: '', outboundNum: 1, remark: '' }) }
function onGoodsChange(row: any, id: any) {
  const g = goods.value.find(i => i.id === id)
  row.goodsCode = g?.code || ''
  row.goodsName = g?.name || ''
}
async function loadMaster() {
  const [w, o, c, g] = await Promise.all([
    request({ url: '/warehouse/list', method: 'get' }),
    request({ url: '/owner/list', method: 'get' }),
    request({ url: '/carrier/list', method: 'get' }),
    request({ url: '/goods/pageDetail', method: 'get', params: { current: 1, size: 500 } })
  ])
  warehouses.value = w.data || []
  owners.value = o.data || []
  carriers.value = c.data || []
  goods.value = (g.data?.records || []).filter((i: any) => i.logicDel !== 0)
}
async function submit() {
  if (!form.warehouseId || !form.ownerId) return ElMessage.warning('请选择仓库和货主')
  if (!form.lists.length) return ElMessage.warning('请至少添加一条出库明细')
  if (form.lists.some((i: any) => !i.goodsId || !i.outboundNum || i.outboundNum <= 0)) return ElMessage.warning('明细货品和数量必须填写')
  saving.value = true
  try {
    const res: any = await request({ url: '/outbound', method: 'post', data: form })
    ElMessage.success(`出库单已创建：${res.data.code}`)
    router.push(`/outbound/detail/${res.data.id}`)
  } finally { saving.value = false }
}
onMounted(async () => { await loadMaster(); addRow() })
</script>

<style scoped>
.form-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 24px; }
.span-2 { grid-column: span 2; }
.page-title { font-size: 15px; font-weight: 600; }
.footer { display: flex; justify-content: flex-end; gap: 8px; }
</style>
