<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="入库单号" clearable class="filter-item" @keyup.enter="handleSearch" />
        <el-select v-model="query.warehouseId" placeholder="仓库" clearable class="filter-item">
          <el-option v-for="item in warehouses" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="query.ownerId" placeholder="货主" clearable class="filter-item">
          <el-option v-for="item in owners" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="query.type" placeholder="入库类型" clearable class="filter-item">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable class="filter-item">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
        <div class="wms-toolbar-right">
          <el-button type="primary" @click="openCreate">新建入库单</el-button>
        </div>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small" row-key="id">
        <el-table-column prop="code" label="入库单号" width="170" />
        <el-table-column label="仓库" min-width="120">
          <template #default="{ row }">{{ warehouseMap[row.warehouseId] || '' }}</template>
        </el-table-column>
        <el-table-column label="货主" min-width="120">
          <template #default="{ row }">{{ ownerMap[row.ownerId] || '' }}</template>
        </el-table-column>
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ typeMap[row.type] || row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)">{{ statusMap[row.status] || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="planNum" label="计划数量" width="90" align="right" />
        <el-table-column prop="receivedNum" label="实收数量" width="90" align="right" />
        <el-table-column label="计划到货" width="160">
          <template #default="{ row }">{{ row.planArriveTime || '' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">明细</el-button>
            <el-button v-if="row.status === 1" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="handleSubmit(row)">提交</el-button>
            <el-button v-if="row.status === 1 || row.status === 2" link type="warning" @click="handleCancel(row)">取消</el-button>
            <el-button v-if="row.status === 1 || row.status === 3" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无入库单" :image-size="80" />
        </template>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="page.current"
          v-model:page-size="page.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          background
          layout="total, sizes, prev, pager, next"
          @current-change="loadData"
          @size-change="handleSearch"
        />
      </div>
    </div>

    <el-dialog
      v-model="dialog.visible"
      :title="dialog.mode === 'create' ? '新建入库单' : '编辑入库单'"
      width="900px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="仓库" prop="warehouseId">
              <el-select v-model="form.warehouseId" placeholder="请选择仓库" class="w-full">
                <el-option v-for="item in warehouses" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="货主" prop="ownerId">
              <el-select v-model="form.ownerId" placeholder="请选择货主" class="w-full">
                <el-option v-for="item in owners" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="入库类型" prop="type">
              <el-select v-model="form.type" class="w-full">
                <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="计划到货">
              <el-date-picker
                v-model="form.planArriveTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="选择时间"
                class="w-full"
              />
            </el-form-item>
          </el-col>
          <el-col :span="16">
            <el-form-item label="备注">
              <el-input v-model="form.remark" maxlength="255" placeholder="选填" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">明细行</el-divider>
        <el-table :data="form.lists" border size="small">
          <el-table-column label="货品" min-width="220">
            <template #default="{ row }">
              <el-select v-model="row.goodsId" filterable placeholder="选择货品" class="w-full">
                <el-option
                  v-for="item in goodsList"
                  :key="item.id"
                  :label="`${item.code} ${item.name}`"
                  :value="item.id"
                />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="计划数量" width="150">
            <template #default="{ row }">
              <el-input-number v-model="row.planNum" :min="1" :controls="false" class="w-full" />
            </template>
          </el-table-column>
          <el-table-column label="批次号" width="180">
            <template #default="{ row }">
              <el-input v-model="row.batchNo" maxlength="50" placeholder="选填" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80" align="center">
            <template #default="{ $index }">
              <el-button link type="danger" @click="form.lists.splice($index, 1)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-button link type="primary" class="add-line" @click="addLine">+ 添加明细行</el-button>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawer.visible" title="入库单明细" size="720px">
      <el-descriptions v-if="drawer.detail" :column="2" border size="small">
        <el-descriptions-item label="入库单号">{{ drawer.detail.code }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusMap[drawer.detail.status] }}</el-descriptions-item>
        <el-descriptions-item label="仓库">{{ warehouseMap[drawer.detail.warehouseId] }}</el-descriptions-item>
        <el-descriptions-item label="货主">{{ ownerMap[drawer.detail.ownerId] }}</el-descriptions-item>
        <el-descriptions-item label="计划到货">{{ drawer.detail.planArriveTime }}</el-descriptions-item>
        <el-descriptions-item label="计划/实收">{{ drawer.detail.planNum }} / {{ drawer.detail.receivedNum }}</el-descriptions-item>
        <el-descriptions-item label="取消原因" :span="2">{{ drawer.detail.cancelReason || '-' }}</el-descriptions-item>
      </el-descriptions>

      <el-table :data="drawer.lines" border size="small" class="detail-table">
        <el-table-column prop="goodsCode" label="货品编码" width="120" />
        <el-table-column prop="goodsName" label="货品名称" min-width="150" />
        <el-table-column prop="planNum" label="计划数量" width="90" align="right" />
        <el-table-column prop="receivedNum" label="实收数量" width="90" align="right" />
        <el-table-column prop="batchNo" label="批次号" width="130" />
      </el-table>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  addReceipt,
  cancelReceipt,
  deleteReceipt,
  getReceipt,
  getReceiptList,
  getReceiptPage,
  submitReceipt,
  updateReceipt
} from '@/module-storage-in/api/receipt'
import { getAllWarehouse } from '@/module-base/api/warehouse'
import { getAllGoodsList } from '@/module-base/api/goods'
import { getAllOwner } from '@/module-business/api/owner'

defineOptions({ name: 'ListIn' })

const typeOptions = [
  { label: '采购', value: 'PURCHASE' },
  { label: '退货', value: 'RETURN' },
  { label: '调拨', value: 'TRANSFER' },
  { label: '其他', value: 'OTHER' }
]

