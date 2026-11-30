<template>
  <view :class="['page', isDark ? 'dark' : '']">
    <view class="header">
      <view class="type">{{ typeLabel }}</view>
      <view class="code">{{ task.code || '加载中' }}</view>
      <view class="meta">状态 {{ statusText }} · {{ task.warehouseName || task.areaName || '' }}</view>
    </view>

    <view v-if="error" class="banner error">{{ error }}</view>

    <view v-if="type === 'grounding'" class="card">
      <view class="kv"><text>货品</text><b>{{ task.goodsName || task.goodsCode || '-' }}</b></view>
      <view class="kv"><text>待上架</text><b>{{ task.planNum ?? '-' }} 件</b></view>
      <view class="kv"><text>建议库位</text><b>{{ task.suggestLocationCode || task.locationCode || '暂无建议，请扫码' }}</b></view>
      <view v-if="task.suggestLocationName" class="muted">{{ task.suggestLocationName }}</view>
      <view class="field">
        <view class="label">目标库位（扫或输）</view>
        <input class="input" v-model="locationCode" placeholder="LOC-A-01-03-02" @input="e => locationCode = e.detail.value" @confirm="checkLocationText" />
      </view>
      <view class="field">
        <view class="label">上架数量</view>
        <input class="input" type="number" v-model="num" placeholder="数量" />
      </view>
      <button class="scanWide" @tap="scanLocation">扫码库位</button>
    </view>

    <view v-if="type === 'receiving'" class="card">
      <view v-for="(row, index) in rows" :key="row.id || index" class="line">
        <view class="lineTop">
          <view class="goods">{{ row.goodsName || row.goodsCode || ('明细 ' + (index + 1)) }}</view>
          <view class="plan">计划 {{ row.planNum ?? '-' }} / 已收 {{ row.receivedNum ?? 0 }}</view>
        </view>
        <view class="lineSub">{{ row.goodsCode }} {{ row.barCode ? '· ' + row.barCode : '' }} {{ row.batchNo ? '· 批次 ' + row.batchNo : '' }}</view>
        <view class="inline">
          <input class="input mini" v-model="row._goodsScan" placeholder="扫/输货品码" @input="e => row._goodsScan = e.detail.value" @confirm="checkRowGoods(row)" />
          <button class="scan" @tap="scanRow('goods', row)">扫货品</button>
        </view>
        <view class="grid2">
          <input class="input" type="number" v-model="row._num" placeholder="本次实收" />
          <input class="input" type="number" v-model="row._damagedNum" placeholder="破损数" />
        </view>
        <view class="grid2">
          <input class="input" v-model="row._batchNo" placeholder="批次号" />
          <input class="input" v-model="row._produceDate" placeholder="生产日期 yyyy-MM-dd" />
        </view>
        <view class="muted">可少于计划；实收 + 破损不得超过计划。</view>
      </view>
      <view class="completeRow">
        <text>本批收完并生成上架任务</text>
        <switch :checked="complete" color="#1f4f8f" @change="e => complete = e.detail.value" />
      </view>
    </view>

    <view v-if="type === 'picking'" class="card">
      <view class="kv"><text>拣货总量</text><b>{{ task.pickingNum ?? '-' }} 件</b></view>
      <view v-for="(row, index) in rows" :key="row.id || index" class="line">
        <view class="lineTop">
          <view class="goods">{{ row.goodsName || row.goodsCode || ('明细 ' + (index + 1)) }}</view>
          <view class="plan">应拣 {{ row.outboundNum ?? '-' }}</view>
        </view>
        <view class="lineSub">{{ row.locationCode || '未分配库位' }} {{ row.batchNo ? '· 批次 ' + row.batchNo : '' }}</view>
        <view class="grid2">
          <input class="input mini" v-model="row._locationScan" placeholder="扫/输库位" @input="e => row._locationScan = e.detail.value" @confirm="checkRowLocation(row)" />
          <input class="input mini" v-model="row._goodsScan" placeholder="扫/输货品" @input="e => row._goodsScan = e.detail.value" @confirm="checkRowGoods(row)" />
        </view>
        <view class="inline">
          <input class="input" type="number" v-model="row._num" :disabled="row._shortage" placeholder="实拣数量，默认应拣" />
          <view class="shortBtn" :class="{ on: row._shortage }" @tap="toggleShortage(row)">缺货</view>
        </view>
        <view v-if="row._shortage" class="shortTip">已标缺货，本行按 0 件提交，差额写入拣货差异。</view>
      </view>
    </view>

    <view v-if="type === 'handover'" class="card">
      <view class="kv"><text>应交数量</text><b>{{ expectedNum }}</b></view>
      <view v-for="(row, index) in rows" :key="row.id || index" class="line">
        <view class="lineTop">
          <view class="goods">{{ row.goodsName || row.goodsCode || ('明细 ' + (index + 1)) }}</view>
          <view class="plan">已拣 {{ row.pickingNum ?? row.outboundNum ?? '-' }}</view>
        </view>
        <view class="lineSub">{{ row.locationCode || '' }} {{ row.batchNo ? '· 批次 ' + row.batchNo : '' }}</view>
      </view>
      <view class="field">
        <view class="label">车牌号</view>
        <input class="input" v-model="vehicleNo" placeholder="如 鄂A12345" />
      </view>
      <view class="field">
        <view class="label">实交数量</view>
        <input class="input" type="digit" v-model="actualNum" :disabled="Boolean(task.auditApprover)" placeholder="默认等于应交数量" />
      </view>

      <view v-if="task.auditApprover" class="auditBox">
        <view class="auditLine"><text>已复核</text><b>{{ task.actualNum ?? '—' }}</b></view>
        <view class="muted">复核人 {{ task.auditApprover }} · {{ auditTime }}；实交数量按复核结果锁定。</view>
      </view>
      <view v-else class="verifyBox">
        <view class="blindRow">
          <text>逐件复核（可选）</text>
          <switch :checked="verifyMode" color="#1f4f8f" @change="toggleVerifyMode" />
        </view>
        <template v-if="verifyMode">
          <view class="inline">
            <input class="input mini" v-model="verifyScan" placeholder="扫一件计一件" @confirm="verifyPiece" />
            <button class="scan" @tap="scanVerifyPiece">扫码</button>
          </view>
          <view class="muted">已扫码点数 {{ verifiedCount }} / 应交 {{ expectedNum }}；重量或散件请直接填写实交数量。</view>
        </template>
      </view>
      <view class="field">
        <view class="label">交接人</view>
        <input class="input" v-model="handoverName" placeholder="交接人姓名" />
      </view>
      <view v-if="numMismatch" class="field">
        <view class="label danger">数量不符原因（必填）</view>
        <input class="input" v-model="mismatchReason" :disabled="Boolean(task.auditApprover)" placeholder="说明少货/多货原因" />
      </view>
      <button v-if="canAudit && !task.auditApprover && task.status === 1" class="auditBtn" :disabled="submitting" @tap="auditHandover">
        登记复核（主管）
      </button>
    </view>

    <view v-if="type === 'check'" class="card">
      <view class="blindRow">
        <text>{{ blindLocked ? '盲盘模式（盘点单已锁定）' : '盲盘模式（不显示账面）' }}</text>
        <switch :checked="blind" :disabled="blindLocked" color="#1f4f8f" @change="e => blind = e.detail.value" />
      </view>
      <view v-for="(row, index) in rows" :key="row.id || index" class="line">
        <view class="lineTop">
          <view class="goods">{{ row.goodsName || row.goodsCode || ('库存行 ' + (index + 1)) }}</view>
          <view v-if="!blind && row.stockNum != null" class="plan">账面 {{ row.stockNum }}</view>
        </view>
        <view class="lineSub">{{ row.locationCode || row.locationName || '' }} {{ row.batchNo ? '· 批次 ' + row.batchNo : '' }}</view>
        <view class="grid2">
          <input class="input mini" v-model="row._locationScan" placeholder="扫/输库位" @input="e => row._locationScan = e.detail.value" @confirm="checkRowLocation(row)" />
          <input class="input" type="number" v-model="row._checkNum" placeholder="实盘数量" />
        </view>
        <view v-if="diffOverThreshold(row) || blind" class="field tight">
          <view class="label danger">{{ blind ? '差异说明（超过 5% 必填）' : '差异率超过 5%，必须说明' }}</view>
          <input class="input" v-model="row._diffReason" placeholder="盘盈/盘亏原因" />
        </view>
      </view>
    </view>

    <view class="submitBar">
      <button class="primary" :disabled="submitting" @tap="submit">{{ submitting ? '提交中...' : '提交' }}</button>
    </view>

    <view v-if="result" class="result card">
      <view class="resultTitle">提交成功</view>
      <view class="kv"><text>任务状态</text><b>{{ result.status }}</b></view>
      <view class="kv"><text>服务端序号</text><b class="small">{{ result.clientSeq }}</b></view>
      <button class="ghost" @tap="back">返回任务列表</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, nextTick, ref } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { clientSeq, request } from '@/utils/request'
