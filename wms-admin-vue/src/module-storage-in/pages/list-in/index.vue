<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input v-model="query.like_code" placeholder="入库单号" clearable class="filter-md" @keyup.enter="handleSearch" />
        <el-select v-model="query.warehouseId" placeholder="仓库" clearable class="filter-md">
          <el-option v-for="item in warehouses" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="query.ownerId" placeholder="货主" clearable class="filter-md">
          <el-option v-for="item in owners" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="query.type" placeholder="入库类型" clearable class="filter-sm">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
        <div class="wms-toolbar-right">
          <el-button type="primary" @click="openCreate">新建入库单</el-button>
        </div>
      </div>
      <DocumentStageFilter
        v-model="query.status"
        :options="statusOptions"
        :counts="statusCounts"
        :total="total"
        @change="handleStageChange"
      />
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small" row-key="id">
        <el-table-column prop="code" label="入库单号" width="140" show-overflow-tooltip />
        <el-table-column label="仓库" min-width="135" show-overflow-tooltip>
          <template #default="{ row }">{{ warehouseMap[row.warehouseId] || '—' }}</template>
        </el-table-column>
        <el-table-column label="货主" min-width="135" show-overflow-tooltip>
          <template #default="{ row }">{{ ownerMap[row.ownerId] || '—' }}</template>
        </el-table-column>
        <el-table-column label="类型" width="68">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ typeMap[row.type] || row.type || '—' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)">{{ statusMap[row.status] || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="planNum" label="计划数量" width="76" align="right" />
        <el-table-column prop="receivedNum" label="实收数量" width="76" align="right" />
        <el-table-column label="计划到货" width="126">
          <template #default="{ row }">{{ fmtTime(row.planArriveTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="175">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">明细</el-button>
            <el-button v-if="row.status === 1" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="handleSubmit(row)">提交</el-button>
            <el-button v-if="row.status === 1 || row.status === 2" link type="danger" @click="handleCancel(row)">取消</el-button>
            <el-button v-if="row.status === 1 || row.status === 3" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="没有符合条件的入库单" :image-size="80" />
        </template>
      </el-table>

      <div class="wms-pager">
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
      width="min(960px, 94%)"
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
        <div class="line-toolbar">
          <el-button size="small" :loading="importing" @click="triggerImport">导入 Excel</el-button>
          <input
            ref="importInput"
            type="file"
            accept=".xlsx,.xls"
            class="hidden-input"
            @change="handleImportFile"
          />
          <span class="import-tip">
            表头需含「货品编码」「计划数量」，可选「批次号」「生产日期」「过期日期」「备注」
          </span>
        </div>
        <el-table :data="form.lists" border size="small">
          <el-table-column label="货品" min-width="180">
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
          <el-table-column label="计划数量" width="90">
            <template #default="{ row }">
              <el-input-number v-model="row.planNum" :min="1" :controls="false" class="w-full" />
            </template>
          </el-table-column>
          <el-table-column label="批次号" width="110">
            <template #default="{ row }">
              <el-input v-model="row.batchNo" maxlength="50" placeholder="选填" />
            </template>
          </el-table-column>
          <el-table-column label="生产日期" width="120">
            <template #default="{ row }">
              <el-date-picker
                v-model="row.produceDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选填"
                class="w-full"
              />
            </template>
          </el-table-column>
          <el-table-column label="过期日期" width="120">
            <template #default="{ row }">
              <el-date-picker
                v-model="row.expireDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选填"
                class="w-full"
              />
            </template>
          </el-table-column>
          <el-table-column label="备注" min-width="90">
            <template #default="{ row }">
              <el-input v-model="row.remark" maxlength="255" placeholder="选填" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="50" align="center">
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

    <el-drawer v-model="drawer.visible" title="入库单明细" size="min(920px, 94%)">
      <div class="drawer-actions">
        <el-dropdown v-if="drawer.detail" trigger="click" @command="printInbound">
          <el-button type="primary" plain>打印单据</el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="A4">A4 打印</el-dropdown-item>
              <el-dropdown-item command="A5">A5 打印</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
      <DocumentStageBar
        v-if="drawer.detail"
        :stages="drawer.stages"
        :active-index="inboundStageIndex"
        :canceled="Number(drawer.detail.status) === 3"
        :next-action="inboundNextAction"
      />
      <el-descriptions v-if="drawer.detail" :column="2" border size="small" class="detail-descriptions">
        <el-descriptions-item label="入库单号">{{ drawer.detail.code }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusMap[drawer.detail.status] || '未知' }}</el-descriptions-item>
        <el-descriptions-item label="仓库">{{ warehouseMap[drawer.detail.warehouseId] || '—' }}</el-descriptions-item>
        <el-descriptions-item label="货主">{{ ownerMap[drawer.detail.ownerId] || '—' }}</el-descriptions-item>
        <el-descriptions-item label="计划到货">{{ fmtTime(drawer.detail.planArriveTime) }}</el-descriptions-item>
        <el-descriptions-item label="计划/实收">{{ drawer.detail.planNum ?? 0 }} / {{ drawer.detail.receivedNum ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="取消原因" :span="2">{{ drawer.detail.cancelReason || '—' }}</el-descriptions-item>
      </el-descriptions>

      <el-table :data="drawer.lines" border size="small" class="detail-table">
        <el-table-column prop="goodsCode" label="货品编码" width="100" />
        <el-table-column prop="goodsName" label="货品名称" min-width="130" />
        <el-table-column prop="planNum" label="计划数量" width="80" align="right" />
        <el-table-column prop="receivedNum" label="实收数量" width="80" align="right" />
        <el-table-column prop="batchNo" label="批次号" width="105" />
        <el-table-column prop="produceDate" label="生产日期" width="100" />
        <el-table-column prop="expireDate" label="过期日期" width="100" />
        <el-table-column prop="remark" label="备注" min-width="105" show-overflow-tooltip />
      </el-table>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, h, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import DocumentStageFilter from '@/components/document-stage-filter/index.vue'
import DocumentStageBar from '@/components/document-stage-bar/index.vue'
import {
  addReceipt,
  cancelReceipt,
  deleteReceipt,
  getReceipt,
  getReceiptDetail,
  getReceiptList,
  getReceiptPage,
  getReceiptStatus,
  importReceiptPreview,
  submitReceipt,
  updateReceipt
} from '@/module-storage-in/api/receipt'
import { getAllWarehouse } from '@/module-base/api/warehouse'
import { getAllGoodsList } from '@/module-base/api/goods'
import { getAllOwner } from '@/module-business/api/owner'
import { alertDialog, confirmDialog, promptDialog } from '@/utils/dialog'
import { printDocument } from '@/utils/print-document'

defineOptions({ name: 'ListIn' })

const typeOptions = [
  { label: '采购', value: 'PURCHASE' },
  { label: '退货', value: 'RETURN' },
  { label: '调拨', value: 'TRANSFER' },
  { label: '其他', value: 'OTHER' }
]

const typeMap: Record<string, string> = {
  PURCHASE: '采购',
  采购入库: '采购',
  RETURN: '退货',
  TRANSFER: '调拨',
  OTHER: '其他'
}

const statusOptions = [
  { label: '新建', value: 1 },
  { label: '收货中', value: 2 },
  { label: '收货完成', value: 4 },
  { label: '上架中', value: 5 },
  { label: '上架完成', value: 6 },
  { label: '已取消', value: 3 }
]

const statusMap: Record<number, string> = {
  1: '新建',
  2: '收货中',
  3: '已取消',
  4: '收货完成',
  5: '上架中',
  6: '上架完成'
}

function fmtTime(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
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
const importInput = ref<HTMLInputElement>()
const importing = ref(false)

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
const statusCounts = ref<Record<string, number>>({})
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

const drawer = reactive<{ visible: boolean; detail: any; lines: any[]; stages: any[] }>({
  visible: false,
  detail: null,
  lines: [],
  stages: []
})

const inboundStageIndex = computed(() => {
  const status = Number(drawer.detail?.status)
  return [1, 2, 4, 5, 6].indexOf(status)
})

const inboundNextAction = computed(() => {
  const status = Number(drawer.detail?.status)
  if (status === 1) return '提交入库单，生成收货任务'
  if (status === 2) return '继续收货，全部完成后生成上架任务'
  if (status === 4) return '分配库位并完成上架'
  if (status === 5) return '继续上架，全部完成后库存转为可用'
  if (status === 3) return '单据已取消，不可继续作业'
  return ''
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

function buildCountParams() {
  return {
    code: query.like_code || undefined,
    warehouseId: query.warehouseId || undefined,
    ownerId: query.ownerId || undefined,
    type: query.type || undefined
  }
}

async function loadStatusCounts() {
  try {
    const res: any = await getReceiptStatus(buildCountParams())
    statusCounts.value = res.data || {}
  } catch {
    statusCounts.value = {}
  }
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await getReceiptPage(buildParams())
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } finally {
    loading.value = false
  }
}

async function refresh() {
  await Promise.all([loadData(), loadStatusCounts()])
}

function handleSearch() {
  page.current = 1
  refresh()
}

function handleStageChange() {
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
  form.lists = [{ goodsId: '', planNum: 1, batchNo: '', produceDate: '', expireDate: '', remark: '' }]
  form.id = undefined
}

function addLine() {
  form.lists.push({ goodsId: '', planNum: 1, batchNo: '', produceDate: '', expireDate: '', remark: '' })
}

function triggerImport() {
  if (importInput.value) {
    importInput.value.value = ''
    importInput.value.click()
  }
}

function appendImportedRows(rows: any[]) {
  form.lists = form.lists.filter((item: any) => item.goodsId)
  const index = new Map<string, any>()
  form.lists.forEach((item: any) => {
    index.set(`${item.goodsId}|${item.batchNo || ''}`, item)
  })
  rows.forEach((row: any) => {
    const key = `${row.goodsId}|${row.batchNo || ''}`
    const existing = index.get(key)
    if (existing) {
      existing.planNum = Number(existing.planNum || 0) + Number(row.planNum || 0)
      return
    }
    const line = {
      goodsId: row.goodsId,
      planNum: Number(row.planNum) || 1,
      batchNo: row.batchNo || '',
      produceDate: row.produceDate || '',
      expireDate: row.expireDate || '',
      remark: row.remark || ''
    }
    form.lists.push(line)
    index.set(key, line)
  })
}

async function handleImportFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) {
    return
  }
  if (!/\.(xlsx|xls)$/i.test(file.name)) {
    ElMessage.warning('请选择 xlsx/xls 格式的 Excel 文件')
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.warning('文件不能超过 10MB')
    return
  }
  importing.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    const res: any = await importReceiptPreview(formData)
    const data = res.data || {}
    const validRows: any[] = data.rows || []
    const errors: string[] = data.errors || []
    if (validRows.length) {
      appendImportedRows(validRows)
    }
    if (errors.length) {
      const lines = [
        `成功导入 ${validRows.length} 行，失败 ${errors.length} 行`,
        ...errors
      ]
      await alertDialog(
        h('div', { class: 'import-error-list' }, lines.map(text => h('div', text))),
        '导入结果',
        { type: 'warning' }
      )
    } else {
      ElMessage.success(`成功导入 ${validRows.length} 行明细`)
    }
  } finally {
    importing.value = false
  }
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
    batchNo: item.batchNo,
    produceDate: item.produceDate || '',
    expireDate: item.expireDate || '',
    remark: item.remark || ''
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
    await refresh()
  } finally {
    dialog.saving = false
  }
}

