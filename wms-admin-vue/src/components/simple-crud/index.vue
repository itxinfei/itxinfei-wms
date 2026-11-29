<template>
  <div class="wms-page">
    <div class="wms-panel">
      <div class="wms-toolbar">
        <template v-for="filter in filters" :key="filter.prop">
          <el-input
            v-if="filter.type === 'input'"
            v-model="query[filter.prop]"
            :placeholder="filter.placeholder || filter.label"
            clearable
            class="filter-item"
            @keyup.enter="handleSearch"
          />
          <el-select
            v-else-if="filter.type === 'select'"
            v-model="query[filter.prop]"
            :placeholder="filter.placeholder || filter.label"
            clearable
            class="filter-item"
          >
            <el-option
              v-for="option in filter.options || []"
              :key="String(option.value)"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </template>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
        <div class="wms-toolbar-right">
          <slot name="toolbar" />
          <el-button v-if="addApi" type="primary" @click="openCreate">{{ addText }}</el-button>
        </div>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small" row-key="id">
        <el-table-column
          v-for="column in columns"
          :key="column.prop"
          :prop="column.prop"
          :label="column.label"
          :width="column.width"
          :min-width="column.minWidth"
          :align="column.align || 'left'"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <div v-if="column.type === 'stack'" class="wms-cell-stack">
              <span class="wms-cell-main" :title="String(plainText(row[column.prop]))">{{ plainText(row[column.prop]) }}</span>
              <span v-if="stackSubText(column, row)" class="wms-cell-sub" :title="stackSubText(column, row)">
                {{ stackSubText(column, row) }}
              </span>
            </div>
            <el-tag v-else-if="column.type === 'tag'" size="small" effect="plain">
              {{ tagText(column, row[column.prop]) }}
            </el-tag>
            <span v-else-if="column.type === 'time'">{{ formatTime(row[column.prop]) }}</span>
            <el-tag
              v-else-if="column.type === 'status' && column.statusMap"
              size="small"
              effect="plain"
              :type="statusTagType(column, row[column.prop])"
            >
              {{ statusText(column, row[column.prop]) }}
            </el-tag>
            <div v-else-if="column.type === 'status'" class="status-toggle">
              <el-switch
                :model-value="row[column.prop] === 1"
                :loading="row.__loading"
                @change="val => toggleStatus(row, Boolean(val))"
              />
              <span>{{ row[column.prop] === 1 ? '启用' : '停用' }}</span>
            </div>
            <span v-else>{{ displayText(column, row[column.prop]) }}</span>
          </template>
        </el-table-column>
        <el-table-column
          v-if="updateApi || deleteApi || $slots['row-actions']"
          label="操作"
          :width="actionsWidth"
          :fixed="actionsFixed ? 'right' : undefined"
        >
          <template #default="{ row }">
            <slot name="row-actions" :row="row" />
            <el-button v-if="updateApi" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="deleteApi" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty :description="emptyText" :image-size="80" />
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
      :title="dialog.mode === 'create' ? `新增${title}` : `编辑${title}`"
      :width="dialogWidth"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div class="crud-dialog-body">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
          <el-form-item v-for="field in fields" :key="field.prop" :label="field.label" :prop="field.prop">
            <el-input
              v-if="!field.type || field.type === 'input'"
              v-model="form[field.prop]"
              :maxlength="field.maxlength"
              :placeholder="field.placeholder || ''"
            />
            <el-input-number
              v-else-if="field.type === 'number'"
              v-model="form[field.prop]"
              :min="0"
              :precision="field.precision ?? 0"
              :controls="false"
              class="w-full"
            />
            <el-input
              v-else-if="field.type === 'textarea'"
              v-model="form[field.prop]"
              type="textarea"
              :rows="2"
              :maxlength="field.maxlength"
              show-word-limit
            />
            <el-select
              v-else-if="field.type === 'select'"
              v-model="form[field.prop]"
              :placeholder="field.placeholder || '请选择'"
              :disabled="isFieldDisabled(field)"
              :filterable="field.filterable"
              :allow-create="field.allowCreate"
              :default-first-option="field.allowCreate"
              class="w-full"
              @change="value => field.onChange?.(value, form)"
            >
              <el-option
                v-for="option in fieldOptions(field)"
                :key="String(option.value)"
                :label="option.label"
                :value="option.value"
                :disabled="option.disabled"
              />
            </el-select>
            <el-switch
              v-else-if="field.type === 'switch'"
              v-model="form[field.prop]"
              :active-value="1"
              :inactive-value="0"
              active-text="启用"
              inactive-text="停用"
            />
            <slot
              v-else-if="field.type === 'slot'"
              :name="`field-${field.prop}`"
              :form="form"
              :field="field"
            />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'