import { enqueue } from '@/utils/queue'
import { dbGet, dbSet } from '@/utils/offline'
import { errorFeedback, successFeedback } from '@/utils/feedback'
import { useTheme } from '@/utils/theme'
import { onScan } from '@/utils/scanKey'

const { isDark } = useTheme()

const type = ref('')
const taskId = ref('')
const detail = ref<any>({})
const task = computed(() => detail.value.task || {})
const expectedNum = ref(0)
const rows = ref<any[]>([])
const locationCode = ref('')
const num = ref('')
const actualNum = ref('')
const vehicleNo = ref('')
const handoverName = ref('')
const mismatchReason = ref('')
const verifyMode = ref(false)
const verifyScan = ref('')
const verifiedCount = ref(0)
const complete = ref(false)
const blind = ref(false)
const blindLocked = computed(() => Boolean(detail.value.blind))
const submitting = ref(false)
const result = ref<any>(null)
const error = ref('')
const typeLabel = computed(() => ({ receiving: '收货作业', grounding: '上架作业', picking: '拣货作业', handover: '交接作业', check: '盘点作业' } as any)[type.value] || '作业')
const statusText = computed(() => ({ 0: '待作业', 1: '进行中', 2: '已完成' } as any)[task.value.status] ?? '-')
const numMismatch = computed(() => actualNum.value !== '' && Math.abs(Number(actualNum.value) - Number(expectedNum.value)) > 0.0005)
const pdaUser = uni.getStorageSync('pda.user') || {}
const canAudit = computed(() => {
  const permissions = pdaUser.permissions || []
  return permissions.includes('*') || permissions.includes('handover:audit')
})
const auditTime = computed(() => String(task.value.auditTime || '').replace('T', ' ').slice(0, 16))