async function handleSubmit(row: any) {
  if (!(await confirmDialog(`提交入库单「${row.code}」并生成收货任务？`))) {
    return
  }
  await submitReceipt(row.id)
  ElMessage.success('已提交')
  await refresh()
}

async function handleCancel(row: any) {
  const value = await promptDialog('请输入取消原因', '取消入库单', {
    inputPattern: /\S+/,
    inputErrorMessage: '取消原因不能为空'
  })
  if (value === null) {
    return
  }
  await cancelReceipt(row.id, value)
  ElMessage.success('已取消')
  await refresh()
}

async function handleDelete(row: any) {
  if (!(await confirmDialog(`确认删除「${row.code}」？`))) {
    return
  }
  await deleteReceipt({ id: row.id })
  ElMessage.success('已删除')
  await refresh()
}

async function openDetail(row: any) {
  const detail: any = (await getReceiptDetail(row.id)).data || {}
  drawer.detail = detail.header || detail
  drawer.lines = detail.lists || detail.idList || []
  drawer.stages = detail.stages || []
  drawer.visible = true
}

function printInbound(paper: 'A4' | 'A5' = 'A4') {
  try {
    const detail = drawer.detail || {}
    const planTotal = drawer.lines.reduce((sum: number, row: any) => sum + Number(row.planNum || 0), 0)
    const receivedTotal = drawer.lines.reduce((sum: number, row: any) => sum + Number(row.receivedNum || 0), 0)
    printDocument({
      title: '入库单',
      code: detail.code,
      paper,
      meta: [
        { label: '仓库', value: warehouseMap.value[detail.warehouseId] || '—' },
        { label: '货主', value: ownerMap.value[detail.ownerId] || '—' },
        { label: '入库类型', value: typeMap[detail.type] || detail.type || '—' },
        { label: '状态', value: statusMap[detail.status] || '—' },
        { label: '计划到货', value: fmtTime(detail.planArriveTime) },
        { label: '创建时间', value: fmtTime(detail.createTime) }
      ],
      columns: [
        { key: 'index', label: '#', align: 'center', width: '4%' },
        { key: 'goodsCode', label: '货品编码', width: '18%' },
        { key: 'goodsName', label: '货品名称', width: '13%' },
        { key: 'planNum', label: '计划数量', align: 'right', width: '10%' },
        { key: 'receivedNum', label: '实收数量', align: 'right', width: '10%' },
        { key: 'batchNo', label: '批次', width: '11%' },
        { key: 'produceDate', label: '生产日期', align: 'center', width: '12%' },
        { key: 'expireDate', label: '过期日期', align: 'center', width: '12%' },
        { key: 'remark', label: '备注', width: '10%' }
      ],
      rows: drawer.lines.map((row: any, index: number) => ({ ...row, index: index + 1 })),
      totals: [
        { label: '计划合计', value: planTotal },
        { label: '实收合计', value: receivedTotal },
        { label: '差异合计', value: planTotal - receivedTotal }
      ],
      remark: detail.remark,
      signatures: ['制单', '收货人', '质检', '仓管']
    })
  } catch (error: any) {
    ElMessage.error(error?.message || '打印失败')
  }
}

Promise.all([
  getAllWarehouse({}),
  getAllOwner({}),
  getAllGoodsList({ status: 1 })
]).then(([wh, ow, gd]: any[]) => {
  warehouses.value = wh.data || []
  owners.value = ow.data || []
  goodsList.value = gd.data || []
})

resetForm()
refresh()
</script>

<style scoped>
.drawer-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: var(--space-3);
}

.add-line {
  margin-top: var(--space-3);
}

.line-toolbar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-bottom: var(--space-2);
}

.import-tip {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.hidden-input {
  display: none;
}

.import-error-list {
  max-height: 300px;
  overflow: auto;
  line-height: 1.8;
}

.detail-table {
  margin-top: var(--space-4);
}

.detail-descriptions {
  margin-top: var(--space-3);
}
</style>