export interface CrudStatusOption {
  label: string
  type?: 'success' | 'info' | 'warning' | 'danger' | 'primary'
}

export interface CrudColumn {
  prop: string
  label: string
  width?: number
  minWidth?: number
  align?: 'left' | 'center' | 'right'
  type?: 'text' | 'tag' | 'time' | 'status' | 'stack'
  map?: Record<string, string>
  fallback?: string
  statusMap?: Record<string, CrudStatusOption>
  /** type=stack 时显示在主信息下方的副字段 */
  subFields?: Array<{ prop: string; label?: string }>
  subSeparator?: string
}

export interface CrudOption {
  label: string
  value: any
  disabled?: boolean
}

export interface CrudFilter {
  prop: string
  label: string
  placeholder?: string
  type: 'input' | 'select'
  options?: CrudOption[]
}

export interface CrudField {
  prop: string
  label: string
  type?: 'input' | 'number' | 'select' | 'switch' | 'textarea' | 'slot'
  /** 静态选项，或按当前表单动态计算（用于厂商切换后的模型列表） */
  options?: CrudOption[] | ((form: Record<string, any>) => CrudOption[])
  placeholder?: string
  maxlength?: number
  precision?: number
  required?: boolean
  defaultValue?: any
  disabled?: boolean | ((form: Record<string, any>) => boolean)
  filterable?: boolean
  allowCreate?: boolean
  onChange?: (value: any, form: Record<string, any>) => void
}

const props = withDefaults(
  defineProps<{
    title: string
    pageApi: (params: any) => Promise<any>
    addApi?: (data: any) => Promise<any>
    updateApi?: (data: any) => Promise<any>
    deleteApi?: (params: any) => Promise<any>
    /** 返回提示文案则阻止删除，返回空值放行 */
    beforeDelete?: (row: any) => string | null
    statusApi?: (row: any, enabled: boolean) => Promise<any>
    columns: CrudColumn[]
    fields: CrudField[]
    filters?: CrudFilter[]
    dialogWidth?: string
    addText?: string
    /** 操作列默认不冻结，列宽预算不够时先减列，不用 fixed 遮内容 */
    actionsFixed?: boolean
    actionsWidth?: number
  }>(),
  {
    filters: () => [
      { prop: 'like_code', label: '编码', type: 'input' as const },
      { prop: 'like_name', label: '名称', type: 'input' as const }
    ],
    dialogWidth: '560px',
    addText: '新增',
    actionsFixed: false,
    actionsWidth: 160
  }
)
const emptyText = computed(() =>
  props.addApi ? `暂无数据，点击右上角“${props.addText}”` : '暂无数据，请调整筛选条件'
)