function resetRows(list: any[]) {
  rows.value = list.map((r: any) => ({
    ...r,
    _num: '',
    _damagedNum: '',
    _batchNo: r.batchNo || '',
    _produceDate: r.produceDate || '',
    _checkNum: r.checkNum ?? '',
    _diffReason: r.diffReason || '',
    _shortage: false,
    _locationScan: '',
    _goodsScan: ''
  }))
}
async function load() {
  error.value = ''
  try {
    detail.value = await request<any>({ url: `/pda/task/${type.value}/${taskId.value}` })
    resetRows(detail.value.rows || [])
    if (type.value === 'check') blind.value = Boolean(detail.value.blind)
    expectedNum.value = Number(detail.value.expectedNum || task.value.pickingNum || 0)
    const audited = Boolean(task.value.auditApprover)
    actualNum.value = audited
      ? String(task.value.actualNum ?? '')
      : (expectedNum.value ? String(expectedNum.value) : '')
    if (type.value === 'picking') num.value = ''
    if (type.value === 'handover') {
      handoverName.value = task.value.handoverName || ''
      mismatchReason.value = audited ? (task.value.mismatchReason || '') : ''
      verifyMode.value = false
      verifiedCount.value = 0
      verifyScan.value = ''
    }
    if (type.value === 'grounding') {
      num.value = String(task.value.planNum ?? '')
      locationCode.value = task.value.locationCode || ''
      task.value.suggestLocationCode = task.value.suggestLocationCode || task.value.locationCode || ''
    }
    await dbSet(`pda.cache.task.${type.value}.${taskId.value}`, { at: Date.now(), detail: detail.value })
  } catch (e: any) {
    const cache = await dbGet<any>(`pda.cache.task.${type.value}.${taskId.value}`)
    if (cache?.detail) {
      detail.value = cache.detail
      resetRows(detail.value.rows || [])
      if (type.value === 'check') blind.value = Boolean(detail.value.blind)
      expectedNum.value = Number(detail.value.expectedNum || task.value.pickingNum || 0)
      const audited = Boolean(task.value.auditApprover)
      actualNum.value = audited
        ? String(task.value.actualNum ?? '')
        : (expectedNum.value ? String(expectedNum.value) : '')
      error.value = '当前离线，使用本机缓存的任务数据'
    } else {
      error.value = e?.message || '任务加载失败'
    }
  }
}

