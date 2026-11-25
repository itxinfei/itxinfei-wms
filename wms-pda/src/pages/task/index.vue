<template>
  <view class="page">
    <view class="header">
      <view class="type">{{ typeLabel }}</view>
      <view class="code">{{ task.code || '加载中' }}</view>
      <view class="meta">状态 {{ statusText }}</view>
    </view>

    <view v-if="type === 'grounding'" class="card">
      <view class="kv"><text>货品</text><b>{{ task.goodsName || task.goodsCode || '-' }}</b></view>
      <view class="kv"><text>计划上架</text><b>{{ task.planNum ?? '-' }}</b></view>
      <view class="kv"><text>建议库位</text><b>{{ task.locationName || task.suggestLocation || '系统未给建议，请扫码' }}</b></view>
      <view class="field">
        <view class="label">扫描/输入目标库位</view>
        <view class="inline">
          <input class="input" v-model="locationCode" placeholder="LOC-A-01-03-02" />
          <button class="scan" @tap="scan('location')">扫码</button>
        </view>
      </view>
      <view class="field">
        <view class="label">上架数量</view>
        <input class="input" type="number" v-model="num" placeholder="数量" />
      </view>
    </view>

    <view v-if="type === 'picking' || type === 'handover' || type === 'receiving'" class="card">
      <view v-for="(row, index) in rows" :key="row.id || index" class="line">
        <view class="lineTop">
          <view class="goods">{{ row.goodsName || row.goodsCode || ('明细 ' + (index + 1)) }}</view>
          <view class="plan">计划 {{ row.outboundNum ?? row.planNum ?? row.receivedNum ?? '-' }}</view>
        </view>
        <view class="lineSub">{{ row.locationCode || row.locationName || '' }} {{ row.batchNo ? '批次 ' + row.batchNo : '' }}</view>
        <view v-if="type === 'receiving'" class="inline">
          <input class="input" type="number" v-model="row._num" placeholder="本次收货数量" />
          <button class="scan" @tap="scan('goods', row)">扫码</button>
        </view>
      </view>
      <view v-if="type === 'picking'" class="field">
        <view class="label">实拣数量</view>
        <input class="input" type="number" v-model="realNum" placeholder="默认等于应拣数量" />
      </view>
      <view v-if="type === 'handover'" class="field">
        <view class="label">交接人</view>
        <input class="input" v-model="handoverName" placeholder="交接人姓名" />
      </view>
    </view>

    <view v-if="type === 'check'" class="card">
      <view class="blindRow">
        <text>盲盘模式（不显示账面）</text>
        <switch :checked="blind" color="#1f4f8f" @change="e => blind = e.detail.value" />
      </view>
      <view v-for="(row, index) in rows" :key="row.id || index" class="line">
        <view class="lineTop">
          <view class="goods">{{ row.goodsName || row.goodsCode || ('库存行 ' + (index + 1)) }}</view>
          <view v-if="!blind && row.stockNum != null" class="plan">账面 {{ row.stockNum }}</view>
        </view>
        <view class="lineSub">{{ row.locationCode || row.locationName || '' }} {{ row.batchNo ? '批次 ' + row.batchNo : '' }}</view>
        <input class="input" type="number" v-model="row._checkNum" placeholder="实盘数量" />
      </view>
    </view>

    <view v-if="type === 'receiving'" class="completeRow">
      <text>本批收完并完成任务</text>
      <switch :checked="complete" color="#1f4f8f" @change="e => complete = e.detail.value" />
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
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { clientSeq, request } from '@/utils/request'
import { enqueue } from '@/utils/queue'

const type = ref('')
const taskId = ref('')
const detail = ref<any>({})
const task = computed(() => detail.value.task || {})
const rows = ref<any[]>([])
const locationCode = ref('')
const num = ref('')
const realNum = ref('')
const handoverName = ref('')
const complete = ref(false)
const blind = ref(false)
const submitting = ref(false)
const result = ref<any>(null)
const typeLabel = computed(() => ({ receiving: '收货作业', grounding: '上架作业', picking: '拣货作业', handover: '交接作业', check: '盘点作业' } as any)[type.value] || '作业')
const statusText = computed(() => ({ 0: '待作业', 1: '进行中', 2: '已完成' } as any)[task.value.status] ?? '-')

