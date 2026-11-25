<template>
  <view class="page">
    <view class="topbar">
      <view class="user">
        <view class="name">{{ user.name || '作业员' }}</view>
        <view class="dev">{{ user.deviceCode || '-' }} · {{ online ? '在线' : '离线' }}</view>
      </view>
      <view class="actions">
        <view class="scanBtn" @tap="scanTask">扫码</view>
        <view class="gear" @tap="goSettings">⚙</view>
      </view>
    </view>

    <scroll-view class="tabs" scroll-x>
      <view v-for="t in types" :key="t.value" :class="['tab', filter === t.value ? 'active' : '']" @tap="switchType(t.value)">{{ t.label }}</view>
    </scroll-view>

    <view v-if="error" class="banner error">{{ error }}</view>
    <view v-if="!online" class="banner off">当前离线，展示本机缓存任务；提交会进入待上传队列。</view>

    <view class="list">
      <view v-for="task in filtered" :key="task.type + task.taskId" class="task" @tap="openTask(task)">
        <view class="row1">
          <view class="code">{{ task.code }}</view>
          <view :class="['status', 's' + task.status]">{{ statusText(task.status) }}</view>
        </view>
        <view class="row2">
          <view class="type">{{ typeLabel(task.type) }}</view>
          <view class="nums"><text>{{ task.planNum ?? '-' }}</text> / <text>{{ task.actualNum ?? 0 }}</text></view>
        </view>
        <view class="row3">
          <text>{{ task.operator || '未分派' }}</text>
          <text>{{ fmt(task.startTime) }}</text>
        </view>
      </view>
      <view v-if="!filtered.length" class="empty">
        <view class="emptyIcon">☰</view>
        <view>暂无待办任务</view>
        <view class="emptyTip">下拉刷新，或切换作业类型</view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad, onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { request, token } from '@/utils/request'

const types = [
  { label: '全部', value: '' },
  { label: '收货', value: 'receiving' },
  { label: '上架', value: 'grounding' },
  { label: '拣货', value: 'picking' },
  { label: '交接', value: 'handover' },
  { label: '盘点', value: 'check' }
]
const filter = ref('')
const tasks = ref<any[]>([])
const user = ref<any>({})
const online = ref(true)
const error = ref('')
const filtered = computed(() => filter.value ? tasks.value.filter(t => t.type === filter.value) : tasks.value)
const typeLabel = (t: string) => ({ receiving: '收货', grounding: '上架', picking: '拣货', handover: '交接', check: '盘点' } as any)[t] || t
const statusText = (s: number) => s === 0 ? '待作业' : s === 1 ? '进行中' : '已完成'
const fmt = (v?: string) => (v || '').replace('T', ' ').slice(5, 16)

async function load() {
  error.value = ''
  if (!token()) { uni.reLaunch({ url: '/pages/login/index' }); return }
  user.value = uni.getStorageSync('pda.user') || {}
  try {
    tasks.value = await request<any[]>({ url: '/pda/task/list' })
    online.value = true
    uni.setStorageSync('pda.cache.tasks', { at: Date.now(), rows: tasks.value })
  } catch (e) {
    online.value = false
    const cache = uni.getStorageSync('pda.cache.tasks')
    if (cache?.rows) {
      tasks.value = cache.rows
      error.value = '服务器不可达，已加载缓存任务'
    } else {
      error.value = '服务器不可达，且本机没有缓存'
    }
  }
}
function switchType(v: string) { filter.value = v }
function openTask(task: any) {
  uni.navigateTo({ url: `/pages/task/index?type=${task.type}&id=${task.taskId}` })
}
function scanTask() {
  uni.scanCode({
    success: res => {
      const code = (res.result || '').trim().toUpperCase()
      const task = tasks.value.find(t => (t.code || '').toUpperCase() === code || (t.code || '').toUpperCase().endsWith(code))
      if (task) openTask(task)
      else uni.showToast({ title: '未找到该任务码', icon: 'none' })
    }
  })
}
function goSettings() { uni.navigateTo({ url: '/pages/settings/index' }) }

onLoad(load)
onShow(() => { if (token()) load() })
onPullDownRefresh(async () => { await load(); uni.stopPullDownRefresh() })
</script>

<style scoped>
.page { padding: 24rpx; }
.topbar { display: flex; justify-content: space-between; align-items: center; padding: 12rpx 8rpx 20rpx; }
.name { font-size: 34rpx; font-weight: 700; }
.dev { font-size: 24rpx; color: #6b7280; margin-top: 6rpx; }
.actions { display: flex; align-items: center; gap: 20rpx; }
.scanBtn { background: #1f4f8f; color: #fff; font-size: 28rpx; padding: 14rpx 28rpx; border-radius: 8rpx; }
.gear { font-size: 36rpx; color: #4b5563; }
.tabs { white-space: nowrap; margin-bottom: 16rpx; }
.tab { display: inline-block; padding: 14rpx 28rpx; margin-right: 12rpx; border-radius: 999rpx; background: #fff; color: #4b5563; font-size: 28rpx; }
.tab.active { background: #1f4f8f; color: #fff; }
.banner { padding: 16rpx 20rpx; border-radius: 8rpx; font-size: 26rpx; margin-bottom: 16rpx; }
.banner.error { background: #fff4e5; color: #b45309; }
.banner.off { background: #eef2ff; color: #3730a3; }
.task { background: #fff; border-radius: 12rpx; padding: 24rpx; margin-bottom: 16rpx; }
.row1 { display: flex; justify-content: space-between; align-items: center; }
.code { font-size: 32rpx; font-weight: 700; }
.status { font-size: 24rpx; padding: 6rpx 14rpx; border-radius: 6rpx; }
.s0 { background: #eef2ff; color: #3730a3; }
.s1 { background: #fff7e6; color: #b45309; }
.s2 { background: #ecfdf5; color: #047857; }
.row2 { display: flex; justify-content: space-between; margin-top: 18rpx; font-size: 28rpx; color: #374151; }
.type { font-weight: 600; }
.nums text:first-child { color: #1f4f8f; font-weight: 600; }
.row3 { display: flex; justify-content: space-between; margin-top: 12rpx; font-size: 24rpx; color: #9ca3af; }
.empty { text-align: center; color: #9ca3af; padding: 120rpx 0; font-size: 28rpx; }
.emptyIcon { font-size: 64rpx; margin-bottom: 16rpx; }
.emptyTip { font-size: 24rpx; margin-top: 10rpx; }
</style>