function normalize(code: string) {
  return (code || '').trim().toUpperCase()
}
function kindOf(code: string): { kind: string; label: string } | null {
  const upper = normalize(code)
  if (upper.startsWith('LOC-')) return { kind: 'location', label: '库位码' }
  if (upper.startsWith('SKU-') || /^\d{13}$/.test(upper)) return { kind: 'goods', label: '货品码' }
  if (upper.startsWith('WH-')) return { kind: 'warehouse', label: '仓库码' }
  if (upper.startsWith('AR-')) return { kind: 'area', label: '库区码' }
  if (/^(RK|RCPT-|RCV-|GRD-)/.test(upper)) return { kind: 'task', label: '入库/上架任务码' }
  if (/^(CK|OUT-|PCK-|PJ)/.test(upper)) return { kind: 'task', label: '出库/拣货任务码' }
  if (/^(HJ|PDRW|PD-|CHK-)/.test(upper)) return { kind: 'task', label: '交接/盘点任务码' }
  return null
}
function barcodeList(row: any): string[] {
  const raw = [row.barCode, row.goodsBarCode, row.barcode].filter(Boolean).join(',')
  return raw.split(/[,，;；]/).map(normalize).filter(Boolean)
}

function checkRowGoods(row: any, showToast = true) {
  const code = normalize(row._goodsScan)
  if (!code) return false
  const goodsCode = normalize(row.goodsCode)
  const sku = goodsCode.replace(/^SKU-/, '')
  const barcodes = barcodeList(row)
  const matched = code === goodsCode || code === sku
    || barcodes.some(b => code === b || b.endsWith(code))
    || (!!goodsCode && goodsCode.endsWith(code))
  if (!matched) {
    const scanned = kindOf(code)
    if (scanned && scanned.kind !== 'goods') {
      uni.showToast({ title: `这是${scanned.label}，当前需要货品码`, icon: 'none', duration: 3000 })
      return false
    }
    if (showToast) uni.showToast({ title: '货品与当前行不匹配', icon: 'none', duration: 3000 })
    return false
  }
  if (showToast) uni.showToast({ title: '货品已确认', icon: 'none' })
  return true
}
function checkRowLocation(row: any, showToast = true) {
  const code = normalize(row._locationScan)
  if (!code) return false
  const expected = normalize(row.locationCode)
  // 库位码可能以 PD/AR 等业务前缀开头，先按当前行精确匹配，再做类型猜测。
  if (expected && (code === expected || expected.endsWith(code))) {
    if (showToast) uni.showToast({ title: '库位已确认', icon: 'none' })
    return true
  }
  const scanned = kindOf(code)
  if (scanned && scanned.kind !== 'location') {
    uni.showToast({ title: `这是${scanned.label}，当前需要库位码`, icon: 'none', duration: 3000 })
    return false
  }
  if (showToast) uni.showToast({ title: `库位不匹配，应为 ${row.locationCode}`, icon: 'none', duration: 3000 })
  return false
}
function checkLocationText() {
  if (!locationCode.value) return
  locationCode.value = locationCode.value.trim()
}
function matchGoodsRow(row: any, code: string) {
  const goodsCode = normalize(row.goodsCode)
  const sku = goodsCode.replace(/^SKU-/, '')
  const barcodes = barcodeList(row)
  return code === goodsCode || code === sku
    || barcodes.some(b => code === b || b.endsWith(code))
    || (!!goodsCode && goodsCode.endsWith(code))
}
function matchLocationRow(row: any, code: string) {
  const expected = normalize(row.locationCode)
  return !!expected && (code === expected || expected.endsWith(code))
}
// 物理扫描键（键盘模拟模式）统一入口：按当前作业类型把码值落到对应字段。
function handleScan(raw: string) {
  const code = normalize(raw)
  if (!code) return
  const scanned = kindOf(code)
  if (type.value === 'grounding') {
    if (scanned?.kind === 'goods') {
      uni.showToast({ title: `这是${scanned.label}，当前需要库位码`, icon: 'none', duration: 3000 })
      return
    }
    locationCode.value = code
    checkLocationText()
    uni.showToast({ title: '已扫描库位', icon: 'none' })
    return
  }
  if (type.value === 'receiving') {
    const row = rows.value.find((r: any) => matchGoodsRow(r, code))
    if (!row) {
      uni.showToast({
        title: scanned && scanned.kind !== 'goods' ? `这是${scanned.label}，当前需要货品码` : '货品不在本任务',
        icon: 'none', duration: 3000
      })
      return
    }
    row._goodsScan = code
    checkRowGoods(row)
    return
  }
  if (type.value === 'picking') {
    const locationRow = rows.value.find((r: any) => matchLocationRow(r, code))
    if (locationRow) {
      locationRow._locationScan = code
      checkRowLocation(locationRow)
      return
    }
    const goodsRow = rows.value.find((r: any) => matchGoodsRow(r, code))
    if (goodsRow) {
      goodsRow._goodsScan = code
      checkRowGoods(goodsRow)
      return
    }
    uni.showToast({
      title: scanned?.kind === 'location' ? '该库位不在本任务' : '货品不在本任务',
      icon: 'none'
    })
    return
  }
  if (type.value === 'check') {
    const row = rows.value.find((r: any) => matchLocationRow(r, code))
    if (!row) {
      uni.showToast({
        title: scanned && scanned.kind !== 'location' ? `这是${scanned.label}，当前需要库位码` : '该库位不在本盘点任务',
        icon: 'none', duration: 3000
      })
      return
    }
    row._locationScan = code
    checkRowLocation(row)
    return
  }
  if (type.value === 'handover') {
    if (!verifyMode.value) {
      uni.showToast({ title: '请先打开逐件复核', icon: 'none', duration: 3000 })
      return
    }
    verifyScan.value = code
    verifyPiece()
    return
  }
  uni.showToast({ title: '当前页面不支持扫码', icon: 'none' })
}
let offScan: (() => void) | null = null
function scanLocation() {
  uni.scanCode({
    success: res => {
      locationCode.value = (res.result || '').trim()
      uni.showToast({ title: '已扫描库位', icon: 'none' })
    }
  })
}
function scanRow(kind: 'location' | 'goods', row: any) {
  uni.scanCode({
    success: res => {
      const code = (res.result || '').trim()
      if (kind === 'location') row._locationScan = code
      else row._goodsScan = code
      kind === 'location' ? checkRowLocation(row) : checkRowGoods(row)
    }
  })
}
function toggleShortage(row: any) {
  row._shortage = !row._shortage
  if (row._shortage) row._num = '0'
}
function toggleVerifyMode(e: any) {
  verifyMode.value = Boolean(e?.detail?.value)
  if (!verifyMode.value) {
    verifyScan.value = ''
  }
}
function verifyPiece() {
  const code = normalize(verifyScan.value)
  if (!code) return
  const matched = rows.value.find((row: any) => {
    const goodsCode = normalize(row.goodsCode)
    const sku = goodsCode.replace(/^SKU-/, '')
    return code === goodsCode || code === sku || barcodeList(row).some(b => code === b || b.endsWith(code))
  })
  if (!matched) {
    errorFeedback()
    uni.showToast({ title: '该货品不在本交接任务', icon: 'none', duration: 3000 })
    verifyScan.value = ''
    return
  }
  verifiedCount.value += 1
  actualNum.value = String(verifiedCount.value)
  verifyScan.value = ''
  successFeedback()
  uni.showToast({ title: `已复核 ${verifiedCount.value} 件`, icon: 'none' })
}
function scanVerifyPiece() {
  uni.scanCode({
    success: res => {
      verifyScan.value = (res.result || '').trim()
      verifyPiece()
    },
    fail: () => uni.showToast({ title: '扫码取消或失败', icon: 'none' })
  })
}
function diffOverThreshold(row: any) {
  if (row._checkNum === '' || row._checkNum == null || row.stockNum == null) return false
  const stock = Number(row.stockNum)
  const diff = Math.abs(Number(row._checkNum) - stock)
  const rate = stock === 0 ? 1 : diff / stock
  return rate > 0.05
}
function needDiffReason(row: any) {
  return diffOverThreshold(row) && !String(row._diffReason || '').trim()
}
async function resolveLocationId(code: string): Promise<string | null> {
  const list = await request<any[]>({ url: `/location/list?code=${encodeURIComponent(code)}` })
  const first = (list || [])[0] || null
  return first ? String(first.id) : null
}
function confirmLocationChange(): Promise<boolean> {
  const suggested = normalize(task.value.suggestLocationCode)
  const target = normalize(locationCode.value)
  if (!suggested || suggested === target) return Promise.resolve(true)
  return new Promise(resolve => {
    uni.showModal({
      title: '库位与建议不一致',
      content: `建议库位 ${task.value.suggestLocationCode}，当前改为 ${locationCode.value}，确认提交？`,
      confirmText: '确认上架',
      success: res => resolve(!!res.confirm),
      fail: () => resolve(false)
    })
  })
}
async function auditHandover() {
  const expected = Number(expectedNum.value)
  const actual = actualNum.value === '' ? expected : Number(actualNum.value)
  if (!Number.isFinite(actual) || actual < 0 || !/^\d+(\.\d{1,3})?$/.test(String(actual))) {
    uni.showToast({ title: '复核数量必须是非负数字，最多 3 位小数', icon: 'none' })
    return
  }
  if (Math.abs(actual - expected) > 0.0005 && !mismatchReason.value.trim()) {
    uni.showToast({ title: '数量不符必须填写原因', icon: 'none' })
    return
  }
  submitting.value = true
  try {
    await request({
      url: '/handover/audit',
      method: 'PUT',
      data: { id: taskId.value, actualNum: actual, mismatchReason: mismatchReason.value.trim() }
    })
    successFeedback()
    uni.showToast({ title: '复核已登记', icon: 'none' })
    verifyMode.value = false
    await load()
  } catch (e: any) {
    errorFeedback()
    if (e?.code !== 'NETWORK') uni.showToast({ title: e?.message || '复核失败', icon: 'none', duration: 3000 })
  } finally {
    submitting.value = false
  }
}

