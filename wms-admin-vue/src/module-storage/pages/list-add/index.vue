<template>
  <div class="wms-page">
    <div class="wms-panel">
      <el-form :model="form" label-width="96px" class="form-grid">
        <el-form-item label="仓库" required>
          <el-select v-model="form.warehouseId" placeholder="请选择仓库" filterable class="w-full" @change="onWarehouse">
            <el-option v-for="i in warehouses" :key="i.id" :label="i.name" :value="i.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="货主" required>
          <el-select v-model="form.ownerId" placeholder="请选择货主" filterable class="w-full">
            <el-option v-for="i in owners" :key="i.id" :label="i.name" :value="i.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="库区">
          <el-select v-model="form.areaId" placeholder="全部库区" clearable filterable class="w-full">
            <el-option v-for="i in areas" :key="i.id" :label="i.name" :value="i.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="盘点类型">
          <el-select v-model="form.type" class="w-full">
            <el-option label="计划盘点" value="计划盘点" /><el-option label="临时盘点" value="临时盘点" />
          </el-select>
        </el-form-item>
        <el-form-item label="盘点维度">
          <el-select v-model="form.dimension" class="w-full">
            <el-option label="货主维度" value="货主维度" /><el-option label="库位维度" value="库位维度" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划时间">
          <el-date-picker v-model="form.planCheckTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="选择计划时间" class="w-full" />
        </el-form-item>
        <el-form-item label="盲盘模式">
          <el-switch v-model="form.blind" :disabled="Boolean(checkId)" active-text="开启" inactive-text="关闭" />
          <span class="hint">{{ checkId ? '盘点单已创建，盲盘设置不再变更' : '开启后任务提交前不显示账面数量' }}</span>
        </el-form-item>
        <el-form-item label="备注" class="span-2"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
    </div>

    <div v-if="checkId" class="wms-panel">
      <div class="wms-toolbar"><span class="wms-section-title">选择盘点库存</span>
        <span class="hint">已选 {{ selected.length }} 条</span>
        <div class="wms-toolbar-right"><el-button type="primary" :disabled="!selected.length" @click="addStocks">加入盘点清单</el-button></div>
      </div>
      <el-table v-loading="stockLoading" :data="stocks" border size="small" max-height="420" @selection-change="v => selected = v">
        <el-table-column type="selection" width="45" />
        <el-table-column prop="locationCode" label="库位" width="120" />
        <el-table-column prop="goodsCode" label="货品编码" width="140" />
        <el-table-column prop="goodsName" label="货品名称" min-width="160" />
        <el-table-column prop="batchNo" label="批次" width="120" />
        <el-table-column prop="total" label="库存数量" width="100" align="right" />
        <el-table-column prop="free" label="可用数量" width="100" align="right" />
      </el-table>
    </div>

    <div class="wms-panel wms-form-footer">
      <el-button @click="router.back()">返回</el-button>
      <el-button v-if="!checkId" type="primary" :loading="saving" @click="createCheck">保存并选择库存</el-button>
      <el-button v-else type="success" @click="router.push(`/check/detail/${checkId}`)">完成，查看盘点单</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request_1'

defineOptions({ name: 'CheckCreate' })
const router = useRouter()
const saving = ref(false)
const stockLoading = ref(false)
const checkId = ref<any>('')
const warehouses = ref<any[]>([])
const owners = ref<any[]>([])
const areas = ref<any[]>([])
const stocks = ref<any[]>([])
const selected = ref<any[]>([])
const form = reactive<any>({ warehouseId: '', ownerId: '', areaId: '', type: '计划盘点', dimension: '货主维度', planCheckTime: '', blind: false, remark: '' })

async function loadMaster() {
  const [w, o] = await Promise.all([
    request({ url: '/warehouse/list', method: 'get' }),
    request({ url: '/owner/list', method: 'get' })
  ])
  warehouses.value = w.data || []
  owners.value = o.data || []
}
async function onWarehouse(id: any) {
  form.areaId = ''
  areas.value = []
  if (!id) return
  const res: any = await request({ url: `/area/list`, method: 'get', params: { warehouseId: id } })
  areas.value = res.data || []
}
async function createCheck() {
  if (!form.warehouseId || !form.ownerId) return ElMessage.warning('请选择仓库和货主')
  saving.value = true
  try {
    const res: any = await request({ url: '/check', method: 'post', data: form })
    checkId.value = res.data.id
    ElMessage.success(`盘点单已创建：${res.data.code}`)
    loadStocks()
  } finally { saving.value = false }
}
async function loadStocks() {
  stockLoading.value = true
  try {
    const res: any = await request({ url: '/stock/page', method: 'get',
      params: { current: 1, size: 500, warehouseId: form.warehouseId, ownerId: form.ownerId, areaId: form.areaId || undefined, status: 1 } })
    stocks.value = res.data?.records || []
  } finally { stockLoading.value = false }
}
async function addStocks() {
  const res: any = await request({ url: '/checkList/batch', method: 'post',
    data: { masterId: checkId.value, stockIds: selected.value.map(i => i.id) } })
  ElMessage.success(`已加入 ${res.data.added} 条，跳过重复 ${res.data.skipped} 条`)
  selected.value = []
  loadStocks()
}
onMounted(loadMaster)
</script>

<style scoped>
.form-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 var(--space-6); }
.span-2 { grid-column: span 2; }
.hint { font-size: var(--font-12); color: var(--wms-text-secondary); }
</style>
