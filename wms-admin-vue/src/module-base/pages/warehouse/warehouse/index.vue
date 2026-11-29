<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-input
          v-model="query.like_code"
          placeholder="仓库编码"
          clearable
          class="filter-item"
          @keyup.enter="handleSearch"
        />
        <el-input
          v-model="query.like_name"
          placeholder="仓库名称"
          clearable
          class="filter-item"
          @keyup.enter="handleSearch"
        />
        <el-select v-model="query.type" placeholder="仓库类型" clearable class="filter-item">
          <el-option label="全部类型" value="" />
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="query.status" placeholder="状态" clearable class="filter-item">
          <el-option label="全部状态" value="" />
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
        <div class="wms-toolbar-right">
          <el-button type="primary" @click="openCreate">新增仓库</el-button>
        </div>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small" row-key="id">
        <el-table-column label="仓库" min-width="176">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.name">{{ row.name || '—' }}</span>
              <span class="wms-cell-sub" :title="row.code">{{ row.code || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="type" label="类型" min-width="80">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ typeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="地址" min-width="204">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="regionText(row)">{{ regionText(row) }}</span>
              <span v-if="row.address" class="wms-cell-sub" :title="row.address">{{ row.address }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="负责人" min-width="136">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.personName || ''">{{ row.personName || '未指派' }}</span>
              <span v-if="row.phone" class="wms-cell-sub" :title="row.phone">{{ row.phone }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="includedNum" label="库区数" min-width="70" align="right" />
        <el-table-column label="状态" min-width="76" align="center">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              :loading="row.__loading"
              inline-prompt
              :width="52"
              active-text="启用"
              inactive-text="停用"
              :before-change="() => confirmStatusChange(row)"
              @change="val => toggleStatus(row, Boolean(val))"
            />
          </template>
        </el-table-column>
        <el-table-column label="上架规则" min-width="112">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ putawayLabel(row.putawayStrategy) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="100">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无仓库数据" :image-size="80" />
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
      :title="dialog.mode === 'create' ? '新增仓库' : '编辑仓库'"
      width="580px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="仓库编码" prop="code">
          <el-input v-model="form.code" maxlength="50" placeholder="如 WH001" />
        </el-form-item>
        <el-form-item label="仓库名称" prop="name">
          <el-input v-model="form.name" maxlength="50" />
        </el-form-item>
        <el-form-item label="仓库类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择">
            <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="上架规则" prop="putawayStrategy">
          <el-select v-model="form.putawayStrategy" placeholder="请选择">
            <el-option v-for="item in putawayOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="省 / 市 / 区" required>
          <div class="region-row">
            <el-form-item prop="province" class="region-item">
              <el-input v-model="form.province" maxlength="10" placeholder="省" />
            </el-form-item>
            <el-form-item prop="city" class="region-item">
              <el-input v-model="form.city" maxlength="10" placeholder="市" />
            </el-form-item>
            <el-form-item prop="area" class="region-item">
              <el-input v-model="form.area" maxlength="10" placeholder="区" />
            </el-form-item>
          </div>
        </el-form-item>
        <el-form-item label="详细地址" prop="address">
          <el-input v-model="form.address" maxlength="100" />
        </el-form-item>
        <el-form-item label="面积(㎡)" prop="surface">
          <el-input-number v-model="form.surface" :min="0" :precision="2" :controls="false" class="w-full" />
        </el-form-item>
        <el-form-item label="负责人" prop="personName">
          <el-input v-model="form.personName" maxlength="10" />
        </el-form-item>
        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="form.phone" maxlength="20" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addWarehouse, updateWarehouse } from '@/module-base/api/warehouse-add'
import { changeWarehouseStatus, deleteWarehouse, getWarehousePaging } from '@/module-base/api/warehouse'

defineOptions({ name: 'Warehouse' })

interface WarehouseRow {
  id?: string
  code: string
  name: string
  type: string
  province: string
  city: string
  area: string
  address?: string
  surface?: number
  personName: string
  phone?: string
  includedNum?: number
  putawayStrategy?: string
  status: number
  remark?: string
  createTime?: string
  __loading?: boolean
}

const typeOptions = [
  { value: 'ZZ', label: '中转仓' },
  { value: 'JG', label: '加工仓' },
  { value: 'CB', label: '储备仓' },
  { value: 'LC', label: '冷藏仓' }
]

const putawayOptions = [
  { value: 'MERGE', label: '同货品合并优先' },
  { value: 'EMPTY', label: '空库位优先' },
  { value: 'CAPACITY', label: '容量优先' }
]

const loading = ref(false)
const rows = ref<WarehouseRow[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<{ like_code: string; like_name: string; type: string; status: number | '' }>({
  like_code: '',
  like_name: '',
  type: '',
  status: ''
})

const dialog = reactive<{ visible: boolean; mode: 'create' | 'edit'; saving: boolean }>({
  visible: false,
  mode: 'create',
  saving: false
})

const formRef = ref<FormInstance>()
const form = reactive<WarehouseRow>(emptyForm())

const rules: FormRules = {
  code: [{ required: true, message: '请输入仓库编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入仓库名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择仓库类型', trigger: 'change' }],
  province: [{ required: true, message: '请输入省', trigger: 'blur' }],
  city: [{ required: true, message: '请输入市', trigger: 'blur' }],
  area: [{ required: true, message: '请输入区', trigger: 'blur' }],
  personName: [{ required: true, message: '请输入负责人', trigger: 'blur' }]
}

function emptyForm(): WarehouseRow {
  return {
    code: '',
    name: '',
    type: '',
    province: '',
    city: '',
    area: '',
    address: '',
    surface: undefined,
    personName: '',
    phone: '',
    putawayStrategy: 'MERGE',
    status: 1,
    remark: ''
  }
}

function typeLabel(type: string) {
  return typeOptions.find(t => t.value === type)?.label || type
}

function putawayLabel(strategy?: string) {
  return putawayOptions.find(item => item.value === strategy)?.label || '同货品合并优先'
}

function regionText(row: WarehouseRow) {
  return [row.province, row.city, row.area].filter(Boolean).join(' / ') || '未填写地区'
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await getWarehousePaging({
      current: page.current,
      size: page.size,
      ascs: '',
      descs: '',
      like_code: query.like_code || undefined,
      like_name: query.like_name || undefined,
      type: query.type || undefined,
      status: query.status === '' ? undefined : query.status
    })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } catch {
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.current = 1
  loadData()
}

function handleReset() {
  query.like_code = ''
  query.like_name = ''
  query.type = ''
  query.status = ''
  handleSearch()
}

function openCreate() {
  dialog.mode = 'create'
  Object.assign(form, emptyForm())
  dialog.visible = true
}

function openEdit(row: WarehouseRow) {
  dialog.mode = 'edit'
  Object.assign(form, emptyForm(), {
    id: row.id,
    code: row.code,
    name: row.name,
    type: row.type,
    province: row.province,
    city: row.city,
    area: row.area,
    address: row.address || '',
    surface: row.surface,
    personName: row.personName,
    phone: row.phone || '',
    putawayStrategy: row.putawayStrategy || 'MERGE',
    status: row.status,
    remark: row.remark || ''
  })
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
  dialog.saving = true
  try {
    const payload = { ...form, location: `${form.province}${form.city}${form.area}` }
    if (dialog.mode === 'create') {
      await addWarehouse(payload)
      ElMessage.success('新增成功')
    } else {
      await updateWarehouse(payload)
      ElMessage.success('修改成功')
    }
    dialog.visible = false
    loadData()
  } catch {
    // 请求层已提示失败原因，保留弹窗让用户修正
  } finally {
    dialog.saving = false
  }
}

async function confirmStatusChange(row: WarehouseRow) {
  const enabled = row.status !== 1
  try {
    await ElMessageBox.confirm(
      `确认${enabled ? '启用' : '停用'}仓库「${row.name}」？${enabled ? '' : '停用后该仓库不可继续作业。'}`,
      '提示',
      { type: 'warning', confirmButtonText: enabled ? '启用' : '停用', cancelButtonText: '取消' }
    )
    return true
  } catch {
    return false
  }
}

async function toggleStatus(row: WarehouseRow, enabled: boolean) {
  row.__loading = true
  try {
    await changeWarehouseStatus({ id: row.id, status: enabled ? 1 : 0 })
    row.status = enabled ? 1 : 0
    ElMessage.success(enabled ? '已启用' : '已停用')
  } catch {
    // 请求层已提示失败原因，状态保持原值
  } finally {
    row.__loading = false
  }
}

async function handleDelete(row: WarehouseRow) {
  if (!row.id) {
    return
  }
  if (Number(row.includedNum || 0) > 0) {
    ElMessage.warning('该仓库下还有库区，请先删除库区后再删除仓库')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除仓库「${row.name}」？`, '提示', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deleteWarehouse({ id: row.id })
  } catch {
    return
  }
  ElMessage.success('已删除')
  if (rows.value.length === 1 && page.current > 1) {
    page.current -= 1
  }
  loadData()
}

loadData()
</script>

<style scoped>
.region-row {
  display: flex;
  gap: var(--space-2);
  width: 100%;
}

.region-item {
  flex: 1;
  margin-bottom: 0;
}
</style>

