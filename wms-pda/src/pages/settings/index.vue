<template>
  <view class="page">
    <view class="card">
      <view class="title">服务器</view>
      <input class="input" v-model="server" placeholder="http://127.0.0.1:8773" />
      <button class="btn" @tap="saveServer">保存地址</button>
    </view>

    <view class="card">
      <view class="title">待上传队列（{{ queue.length }}）</view>
      <view v-if="!queue.length" class="muted">当前没有待上传记录</view>
      <view v-for="item in queue" :key="item.id" class="qitem">
        <view class="qtop">
          <text>{{ item.payload.type }} / {{ item.payload.taskId }}</text>
          <text :class="['qstatus', item.status]">{{ item.status }}</text>
        </view>
        <view class="qsub">{{ item.payload.clientSeq }}</view>
        <view v-if="item.message" class="qmsg">{{ item.message }}</view>
      </view>
      <button class="btn" :disabled="!queue.length || retrying" @tap="retry">{{ retrying ? '上传中...' : '立即重传全部' }}</button>
    </view>

    <view class="card">
      <view class="title">本机数据</view>
      <view class="row"><text>设备编码</text><b>{{ deviceCode || '-' }}</b></view>
      <view class="row"><text>缓存时间</text><b>{{ cacheAt || '-' }}</b></view>
      <button class="btn ghost" @tap="clearCache">清除任务缓存</button>
      <button class="btn danger" @tap="logout">退出登录</button>
    </view>

    <view class="version">心飞 WMS PDA v1.0.0</view>
  </view>
</template>

<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { setServerBase, serverBase, clearSession } from '@/utils/request'
import { flushQueue, getQueue } from '@/utils/queue'
import { dbGet, dbRemove } from '@/utils/offline'

const server = ref(serverBase())
const queue = ref<any[]>([])
const retrying = ref(false)
const deviceCode = ref('')
const cacheAt = ref('')

async function refresh() {
  queue.value = await getQueue()
  deviceCode.value = uni.getStorageSync('pda.deviceCode') || ''
  const cache = await dbGet<any>('pda.cache.tasks')
  cacheAt.value = cache?.at ? new Date(cache.at).toLocaleString() : ''
}
function saveServer() {
  if (!server.value) return
  setServerBase(server.value)
  uni.showToast({ title: '地址已保存', icon: 'success' })
}
async function retry() {
  retrying.value = true
  try {
    const r = await flushQueue(true)
    uni.showToast({ title: `成功 ${r.ok}，失败 ${r.fail}，冲突 ${r.conflict}`, icon: 'none', duration: 3000 })
    refresh()
  } finally { retrying.value = false }
}
async function clearCache() {
  await dbRemove('pda.cache.tasks')
  cacheAt.value = ''
  uni.showToast({ title: '缓存已清除', icon: 'none' })
}
function logout() {
  clearSession()
  uni.reLaunch({ url: '/pages/login/index' })
}
onShow(refresh)
</script>

<style scoped>
.page { padding: 24rpx; }
.card { background: #fff; border-radius: 12rpx; padding: 24rpx; margin-bottom: 20rpx; }
.title { font-size: 30rpx; font-weight: 700; margin-bottom: 20rpx; }
.input { height: 88rpx; border: 1px solid #d8dee8; border-radius: 8rpx; padding: 0 20rpx; font-size: 28rpx; margin-bottom: 16rpx; }
.btn { height: 88rpx; line-height: 88rpx; border-radius: 8rpx; background: #1f4f8f; color: #fff; font-size: 30rpx; margin-top: 12rpx; }
.btn.ghost { background: #eef2ff; color: #1f4f8f; }
.btn.danger { background: #fff1f2; color: #be123c; }
.muted { color: #9ca3af; font-size: 26rpx; margin-bottom: 12rpx; }
.qitem { border-bottom: 1px solid #f1f3f5; padding: 16rpx 0; }
.qtop { display: flex; justify-content: space-between; font-size: 28rpx; }
.qstatus { font-size: 24rpx; }
.qstatus.pending { color: #3730a3; }
.qstatus.submitting { color: #1f4f8f; }
.qstatus.failed { color: #b45309; }
.qstatus.conflict { color: #be123c; }
.qsub { font-size: 22rpx; color: #9ca3af; margin-top: 6rpx; }
.qmsg { font-size: 24rpx; color: #b45309; margin-top: 6rpx; }
.row { display: flex; justify-content: space-between; font-size: 28rpx; padding: 12rpx 0; color: #4b5563; }
.version { text-align: center; color: #9ca3af; font-size: 24rpx; margin-top: 28rpx; }
</style>
