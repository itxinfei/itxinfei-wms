<template>
  <view :class="['page', isDark ? 'dark' : '']">
    <view class="head">
      <view class="title">单据查询</view>
      <view class="sub">入库单 / 出库单 / 盘点单，支持扫码</view>
    </view>

    <view class="searchCard">
      <input
        class="input"
        v-model="code"
        confirm-type="search"
        placeholder="输入或扫描单据号"
        @confirm="query"
      />
      <view class="btnRow">
        <button class="primary" :disabled="loading" @tap="query">{{ loading ? '查询中...' : '查询' }}</button>
        <button class="ghost" @tap="scan">扫码</button>
      </view>
    </view>

    <view v-if="error" class="banner">{{ error }}</view>

    <view v-if="doc" class="card">
      <view class="docTop">
        <view class="docCode">{{ doc.code }}</view>
        <view :class="['docStatus', 's' + doc.status]">{{ doc.statusText }}</view>
      </view>
      <view class="docType">{{ doc.typeName }}</view>
      <view class="meta">
        <view class="metaRow"><text>仓库</text><b>{{ doc.warehouseName || '-' }}</b></view>
        <view class="metaRow"><text>货主</text><b>{{ doc.ownerName || '-' }}</b></view>
        <view v-if="doc.areaName" class="metaRow"><text>库区</text><b>{{ doc.areaName }}</b></view>
        <view class="metaRow"><text>计划数量</text><b>{{ doc.planNum ?? '-' }}</b></view>
        <view v-if="doc.type === 'outbound'" class="metaRow"><text>已拣数量</text><b>{{ doc.actualNum ?? '-' }}</b></view>
        <view v-else class="metaRow"><text>{{ doc.type === 'receipt' ? '实收数量' : '货品数' }}</text><b>{{ doc.actualNum ?? '-' }}</b></view>
        <view class="metaRow"><text>创建时间</text><b>{{ fmt(doc.createTime) }}</b></view>
        <view v-if="doc.remark" class="metaRow"><text>备注</text><b>{{ doc.remark }}</b></view>
      </view>
    </view>

    <view v-if="doc" class="rows">
      <view class="rowTitle">明细（{{ rows.length }}）</view>
      <view v-for="(row, idx) in rows" :key="row.id || idx" class="rowCard">
        <view class="rowHead">
          <view class="goods">{{ row.goodsName || row.goodsCode }}</view>
          <view class="rowNo">#{{ idx + 1 }}</view>
        </view>
        <view class="rowMeta"><text>编码</text><b>{{ row.goodsCode || '-' }}</b></view>

        <template v-if="doc.type === 'receipt'">
          <view class="rowMeta"><text>计划 / 实收</text><b>{{ row.planNum ?? '-' }} / {{ row.receivedNum ?? 0 }}</b></view>
          <view class="rowMeta"><text>破损</text><b>{{ row.damagedNum ?? 0 }}</b></view>
          <view class="rowMeta"><text>批次</text><b>{{ row.batchNo || '-' }}</b></view>
          <view class="rowMeta"><text>生产日期</text><b>{{ row.produceDate || '-' }}</b></view>
        </template>

        <template v-else-if="doc.type === 'outbound'">
          <view class="rowMeta"><text>应拣 / 实拣</text><b>{{ row.outboundNum ?? '-' }} / {{ row.pickingNum ?? 0 }}</b></view>
          <view class="rowMeta"><text>差异</text><b>{{ row.differenceNum ?? 0 }}</b></view>
          <view class="rowMeta"><text>库位</text><b>{{ row.locationCode || '-' }}</b></view>
          <view class="rowMeta"><text>批次</text><b>{{ row.batchNo || '-' }}</b></view>
        </template>

        <template v-else>
          <view class="rowMeta"><text>库位</text><b>{{ row.locationCode || '-' }}</b></view>
          <view class="rowMeta"><text>账面 / 实盘</text><b>{{ row.stockNum ?? '-' }} / {{ row.checkNum ?? '-' }}</b></view>
          <view class="rowMeta"><text>差异</text><b>{{ row.differenceNum ?? 0 }}</b></view>
          <view v-if="row.diffReason" class="rowMeta"><text>差异说明</text><b>{{ row.diffReason }}</b></view>
          <view class="rowMeta"><text>批次</text><b>{{ row.batchNo || '-' }}</b></view>
        </template>
      </view>
    </view>

    <view v-if="doc && !rows.length" class="empty">该单据没有明细</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '@/utils/request'
import { useTheme } from '@/utils/theme'

const { isDark } = useTheme()
const code = ref('')
const loading = ref(false)
const error = ref('')
const doc = ref<any>(null)
const rows = ref<any[]>([])