async function submit() {
  if (submitting.value) return
  await nextTick()
  submitting.value = true
  let payload: any = null
  try {
    const extra: any = {}
    let submitRows: any[] = []
    if (type.value === 'receiving') {
      for (const row of rows.value) {
        if (row._goodsScan && !checkRowGoods(row, false)) throw new Error(`货品码不匹配：${row.goodsName}`)
      }
      submitRows = rows.value
        .filter((r: any) => Number(r._num) > 0 || Number(r._damagedNum) > 0)
        .map((r: any) => ({
          listId: r.id,
          num: Number(r._num),
          damagedNum: Number(r._damagedNum || 0),
          batchNo: r._batchNo || undefined,
          produceDate: r._produceDate || undefined
        }))
      if (!submitRows.length) throw new Error('请至少填写一行实收或破损数量')
      const bad = submitRows.find((r: any) => !r.num || r.num <= 0)
      if (bad) throw new Error('有破损时也必须填写实收数量，整行破损暂不支持')
      extra.complete = complete.value
    } else if (type.value === 'grounding') {
      if (!locationCode.value) throw new Error('请扫描目标库位')
      if (!(await confirmLocationChange())) return
      const locationId = await resolveLocationId(locationCode.value)
      if (!locationId) throw new Error('库位不存在：' + locationCode.value)
      extra.locationId = locationId
      extra.num = Number(num.value || task.value.planNum || 0)
      extra.locationChanged = normalize(locationCode.value) !== normalize(task.value.suggestLocationCode)
      extra.suggestLocationId = task.value.suggestLocationId || null
      if (!extra.num) throw new Error('请填写上架数量')
    } else if (type.value === 'picking') {
      let total = 0
      for (const row of rows.value) {
        if (row.locationCode && !checkRowLocation(row, false)) throw new Error(`库位未确认：${row.goodsName}`)
        if (row.barCode && !checkRowGoods(row, false)) throw new Error(`货品未确认：${row.goodsName}`)
        const plan = Number(row.outboundNum || 0)
        const actual = row._shortage ? 0 : (row._num === '' ? plan : Number(row._num))
        if (actual < 0) throw new Error('实拣数量不能小于 0')
        if (actual > plan) throw new Error(`实拣数量不能超过应拣：${row.goodsName}`)
        total += actual
      }
      extra.realNum = total
      extra.rows = rows.value.map((r: any) => ({ listId: r.id, realNum: r._shortage ? 0 : Number(r._num === '' ? r.outboundNum : r._num) }))
    } else if (type.value === 'handover') {
      const expected = Number(expectedNum.value)
      const actual = actualNum.value === '' ? expected : Number(actualNum.value)
      if (!Number.isFinite(actual) || actual < 0 || !/^\d+(\.\d{1,3})?$/.test(String(actual))) throw new Error('实交数量必须是非负数字，最多 3 位小数')
      if (Math.abs(actual - expected) > 0.0005 && !mismatchReason.value.trim()) throw new Error('数量不符必须填写原因')
      extra.handoverName = handoverName.value || 'PDA交接'
      extra.vehicleNo = vehicleNo.value.trim()
      extra.actualNum = actual
      extra.mismatchReason = mismatchReason.value.trim()
    } else if (type.value === 'check') {
      for (const row of rows.value) {
        if (row.locationCode && !checkRowLocation(row, false)) throw new Error(`库位未确认：${row.goodsName}`)
      }
      submitRows = rows.value.map((r: any) => {
        if (r._checkNum === '' || r._checkNum == null || Number.isNaN(Number(r._checkNum))) {
          throw new Error(`请录入实盘数量：${r.goodsName}`)
        }
        return { listId: r.id, checkNum: Number(r._checkNum), diffReason: r._diffReason || '' }
      })
      for (const row of rows.value) {
        if (needDiffReason(row)) throw new Error(`差异率超过 5%，必须填写说明：${row.goodsName}`)
      }
      extra.complete = true
      extra.blind = blind.value
    }
    const deviceCode = uni.getStorageSync('pda.deviceCode') || 'DEV-0001'
    payload = { type: type.value, taskId: taskId.value, clientSeq: clientSeq(deviceCode), rows: submitRows, extra }
    result.value = await request<any>({ url: '/pda/submit', method: 'POST', data: payload })
    successFeedback()
    uni.showToast({ title: '提交成功', icon: 'success' })
  } catch (e: any) {
    if (e?.code === 'NETWORK' && payload) {
      await enqueue(payload)
      uni.showToast({ title: '网络异常，已进入待上传队列', icon: 'none', duration: 3000 })
      result.value = { status: '待上传', clientSeq: payload.clientSeq }
    } else {
      errorFeedback()
      if (e?.code === 409) {
        uni.showModal({
          title: '任务已被处理',
          content: e?.message || '任务已被他人处理',
          showCancel: false,
          confirmText: '返回待办',
          success: () => back()
        })
      } else {
        uni.showToast({ title: e?.message || '提交失败', icon: 'none', duration: 3000 })
      }
    }
  } finally {
    setTimeout(() => { submitting.value = false }, 1500)
  }
}
function back() { uni.navigateBack() }
onLoad(options => {
  type.value = options?.type || 'picking'
  taskId.value = options?.id || ''
  offScan = onScan(handleScan)
  load()
})
onUnload(() => {
  offScan?.()
  offScan = null
})
</script>