const typeMap: Record<string, string> = {
  PURCHASE: '采购',
  RETURN: '退货',
  TRANSFER: '调拨',
  OTHER: '其他'
}

const statusOptions = [
  { label: '新建', value: 1 },
  { label: '收货中', value: 2 },
  { label: '已取消', value: 3 },
  { label: '收货完成', value: 4 },
  { label: '上架中', value: 5 },
  { label: '上架完成', value: 6 }
]

const statusMap: Record<number, string> = {
  1: '新建',
  2: '收货中',
  3: '已取消',
  4: '收货完成',
  5: '上架中',
  6: '上架完成'
}

function statusTagType(status: number) {
  if (status === 1) return 'info'
  if (status === 2 || status === 5) return 'warning'
  if (status === 3) return 'danger'
  return 'success'
}

const warehouses = ref<any[]>([])
const owners = ref<any[]>([])
const goodsList = ref<any[]>([])

const warehouseMap = computed<Record<string, string>>(() => {
  const map: Record<string, string> = {}
  warehouses.value.forEach(item => (map[String(item.id)] = item.name))
  return map
})

const ownerMap = computed<Record<string, string>>(() => {
  const map: Record<string, string> = {}
  owners.value.forEach(item => (map[String(item.id)] = item.name))
  return map
})

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<Record<string, any>>({
  like_code: '',
  warehouseId: '',
  ownerId: '',
  type: '',
  status: ''
})

const dialog = reactive<{ visible: boolean; mode: 'create' | 'edit'; saving: boolean }>({
  visible: false,
  mode: 'create',
  saving: false
})

const drawer = reactive<{ visible: boolean; detail: any; lines: any[] }>({
  visible: false,
  detail: null,
  lines: []
})

const formRef = ref<FormInstance>()
const form = reactive<any>({
  warehouseId: '',
  ownerId: '',
  type: 'PURCHASE',
  planArriveTime: '',
  remark: '',
  lists: [] as any[]
})

const rules: FormRules = {
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  ownerId: [{ required: true, message: '请选择货主', trigger: 'change' }],
  type: [{ required: true, message: '请选择入库类型', trigger: 'change' }]
}

function buildParams() {
  const params: Record<string, any> = { current: page.current, size: page.size }
  Object.keys(query).forEach(key => {
    const value = query[key]
    params[key] = value === '' || value === null ? undefined : value
  })
  return params
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await getReceiptPage(buildParams())
    rows.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.current = 1
  loadData()
}

function handleReset() {
  Object.keys(query).forEach(key => (query[key] = ''))
  handleSearch()
}

function resetForm() {
  form.warehouseId = ''
  form.ownerId = ''
  form.type = 'PURCHASE'
  form.planArriveTime = ''
  form.remark = ''
  form.lists = [{ goodsId: '', planNum: 1, batchNo: '' }]
  form.id = undefined
}

function addLine() {
  form.lists.push({ goodsId: '', planNum: 1, batchNo: '' })
}

function openCreate() {
  dialog.mode = 'create'
  resetForm()
  dialog.visible = true
}

async function openEdit(row: any) {
  dialog.mode = 'edit'
  resetForm()
  const detail: any = (await getReceipt(row.id)).data
  form.id = detail.id
  form.warehouseId = detail.warehouseId
  form.ownerId = detail.ownerId
  form.type = detail.type
  form.planArriveTime = detail.planArriveTime
  form.remark = detail.remark
  const lines: any = (await getReceiptList(row.id)).data
  form.lists = (lines || []).map((item: any) => ({
    goodsId: item.goodsId,
    planNum: item.planNum,
    batchNo: item.batchNo
  }))
  dialog.visible = true
}

async function submitForm() {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  const lists = form.lists.filter((item: any) => item.goodsId)
  if (!lists.length) {
    ElMessage.warning('请至少添加一行货品明细')
    return
  }
  dialog.saving = true
  try {
    if (dialog.mode === 'create') {
      await addReceipt({ ...form, lists })
      ElMessage.success('入库单已创建')
    } else {
      await updateReceipt({ ...form, lists })
      ElMessage.success('入库单已修改')
    }
    dialog.visible = false
    loadData()
  } finally {
    dialog.saving = false
  }
}

async function handleSubmit(row: any) {
  try {
    await ElMessageBox.confirm(`提交入库单「${row.code}」并生成收货任务？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await submitReceipt(row.id)
  ElMessage.success('已提交')
  loadData()
}

async function handleCancel(row: any) {
  const result = await ElMessageBox.prompt('请输入取消原因', '取消入库单', {
    inputPattern: /\S+/,
    inputErrorMessage: '取消原因不能为空'
  }).catch(() => null)
  if (!result) {
    return
  }
  await cancelReceipt(row.id, result.value)
  ElMessage.success('已取消')
  loadData()
}

async function handleDelete(row: any) {
  try {
    await ElMessageBox.confirm(`确认删除「${row.code}」？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  await deleteReceipt({ id: row.id })
  ElMessage.success('已删除')
  loadData()
}

async function openDetail(row: any) {
  drawer.detail = (await getReceipt(row.id)).data
  drawer.lines = (await getReceiptList(row.id)).data || []
  drawer.visible = true
}

Promise.all([
  getAllWarehouse({}),
  getAllOwner({}),
  getAllGoodsList({})
]).then(([wh, ow, gd]: any[]) => {
  warehouses.value = wh.data || []
  owners.value = ow.data || []
  goodsList.value = gd.data || []
})

resetForm()
loadData()
</script>

<style scoped>
.filter-item {
  width: 160px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.w-full {
  width: 100%;
}

.add-line {
  margin-top: 12px;
}

.detail-table {
  margin-top: 16px;
}
</style>