function fmt(v?: string) {
  return (v || '').replace('T', ' ').slice(0, 19)
}

async function query() {
  const value = code.value.trim()
  if (!value) {
    uni.showToast({ title: '请输入单据号', icon: 'none' })
    return
  }
  loading.value = true
  error.value = ''
  doc.value = null
  rows.value = []
  try {
    const data = await request<any>({ url: `/pda/document?code=${encodeURIComponent(value)}` })
    doc.value = data
    rows.value = data.rows || []
  } catch (e: any) {
    error.value = e?.message || '查询失败'
  } finally {
    loading.value = false
  }
}

function scan() {
  uni.scanCode({
    success: res => {
      code.value = (res.result || '').trim()
      query()
    },
    fail: () => uni.showToast({ title: '扫码取消或失败', icon: 'none' })
  })
}

onLoad((options: any) => {
  if (options?.code) {
    code.value = decodeURIComponent(options.code)
    query()
  }
})
</script>

<style scoped>
.page { min-height: 100vh; padding: 24rpx; box-sizing: border-box; background: #f3f6fa; }
.head { padding: 8rpx 8rpx 20rpx; }
.title { font-size: 40rpx; font-weight: 700; color: #111827; }
.sub { font-size: 24rpx; color: #6b7280; margin-top: 8rpx; }
.searchCard { background: #fff; border-radius: 12rpx; padding: 20rpx; }
.input { height: 78rpx; padding: 0 20rpx; background: #f8fafc; border: 1rpx solid #e5e7eb; border-radius: 8rpx; font-size: 28rpx; }
.btnRow { display: flex; gap: 16rpx; margin-top: 18rpx; }
.primary { flex: 1; height: 84rpx; line-height: 84rpx; background: #1f4f8f; color: #fff; border-radius: 8rpx; font-size: 30rpx; }
.ghost { width: 180rpx; height: 84rpx; line-height: 84rpx; background: #eef2ff; color: #1f4f8f; border-radius: 8rpx; font-size: 30rpx; }
.banner { margin-top: 16rpx; padding: 18rpx 20rpx; background: #fff4e5; color: #b45309; border-radius: 8rpx; font-size: 26rpx; }
.card { margin-top: 16rpx; background: #fff; border-radius: 12rpx; padding: 24rpx; }
.docTop { display: flex; justify-content: space-between; align-items: center; }
.docCode { font-size: 34rpx; font-weight: 700; color: #111827; }
.docStatus { font-size: 24rpx; padding: 6rpx 14rpx; border-radius: 6rpx; background: #ecfdf5; color: #047857; }
.docStatus.s3 { background: #f3f4f6; color: #6b7280; }
.docStatus.s6 { background: #f3f4f6; color: #6b7280; }
.docType { font-size: 24rpx; color: #6b7280; margin-top: 6rpx; }
.meta { margin-top: 18rpx; border-top: 1rpx solid #f1f5f9; padding-top: 8rpx; }
.metaRow { display: flex; justify-content: space-between; padding: 10rpx 0; font-size: 26rpx; }
.metaRow text { color: #6b7280; }
.metaRow b { color: #111827; font-weight: 600; max-width: 60%; text-align: right; }
.rows { margin-top: 16rpx; }
.rowTitle { font-size: 28rpx; font-weight: 700; color: #374151; padding: 12rpx 8rpx; }
.rowCard { background: #fff; border-radius: 12rpx; padding: 22rpx; margin-bottom: 14rpx; }
.rowHead { display: flex; justify-content: space-between; align-items: center; }
.goods { font-size: 30rpx; font-weight: 700; color: #111827; }
.rowNo { font-size: 22rpx; color: #9ca3af; }
.rowMeta { display: flex; justify-content: space-between; padding: 6rpx 0; font-size: 25rpx; }
.rowMeta text { color: #6b7280; }
.rowMeta b { color: #111827; font-weight: 500; }
.empty { text-align: center; color: #9ca3af; font-size: 26rpx; padding: 40rpx 0; }

.page.dark { background: #111827; }
.page.dark .title, .page.dark .docCode, .page.dark .goods, .page.dark .metaRow b, .page.dark .rowMeta b { color: #e5e7eb; }
.page.dark .sub, .page.dark .docType, .page.dark .rowMeta text, .page.dark .metaRow text { color: #9ca3af; }
.page.dark .searchCard, .page.dark .card, .page.dark .rowCard { background: #1f2937; }
.page.dark .input { background: #111827; border-color: #374151; color: #e5e7eb; }
.page.dark .ghost { background: #1e3a5f; color: #bfdbfe; }
.page.dark .meta { border-top-color: #374151; }
.page.dark .rowTitle { color: #d1d5db; }
</style>