<style scoped>
.page { padding: 24rpx 24rpx 180rpx; }
.header { background: #1f4f8f; color: #fff; border-radius: 12rpx; padding: 28rpx; margin-bottom: 20rpx; }
.type { font-size: 26rpx; opacity: .85; }
.code { font-size: 40rpx; font-weight: 700; margin-top: 10rpx; }
.meta { font-size: 26rpx; margin-top: 12rpx; opacity: .9; }
.card { background: #fff; border-radius: 12rpx; padding: 24rpx; margin-bottom: 20rpx; }
.kv { display: flex; justify-content: space-between; padding: 14rpx 0; font-size: 30rpx; border-bottom: 1px solid #f1f3f5; }
.kv text { color: #6b7280; }
.kv b { max-width: 60%; text-align: right; }
.small { font-size: 22rpx; font-weight: 400; }
.muted { font-size: 22rpx; color: #9ca3af; margin-top: 10rpx; line-height: 1.5; }
.field { margin-top: 24rpx; }
.field.tight { margin-top: 10rpx; }
.label { font-size: 28rpx; color: #4b5563; margin-bottom: 12rpx; }
.label.danger { color: #b91c1c; }
.inline { display: flex; gap: 12rpx; align-items: center; margin-top: 10rpx; }
.grid2 { display: flex; gap: 12rpx; margin-top: 10rpx; }
.input { flex: 1; height: 88rpx; border: 1px solid #d8dee8; border-radius: 8rpx; padding: 0 20rpx; font-size: 30rpx; background: #fbfcfe; }
.input.mini { height: 76rpx; font-size: 26rpx; }
.scan { width: 110rpx; height: 76rpx; line-height: 76rpx; background: #e8f1ff; color: #1f4f8f; font-size: 26rpx; text-align: center; border-radius: 8rpx; }
.scanWide { margin-top: 18rpx; height: 80rpx; line-height: 80rpx; background: #e8f1ff; color: #1f4f8f; font-size: 28rpx; border-radius: 8rpx; }
.shortBtn { width: 110rpx; height: 88rpx; line-height: 88rpx; text-align: center; border-radius: 8rpx; background: #fff1f2; color: #be123c; font-size: 28rpx; }
.shortBtn.on { background: #be123c; color: #fff; }
.shortTip { margin-top: 10rpx; font-size: 22rpx; color: #be123c; }
.line { border-bottom: 1px solid #f1f3f5; padding: 20rpx 0; }
.lineTop { display: flex; justify-content: space-between; font-size: 30rpx; }
.goods { font-weight: 600; }
.plan { color: #1f4f8f; }
.lineSub { font-size: 24rpx; color: #9ca3af; margin: 8rpx 0 10rpx; }
.blindRow { display: flex; justify-content: space-between; align-items: center; font-size: 28rpx; padding-bottom: 16rpx; border-bottom: 1px solid #f1f3f5; }
.completeRow { display: flex; justify-content: space-between; align-items: center; padding-top: 20rpx; font-size: 28rpx; }
.submitBar { position: fixed; left: 0; right: 0; bottom: 0; padding: 20rpx 24rpx 40rpx; background: #f3f6fa; }
.primary { height: 100rpx; line-height: 100rpx; background: #1f4f8f; color: #fff; font-size: 34rpx; border-radius: 10rpx; }
.ghost { margin-top: 20rpx; height: 88rpx; line-height: 88rpx; background: #fff; color: #1f4f8f; border: 1px solid #1f4f8f; font-size: 30rpx; border-radius: 10rpx; }
.resultTitle { font-size: 32rpx; font-weight: 700; color: #047857; margin-bottom: 12rpx; }
.banner { padding: 16rpx 20rpx; border-radius: 8rpx; font-size: 26rpx; margin-bottom: 16rpx; }
.banner.error { background: #fff4e5; color: #b45309; }
.verifyBox { margin-top: 24rpx; padding: 18rpx 20rpx; background: #f8fafc; border-radius: 10rpx; }
.auditBox { margin-top: 24rpx; padding: 18rpx 20rpx; background: #f0f7ff; border: 1px solid #d6e6ff; border-radius: 10rpx; }
.auditLine { display: flex; justify-content: space-between; font-size: 28rpx; color: #1f4f8f; }
.auditBtn { margin-top: 24rpx; height: 88rpx; line-height: 88rpx; background: #fff7e6; color: #8a5a00; border: 1px solid #f0c36d; font-size: 28rpx; border-radius: 8rpx; }
.page { min-height: 100vh; box-sizing: border-box; background: #f3f6fa; }
.page.dark { background: #111827; }
.page.dark .card, .page.dark .verifyBox, .page.dark .auditBox { background: #1f2937; }
.page.dark .kv, .page.dark .kv b, .page.dark .goods, .page.dark .lineTop, .page.dark .blindRow { color: #e5e7eb; }
.page.dark .kv text, .page.dark .label, .page.dark .lineSub, .page.dark .muted { color: #9ca3af; }
.page.dark .input { background: #111827; border-color: #374151; color: #e5e7eb; }
.page.dark .line, .page.dark .kv, .page.dark .blindRow { border-bottom-color: #374151; }
.page.dark .submitBar { background: #111827; }
.page.dark .ghost { background: #1f2937; color: #bfdbfe; border-color: #3b82f6; }
</style>