const loading = ref(false)
const rows = ref<any[]>([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive<Record<string, any>>({})

props.filters.forEach(filter => {
  query[filter.prop] = ''
})

const dialog = reactive<{ visible: boolean; mode: 'create' | 'edit'; saving: boolean }>({
  visible: false,
  mode: 'create',
  saving: false
})

const formRef = ref<FormInstance>()
const form = reactive<Record<string, any>>({})

const rules = computed<FormRules>(() => {
  const result: FormRules = {}
  props.fields.forEach(field => {
    if (field.required) {
      result[field.prop] = [
        {
          required: true,
          message: `请填写${field.label}`,
          trigger: field.type === 'select' || field.type === 'switch' ? 'change' : 'blur'
        }
      ]
    }
  })
  return result
})

function isFieldDisabled(field: CrudField) {
  return typeof field.disabled === 'function' ? field.disabled(form) : Boolean(field.disabled)
}

function fieldOptions(field: CrudField) {
  if (typeof field.options === 'function') {
    return field.options(form)
  }
  return field.options || []
}

function tagText(column: CrudColumn, value: any) {
  if (value === null || value === undefined || value === '') {
    return column.fallback ?? '—'
  }
  return column.map?.[String(value)] ?? column.fallback ?? '—'
}

function plainText(value: any) {
  return value === null || value === undefined || value === '' ? '—' : value
}

function displayText(column: CrudColumn, value: any) {
  if (value === null || value === undefined || value === '') {
    return column.fallback ?? '—'
  }
  if (column.map) {
    return column.map[String(value)] ?? column.fallback ?? '—'
  }
  return value
}

function stackSubText(column: CrudColumn, row: any) {
  const parts = (column.subFields || [])
    .map(field => {
      const value = plainText(row[field.prop])
      if (value === '—') {
        return ''
      }
      return field.label ? `${field.label} ${value}` : String(value)
    })
    .filter(Boolean)
  return parts.join(column.subSeparator || '，')
}

function formatTime(value?: string) {
  return value ? value.slice(0, 16).replace('T', ' ') : '—'
}

function statusText(column: CrudColumn, value: any) {
  return column.statusMap?.[String(value)]?.label ?? String(value)
}

function statusTagType(column: CrudColumn, value: any) {
  return column.statusMap?.[String(value)]?.type ?? 'info'
}

function buildParams() {
  const params: Record<string, any> = { current: page.current, size: page.size }
  props.filters.forEach(filter => {
    const value = query[filter.prop]
    params[filter.prop] = value === '' || value === null ? undefined : value
  })
  return params
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await props.pageApi(buildParams())
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } catch {
    // 请求层已统一提示失败原因，这里只避免 Promise 拒绝冒泡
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
  props.filters.forEach(filter => {
    query[filter.prop] = filter.type === 'select' ? '' : ''
  })
  handleSearch()
}

function openCreate() {
  dialog.mode = 'create'
  Object.keys(form).forEach(key => delete form[key])
  props.fields.forEach(field => {
    form[field.prop] = field.defaultValue ?? (field.type === 'switch' ? 1 : '')
  })
  dialog.visible = true
}

function openEdit(row: any) {
  dialog.mode = 'edit'
  Object.keys(form).forEach(key => delete form[key])
  props.fields.forEach(field => {
    form[field.prop] = row[field.prop] ?? (field.type === 'switch' ? 1 : '')
  })
  form.id = row.id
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
    if (dialog.mode === 'create') {
      await props.addApi?.({ ...form })
      ElMessage.success('新增成功')
    } else {
      await props.updateApi?.({ ...form })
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

async function toggleStatus(row: any, enabled: boolean) {
  if (!props.statusApi) {
    return
  }
  row.__loading = true
  try {
    await props.statusApi(row, enabled)
    row.status = enabled ? 1 : 0
    ElMessage.success(enabled ? '已启用' : '已停用')
  } catch {
    // 请求层已提示失败原因，状态保持原值
  } finally {
    row.__loading = false
  }
}

async function handleDelete(row: any) {
  const blocked = props.beforeDelete?.(row)
  if (blocked) {
    ElMessage.warning(blocked)
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除「${row.name || row.code}」？`, '提示', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await props.deleteApi?.({ id: row.id })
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
defineExpose({ reload: loadData })
</script>

<style scoped>
.crud-dialog-body {
  max-height: 60vh;
  overflow-x: clip;
  overflow-y: auto;
  padding-right: var(--space-1);
}

.status-toggle {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-1);
}

.status-toggle span {
  font-size: var(--font-12);
  color: var(--wms-text-secondary);
}
</style>

