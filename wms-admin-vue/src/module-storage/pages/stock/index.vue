<template>
  <div class="wms-page">
    <div class="wms-panel summary">
      <div class="summary-cell">
        <span class="summary-label">{{ scopeLabel }}批次</span>
        <b class="summary-value wms-num">{{ formatQty(summary.batchCount) }}</b>
      </div>
      <div class="summary-cell">
        <span class="summary-label">{{ scopeLabel }}在库</span>
        <b class="summary-value wms-num">{{ formatQty(summary.totalQty) }}</b>
      </div>
      <div class="summary-cell">
        <span class="summary-label">冻结</span>
        <b class="summary-value wms-num">{{ formatQty(summary.frozenQty) }}</b>
        <span class="summary-sub">人工 {{ formatQty(summary.manualFrozenQty) }}</span>
      </div>
      <div class="summary-cell">
        <span class="summary-label">可用</span>
        <b class="summary-value wms-num is-primary">{{ formatQty(summary.freeQty) }}</b>
      </div>
      <p class="summary-note">{{ scopeLabel }}在库批次，不是当前页</p>
    </div>

    <div class="wms-panel health">
      <span class="health-label">库龄</span>
      <span class="health-item">0–30 天 <b class="wms-num">{{ formatQty(summary.age0To30Qty) }}</b></span>
      <span class="health-item">31–60 天 <b class="wms-num">{{ formatQty(summary.age31To60Qty) }}</b></span>
      <span class="health-item">61–90 天 <b class="wms-num">{{ formatQty(summary.age61To90Qty) }}</b></span>
      <span class="health-item" :class="{ 'is-warn': Number(summary.ageOver90Qty) > 0 }">90 天以上 <b class="wms-num">{{ formatQty(summary.ageOver90Qty) }}</b></span>
      <span class="health-item" :class="{ 'is-warn': Number(summary.expiringBatches) > 0 }">30 天内到期 <b class="wms-num">{{ formatQty(summary.expiringBatches) }}</b></span>
      <span class="health-item" :class="{ 'is-danger': Number(summary.expiredBatches) > 0 }">已过期 <b class="wms-num">{{ formatQty(summary.expiredBatches) }}</b></span>
      <span class="health-item" :class="{ 'is-warn': Number(summary.zeroFreeBatches) > 0 }">零可用批次 <b class="wms-num">{{ formatQty(summary.zeroFreeBatches) }}</b></span>
      <button
        type="button"
        class="health-item health-link"
        :class="{ 'is-danger': Number(summary.belowSafetyGoods) > 0 }"
        @click="openSafety"
      >
        低于安全库存 <b class="wms-num">{{ formatQty(summary.belowSafetyGoods) }}</b>
      </button>
      <span class="health-note">按库存行建账时间分桶；低库存按可用量汇总</span>
    </div>

    <div v-if="areaAlerts.length" class="wms-panel env-alert">
      <el-icon class="env-alert-icon"><WarningFilled /></el-icon>
      <div class="env-alert-text">
        <b>{{ areaAlerts.length }} 个库区环境异常</b>
        <span>{{ areaAlertSummary }}，相关库存行已标红</span>
      </div>
      <el-button link type="primary" @click="goIotAlarm">查看报警</el-button>
    </div>

    <div class="wms-panel">
      <div class="wms-toolbar">
        <el-select v-model="query.warehouseId" placeholder="仓库" clearable filterable class="filter-md" @change="search">
          <el-option v-for="i in warehouses" :key="i.id" :label="i.name" :value="i.id" />
        </el-select>
        <el-select v-model="query.ownerId" placeholder="货主" clearable filterable class="filter-md" @change="search">
          <el-option v-for="i in owners" :key="i.id" :label="i.name" :value="i.id" />
        </el-select>
        <el-input v-model="query.like_goodsCode" placeholder="货品编码" clearable class="filter-sm" @keyup.enter="search" />
        <el-input v-model="query.like_locationCode" placeholder="库位编码" clearable class="filter-sm" @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="库存状态" clearable class="filter-xs" @change="search">
          <el-option label="正常" :value="1" />
          <el-option label="有人工冻结" :value="2" />
        </el-select>
        <el-select v-model="query.expireState" placeholder="效期状态" clearable class="filter-xs" @change="search">
          <el-option label="30 天内到期" value="expiring" />
          <el-option label="已过期" value="expired" />
        </el-select>
        <el-select v-model="query.ageRange" placeholder="库龄" clearable class="filter-xs" @change="search">
          <el-option label="0–30 天" value="0-30" />
          <el-option label="31–60 天" value="31-60" />
          <el-option label="61–90 天" value="61-90" />
          <el-option label="90 天以上" value="90+" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </div>

    <div class="wms-panel">
      <el-table v-loading="loading" :data="rows" border size="small" row-key="id">
        <el-table-column type="index" label="#" width="36" />
        <el-table-column label="仓库 / 库区库位" min-width="210">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.warehouseName">{{ row.warehouseName || '—' }}</span>
              <span class="wms-cell-sub" :class="{ 'is-danger': envAlert(row) }" :title="`${row.areaName || '—'}，${row.locationCode || '—'}`">
                {{ row.areaName || '—' }}，{{ row.locationCode || '—' }}
                <el-tag v-if="envAlert(row)" size="small" effect="plain" type="danger">环境异常</el-tag>
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="ownerName" label="货主" min-width="120" show-overflow-tooltip />
        <el-table-column label="货品 / 编码" min-width="175">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main" :title="row.goodsName">{{ row.goodsName || '—' }}</span>
              <span class="wms-cell-sub" :title="row.goodsCode">{{ row.goodsCode || '—' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="批次 / 效期 / 状态" min-width="165">
          <template #default="{ row }">
            <div class="wms-cell-stack">
              <span class="wms-cell-main batch-line">
                <span class="batch-no" :title="row.batchNo">{{ row.batchNo || '—' }}</span>
                <el-tag v-if="stockState(row).type" size="small" effect="plain" :type="stockState(row).type">
                  {{ stockState(row).text }}
                </el-tag>
                <span v-else class="batch-state">{{ stockState(row).text }}</span>
              </span>
              <span class="wms-cell-sub expiry-line">
                <span>效期 {{ formatExpireDate(row.expireDate) }}</span>
                <el-tag v-if="expiryState(row).text" size="small" effect="plain" :type="expiryState(row).type">
                  {{ expiryState(row).text }}
                </el-tag>
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="total" label="总数" width="58" align="right" />
        <el-table-column label="冻结" width="62" align="right">
          <template #default="{ row }">
            <div class="wms-cell-stack is-right">
              <span class="wms-cell-main wms-num">{{ formatQty(row.frozen) }}</span>
              <span v-if="Number(row.manualFrozen) > 0" class="wms-cell-sub">人工 {{ formatQty(row.manualFrozen) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="free" label="可用" width="50" align="right">
          <template #default="{ row }">
            <span :class="{ 'is-empty': Number(row.free) === 0 }">{{ formatQty(row.free) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <el-button v-if="Number(row.free) > 0" link type="warning" @click="openFreeze(row)">冻结</el-button>
            <el-button v-if="Number(row.manualFrozen) > 0" link type="primary" @click="openUnfreeze(row)">解冻</el-button>
            <span v-if="Number(row.free) <= 0 && Number(row.manualFrozen) <= 0" class="action-empty">—</span>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="当前筛选下没有库存，试试放宽仓库或货品条件" :image-size="72" />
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
          @current-change="load"
          @size-change="search"
        />
      </div>
    </div>

    <el-dialog v-model="safety.visible" title="低于安全库存" width="720px" destroy-on-close>
      <div class="safety-tip">
        统计 {{ scopeLabel }} 可用库存，按货品汇总；安全库存为 0 的货品不参与预警。
      </div>
      <div v-loading="safety.loading" class="safety-list">
        <div class="safety-head">
          <span>货品</span>
          <span class="is-center">单位</span>
          <span class="is-right">安全库存</span>
          <span class="is-right">可用</span>
          <span class="is-right">缺口</span>
        </div>
        <div v-for="row in safety.rows" :key="row.goodsId" class="safety-row">
          <div class="wms-cell-stack">
            <span class="wms-cell-main">{{ row.goodsName || '—' }}</span>
            <span class="wms-cell-sub">{{ row.goodsCode || '—' }}</span>
          </div>
          <span class="is-center">{{ row.unit || '—' }}</span>
          <span class="is-right wms-num">{{ formatQty(row.safetyStock) }}</span>
          <span class="is-right wms-num">{{ formatQty(row.freeQty) }}</span>
          <span class="is-right wms-num is-danger-text">{{ formatQty(row.shortageQty) }}</span>
        </div>
        <el-empty
          v-if="!safety.loading && !safety.rows.length"
          description="当前筛选范围内没有低于安全库存的货品"
          :image-size="64"
        />
      </div>
      <template #footer>
        <el-button type="primary" @click="safety.visible = false">知道了</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dialog.visible" :title="dialog.mode === 'freeze' ? '人工冻结库存' : '人工解冻库存'" width="520px" destroy-on-close>
      <el-form label-width="82px">
        <el-form-item label="库存">
          <div class="wms-cell-stack">
            <span class="wms-cell-main">{{ dialog.row.goodsName || '—' }}（{{ dialog.row.batchNo || '无批次' }}）</span>
            <span class="wms-cell-sub">{{ dialog.row.ownerName || '—' }}，{{ dialog.row.locationCode || '—' }}</span>
          </div>
        </el-form-item>
        <el-form-item :label="dialog.mode === 'freeze' ? '可冻结' : '可解冻'">
          <span class="wms-num">{{ formatQty(dialog.max) }}</span>
        </el-form-item>
        <el-form-item label="数量" required>
          <el-input-number v-model="dialog.qty" :min="0.001" :max="dialog.max" :precision="3" :step="1" class="dialog-qty" />
        </el-form-item>
        <el-form-item label="原因" required>
          <el-input
            v-model="dialog.reason"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            :placeholder="dialog.mode === 'freeze' ? '例如：质量待检、客户锁定、盘点差异' : '例如：质检合格、客户解除锁定'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.saving" @click="submitDialog">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { WarningFilled } from '@element-plus/icons-vue'
import request from '@/utils/request_1'

defineOptions({ name: 'StockList' })
const router = useRouter()
const loading = ref(false)
const rows = ref<any[]>([])
const areaAlerts = ref<any[]>([])
const total = ref(0)
const warehouses = ref<any[]>([])
const owners = ref<any[]>([])
const page = reactive({ current: 1, size: 10 })
const query = reactive<any>({
  warehouseId: '',
  ownerId: '',
  like_goodsCode: '',
  like_locationCode: '',
  status: '',
  expireState: '',
  ageRange: ''
})
const summary = reactive<any>({
  batchCount: 0,
  totalQty: 0,
  frozenQty: 0,
  manualFrozenQty: 0,
  freeQty: 0,
  zeroFreeBatches: 0,
  expiringBatches: 0,
  expiredBatches: 0,
  belowSafetyGoods: 0,
  age0To30Qty: 0,
  age31To60Qty: 0,
  age61To90Qty: 0,
  ageOver90Qty: 0
})
const safety = reactive<any>({ visible: false, loading: false, rows: [] })
const dialog = reactive<any>({ visible: false, mode: 'freeze', row: {}, max: 0, qty: 1, reason: '', saving: false })
const areaAlertMap = computed<Record<string, any>>(() => {
  const map: Record<string, any> = {}
  areaAlerts.value.forEach(item => {
    if (item.areaId != null) {
      map[String(item.areaId)] = item
    }
  })
  return map
})
const areaAlertSummary = computed(() => {
  const names = areaAlerts.value
    .map(item => item.areaName || `库区 ${item.areaId}`)
    .filter(Boolean)
  if (names.length <= 3) {
    return names.join('、')
  }
  return `${names.slice(0, 3).join('、')} 等 ${names.length} 个库区`
})

const scopeLabel = computed(() => {
  if (query.warehouseId && query.ownerId) {
    return '筛选仓库/货主'
  }
  if (query.warehouseId) {
    return '筛选仓库'
  }
  if (query.ownerId) {
    return '筛选货主'
  }
  return '全仓'
})

function envAlert(row: any) {
  return Boolean(row?.areaId != null && areaAlertMap.value[String(row.areaId)])
}

function goIotAlarm() {
  router.push({ path: '/iot', query: { tab: 'alarm' } })
}

function formatQty(value: any) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 3 })
}

function formatExpireDate(value: any) {
  return value ? String(value).slice(0, 10) : '—'
}

function datePart(value: Date) {
  const year = value.getFullYear()
  const month = String(value.getMonth() + 1).padStart(2, '0')
  const day = String(value.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function dateTimePart(value: Date) {
  const hour = String(value.getHours()).padStart(2, '0')
  const minute = String(value.getMinutes()).padStart(2, '0')
  const second = String(value.getSeconds()).padStart(2, '0')
  return `${datePart(value)} ${hour}:${minute}:${second}`
}

function today() {
  return datePart(new Date())
}

function daysLater(days: number) {
  const value = new Date()
  value.setDate(value.getDate() + days)
  return datePart(value)
}

function daysAgo(days: number) {
  const value = new Date()
  value.setDate(value.getDate() - days)
  return dateTimePart(value)
}

function buildListParams() {
  const params: any = { current: page.current, size: page.size }
  if (query.warehouseId) {
    params.warehouseId = query.warehouseId
  }
  if (query.ownerId) {
    params.ownerId = query.ownerId
  }
  if (query.like_goodsCode) {
    params.like_goodsCode = query.like_goodsCode
  }
  if (query.like_locationCode) {
    params.like_locationCode = query.like_locationCode
  }
  if (query.status === 2) {
    params.gt_manualFrozen = 0
  } else if (query.status !== '') {
    params.status = query.status
  }
  if (query.expireState === 'expired') {
    params.lt_expireDate = today()
  } else if (query.expireState === 'expiring') {
    params.ge_expireDate = today()
    params.le_expireDate = daysLater(30)
  }
  if (query.ageRange === '0-30') {
    params.ge_createTime = daysAgo(30)
  } else if (query.ageRange === '31-60') {
    params.lt_createTime = daysAgo(30)
    params.ge_createTime = daysAgo(60)
  } else if (query.ageRange === '61-90') {
    params.lt_createTime = daysAgo(60)
    params.ge_createTime = daysAgo(90)
  } else if (query.ageRange === '90+') {
    params.lt_createTime = daysAgo(90)
  }
  return params
}

function scopeParams() {
  const params: any = {}
  if (query.warehouseId) {
    params.warehouseId = query.warehouseId
  }
  if (query.ownerId) {
    params.ownerId = query.ownerId
  }
  return params
}

function expiryState(row: any) {
  const value = formatExpireDate(row?.expireDate)
  if (value === '—') {
    return { text: '', type: '' as '' | 'warning' | 'danger' }
  }
  const parts = value.split('-').map(Number)
  if (parts.length !== 3 || parts.some(Number.isNaN)) {
    return { text: '', type: '' as '' | 'warning' | 'danger' }
  }
  const today = new Date()
  const todayUtc = Date.UTC(today.getFullYear(), today.getMonth(), today.getDate())
  const expireUtc = Date.UTC(parts[0], parts[1] - 1, parts[2])
  const days = Math.round((expireUtc - todayUtc) / 86400000)
  if (days < 0) {
    return { text: '已过期', type: 'danger' as const }
  }
  if (days <= 30) {
    return { text: '临期', type: 'warning' as const }
  }
  return { text: '', type: '' as const }
}

function stockState(row: any) {
  if (Number(row.free) <= 0 && Number(row.manualFrozen) > 0) {
    return { text: '人工冻结', type: 'info' }
  }
  if (Number(row.manualFrozen) > 0) {
    return { text: '部分冻结', type: 'warning' }
  }
  if (Number(row.frozen) > 0) {
    return { text: '出库锁定', type: 'primary' }
  }
  return { text: '正常', type: '' }
}

async function loadAreaHealth() {
  try {
    const res: any = await request({ url: '/iot/area-health', method: 'get' })
    areaAlerts.value = res.data || []
  } catch {
    // 环境联动失败不影响库存主列表，保留上一次结果
  }
}

async function loadSummary() {
  try {
    const res: any = await request({ url: '/stock/summary', method: 'get', params: scopeParams() })
    Object.assign(summary, res.data || {})
  } catch {
    // 汇总失败不阻塞库存列表，顶部保留上一次数值
  }
}

async function loadSafety() {
  safety.loading = true
  try {
    const res: any = await request({ url: '/stock/safety', method: 'get', params: scopeParams() })
    safety.rows = res.data || []
  } catch {
    safety.rows = []
  } finally {
    safety.loading = false
  }
}

function openSafety() {
  safety.visible = true
  loadSafety()
}

async function load() {
  loading.value = true
  try {
    const res: any = await request({ url: '/stock/page', method: 'get', params: buildListParams() })
    rows.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } catch {
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const search = () => {
  page.current = 1
  load()
  loadSummary()
}
const reset = () => {
  Object.assign(query, {
    warehouseId: '',
    ownerId: '',
    like_goodsCode: '',
    like_locationCode: '',
    status: '',
    expireState: '',
    ageRange: ''
  })
  search()
}

function openFreeze(row: any) {
  Object.assign(dialog, {
    visible: true,
    mode: 'freeze',
    row,
    max: Number(row.free || 0),
    qty: Number(row.free || 0) > 1 ? 1 : Number(row.free || 0),
    reason: '',
    saving: false
  })
}

function openUnfreeze(row: any) {
  const max = Number(row.manualFrozen || 0)
  Object.assign(dialog, {
    visible: true,
    mode: 'unfreeze',
    row,
    max,
    qty: max > 1 ? 1 : max,
    reason: '',
    saving: false
  })
}

async function submitDialog() {
  if (!dialog.reason.trim()) {
    ElMessage.warning('请填写原因')
    return
  }
  if (Number(dialog.qty) <= 0 || Number(dialog.qty) > Number(dialog.max)) {
    ElMessage.warning('数量应在 1 到可操作上限之间')
    return
  }
  dialog.saving = true
  try {
    await request({
      url: dialog.mode === 'freeze' ? '/stock/freeze' : '/stock/unfreeze',
      method: dialog.mode === 'freeze' ? 'post' : 'put',
      data: { stockId: dialog.row.id, qty: dialog.qty, reason: dialog.reason.trim() }
    })
    ElMessage.success(dialog.mode === 'freeze' ? '已冻结' : '已解冻')
    dialog.visible = false
    await Promise.all([load(), loadSummary()])
  } catch {
    // 接口错误由 request 拦截器统一提示
  } finally {
    dialog.saving = false
  }
}

onMounted(async () => {
  try {
    const [w, o] = await Promise.all([
      request({ url: '/warehouse/list', method: 'get' }),
      request({ url: '/owner/list', method: 'get' })
    ])
    warehouses.value = w.data || []
    owners.value = o.data || []
  } catch {
    // 下拉失败不阻塞库存列表，筛选留空即可
  } finally {
    load()
    loadSummary()
    loadAreaHealth()
  }
})
</script>

<style scoped>
.summary {
  display: flex;
  align-items: center;
  gap: var(--space-6);
  flex-wrap: wrap;
}

.summary-cell {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
}

.summary-label {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.summary-value {
  font-size: 20px;
  line-height: 28px;
  font-weight: 600;
}

.summary-value.is-primary {
  color: var(--wms-primary);
}

.summary-sub {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.summary-note {
  margin-left: auto;
  color: var(--wms-text-secondary);
  font-size: 11px;
  line-height: 18px;
}

.health {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  flex-wrap: wrap;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.health-label {
  color: var(--wms-text);
  font-weight: 600;
}

.health-item b {
  color: var(--wms-text);
  font-weight: 600;
}

.health-item.is-warn b {
  color: var(--wms-warning-strong);
}

.health-item.is-danger b {
  color: var(--wms-danger-strong);
}

.health-link {
  border: 0;
  background: transparent;
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  cursor: pointer;
}

.health-link:hover {
  color: var(--wms-primary);
}

.health-note {
  margin-left: auto;
}

.env-alert {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  border-color: var(--wms-danger-soft);
  background: var(--wms-danger-light);
}

.env-alert-icon {
  color: var(--wms-danger);
  font-size: var(--font-18);
}

.env-alert-text {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  flex: 1;
  min-width: 0;
}

.env-alert-text b {
  font-size: var(--font-13);
  line-height: var(--line-18);
}

.env-alert-text span {
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.wms-cell-sub.is-danger {
  color: var(--wms-danger-strong);
}

.batch-line,
.expiry-line {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
}

.batch-no {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.batch-state {
  flex: none;
  color: var(--wms-text-secondary);
}

.filter-md {
  width: 130px;
}

.filter-sm {
  width: 130px;
}

.filter-xs {
  width: 105px;
}

.is-empty {
  color: var(--wms-text-placeholder);
}

.wms-cell-stack.is-right {
  align-items: flex-end;
}

.action-empty {
  color: var(--wms-text-placeholder);
}

.dialog-qty {
  width: 180px;
}

.safety-tip {
  margin-bottom: var(--space-3);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
  line-height: var(--line-18);
}

.safety-list {
  min-height: var(--space-6);
}

.safety-head,
.safety-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 56px 96px 80px 80px;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-2) var(--space-3);
}

.safety-head {
  border-bottom: 1px solid var(--wms-border);
  color: var(--wms-text-secondary);
  font-size: var(--font-12);
}

.safety-row {
  border-bottom: 1px solid var(--wms-border);
  color: var(--wms-text);
  font-size: var(--font-13);
}

.safety-row:last-of-type {
  border-bottom: none;
}

.safety-row .is-center,
.safety-head .is-center {
  text-align: center;
}

.safety-row .is-right,
.safety-head .is-right {
  text-align: right;
}

.is-danger-text {
  color: var(--wms-danger-strong);
  font-weight: 600;
}

@media (max-width: 900px) {
  .summary-note,
  .health-note {
    margin-left: 0;
    width: 100%;
  }
}
</style>