async function load() {
  detail.value = await request<any>({ url: `/pda/task/${type.value}/${taskId.value}` })
  rows.value = (detail.value.rows || []).map((r: any) => ({ ...r, _num: '', _checkNum: r.checkNum ?? '' }))
  if (type.value === 'picking') realNum.value = String(task.value.pickingNum ?? '')
  if (type.value === 'handover') handoverName.value = task.value.handoverName || ''
  if (type.value === 'grounding') num.value = String(task.value.planNum ?? '')
}
const PREFIX_KIND: Array<[string, string, string]> = [
  ['WH-', 'warehouse', '仓库码'],
  ['AR-', 'area', '库区码'],
  ['LOC-', 'location', '库位码'],
  ['SKU-', 'goods', '货品码'],
  ['RCPT-', 'receipt', '入库单/收货任务码'],
  ['RCV-', 'receipt', '收货任务码'],
  ['GRD-', 'grounding', '上架任务码'],
  ['OUT-', 'outbound', '出库单码'],
  ['PCK-', 'picking', '拣货任务码'],
  ['CHK-', 'check', '盘点任务码']
]
function kindOf(code: string): { kind: string; label: string } | null {
  const upper = code.toUpperCase()
  const hit = PREFIX_KIND.find(([prefix]) => upper.startsWith(prefix))
  if (hit) return { kind: hit[1], label: hit[2] }
  if (/^\d{13}$/.test(code)) return { kind: 'goods', label: '货品条码' }
  return null
}
function scan(kind: 'location' | 'goods', row?: any) {
  uni.scanCode({
    success: async res => {
      const code = (res.result || '').trim()
      const scanned = kindOf(code)
      if (scanned && scanned.kind !== kind) {
        uni.showToast({ title: `这是${scanned.label}，当前需要${kind === 'location' ? '库位码' : '货品码'}`, icon: 'none', duration: 3000 })
        return
      }
      if (kind === 'location') {
        locationCode.value = code
        uni.showToast({ title: '已扫描库位', icon: 'none' })
      } else {
        uni.showToast({ title: `已扫描：${code}`, icon: 'none' })
        if (row) row._scannedCode = code
      }
    }
  })
}
async function resolveLocationId(code: string): Promise<number | null> {
  const list = await request<any[]>({ url: `/location/list?code=${encodeURIComponent(code)}` })
  const first = (list || [])[0] || null
  return first ? Number(first.id) : null
}
async function submit() {
  if (submitting.value) return
  submitting.value = true
  let payload: any = null
  try {
    const extra: any = {}
    let submitRows: any[] = []
    if (type.value === 'receiving') {
      submitRows = rows.value
        .filter(r => Number(r._num) > 0)
        .map(r => ({ listId: r.id, num: Number(r._num), batchNo: r.batchNo }))
      if (!submitRows.length) throw new Error('请至少填写一行收货数量')
      extra.complete = complete.value
    } else if (type.value === 'grounding') {
      if (!locationCode.value) throw new Error('请扫描目标库位')
      const locationId = await resolveLocationId(locationCode.value)
      if (!locationId) throw new Error('库位不存在：' + locationCode.value)
      extra.locationId = locationId
      extra.num = Number(num.value || task.value.planNum || 0)
      if (!extra.num) throw new Error('请填写上架数量')
    } else if (type.value === 'picking') {
      extra.realNum = Number(realNum.value || task.value.pickingNum || 0)
    } else if (type.value === 'handover') {
      extra.handoverName = handoverName.value || task.value.handoverName || 'PDA交接'
    } else if (type.value === 'check') {
      submitRows = rows.value.map(r => ({ listId: r.id, checkNum: Number(r._checkNum) }))
      if (submitRows.some(r => Number.isNaN(r.checkNum))) throw new Error('请录入全部实盘数量')
      extra.complete = true
    }
    const deviceCode = uni.getStorageSync('pda.deviceCode') || 'DEV-0001'
    payload = { type: type.value, taskId: Number(taskId.value), clientSeq: clientSeq(deviceCode), rows: submitRows, extra }
    result.value = await request<any>({ url: '/pda/submit', method: 'POST', data: payload })
    uni.vibrateShort({})
    uni.showToast({ title: '提交成功', icon: 'success' })
  } catch (e: any) {
    if (e?.code === 'NETWORK' && payload) {
      enqueue(payload)
      uni.showToast({ title: '网络异常，已进入待上传队列', icon: 'none', duration: 3000 })
    } else {
      uni.showToast({ title: e?.message || '提交失败', icon: 'none', duration: 3000 })
    }
  } finally {
    setTimeout(() => { submitting.value = false }, 1500)
  }
}
function back() { uni.navigateBack() }
onLoad(options => {
  type.value = options?.type || 'picking'
  taskId.value = options?.id || ''
  load()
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
.field { margin-top: 24rpx; }
.label { font-size: 28rpx; color: #4b5563; margin-bottom: 12rpx; }
.inline { display: flex; gap: 12rpx; align-items: center; }
.input { flex: 1; height: 92rpx; border: 1px solid #d8dee8; border-radius: 8rpx; padding: 0 20rpx; font-size: 32rpx; background: #fbfcfe; }
.scan { width: 120rpx; height: 92rpx; line-height: 92rpx; background: #e8f1ff; color: #1f4f8f; font-size: 28rpx; text-align: center; border-radius: 8rpx; }
.line { border-bottom: 1px solid #f1f3f5; padding: 20rpx 0; }
.lineTop { display: flex; justify-content: space-between; font-size: 30rpx; }
.goods { font-weight: 600; }
.plan { color: #1f4f8f; }
.lineSub { font-size: 24rpx; color: #9ca3af; margin: 8rpx 0 16rpx; }
.blindRow { display: flex; justify-content: space-between; align-items: center; font-size: 28rpx; padding-bottom: 16rpx; border-bottom: 1px solid #f1f3f5; }
.completeRow { display: flex; justify-content: space-between; align-items: center; background: #fff; border-radius: 12rpx; padding: 24rpx; font-size: 28rpx; margin-bottom: 20rpx; }
.submitBar { position: fixed; left: 0; right: 0; bottom: 0; padding: 20rpx 24rpx 40rpx; background: #f3f6fa; }
.primary { height: 100rpx; line-height: 100rpx; background: #1f4f8f; color: #fff; font-size: 34rpx; border-radius: 10rpx; }
.ghost { margin-top: 20rpx; height: 88rpx; line-height: 88rpx; background: #fff; color: #1f4f8f; border: 1px solid #1f4f8f; font-size: 30rpx; border-radius: 10rpx; }
.resultTitle { font-size: 32rpx; font-weight: 700; color: #047857; margin-bottom: 12rpx; }
</style>
