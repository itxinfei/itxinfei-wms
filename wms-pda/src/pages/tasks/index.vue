<template>
  <view :class="['page', isDark ? 'dark' : '']">
    <view class="topbar">
      <view class="user">
        <view class="name">{{ user.name || '作业员' }}</view>
        <view class="dev">{{ user.deviceCode || '-' }} · {{ online ? '在线' : '离线' }}</view>
      </view>
      <view class="actions">
        <view class="docBtn" @tap="goDocuments">单据</view>
        <view class="gear" @tap="goSettings">⚙</view>
      </view>
    </view>

    <view class="filterRow">
      <picker class="picker" mode="selector" :range="warehouseNames" :value="warehouseIndex" @change="changeWarehouse">
        <view class="pickerText">{{ warehouseIndex === 0 ? '全部仓库' : warehouseNames[warehouseIndex] }}</view>
      </picker>
      <view class="scanBar">
        <input
          class="scanInput"
          v-model="scanText"
          :focus="scanFocus"
          confirm-type="search"
          placeholder="扫描/输入任务码"
          @confirm="handleScanText"
        />
        <view class="scanBtn" @tap="scanTask">扫码</view>
      </view>
    </view>

    <scroll-view class="tabs" scroll-x>
      <view v-for="t in types" :key="t.value" :class="['tab', filter === t.value ? 'active' : '']" @tap="switchType(t.value)">{{ t.label }}</view>
    </scroll-view>

    <view v-if="error" class="banner error">{{ error }}</view>
    <view v-if="!online" class="banner off">当前离线，展示本机缓存任务；提交会进入待上传队列。</view>
    <view v-if="online && stale" class="banner warn">缓存数据已超过 24 小时，可能过时，请下拉刷新。</view>

    <view class="list">
      <view v-for="task in filtered" :key="task.type + task.taskId" :class="['task', overdue(task) ? 'overdue' : '']" @tap="openTask(task)">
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
        <view v-if="task.waitMinutes > 0" class="wait">{{ overdue(task) ? '已超时 · ' : '' }}等待 {{ waitText(task.waitMinutes) }}</view>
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
import { dbGet, dbSet } from '@/utils/offline'
import { useTheme } from '@/utils/theme'

const { isDark } = useTheme()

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
const stale = ref(false)
const scanText = ref('')
const scanFocus = ref(false)
const warehouses = ref<any[]>([])
const warehouseIndex = ref(0)
const warehouseNames = computed(() => ['全部仓库', ...warehouses.value.map(w => w.name || w.code)])
const selectedWarehouse = computed(() => warehouseIndex.value === 0 ? null : warehouses.value[warehouseIndex.value - 1])
const filtered = computed(() => {
  const warehouseId = selectedWarehouse.value ? String(selectedWarehouse.value.id) : ''
  return tasks.value.filter(t => {
    if (filter.value && t.type !== filter.value) return false
    if (warehouseId && String(t.warehouseId) !== warehouseId) return false
    return true
  })
})
const typeLabel = (t: string) => ({ receiving: '收货', grounding: '上架', picking: '拣货', handover: '交接', check: '盘点' } as any)[t] || t
const statusText = (s: number) => s === 0 ? '待作业' : s === 1 ? '进行中' : '已完成'
const fmt = (v?: string) => (v || '').replace('T', ' ').slice(5, 16)
const waitText = (m: number) => m >= 60 ? `${Math.floor(m / 60)}小时${m % 60}分` : `${m}分钟`
const overdue = (task: any) => task.status === 0 && Number(task.waitMinutes || 0) >= 120

async function load() {
  error.value = ''
  stale.value = false
  if (!token()) { uni.reLaunch({ url: '/pages/login/index' }); return }
  user.value = uni.getStorageSync('pda.user') || {}
  try {
    const [nextTasks, nextWarehouses] = await Promise.all([
      request<any[]>({ url: '/pda/task/list' }),
      request<any[]>({ url: '/warehouse/list' })
    ])
    tasks.value = nextTasks
    warehouses.value = nextWarehouses || []
    online.value = true
    await dbSet('pda.cache.tasks', { at: Date.now(), rows: tasks.value })
    await dbSet('pda.cache.warehouses', { at: Date.now(), rows: warehouses.value })
  } catch (e) {
    online.value = false
    const cache = await dbGet<any>('pda.cache.tasks')
    const wh = await dbGet<any>('pda.cache.warehouses')
    if (cache?.rows) {
      tasks.value = cache.rows
      stale.value = Date.now() - Number(cache.at || 0) > 24 * 60 * 60 * 1000
      error.value = stale.value ? '服务器不可达，已加载超过 24 小时的缓存' : '服务器不可达，已加载缓存任务'
    } else {
      error.value = '服务器不可达，且本机没有缓存'
    }
    if (wh?.rows) warehouses.value = wh.rows
  }
}
function switchType(v: string) { filter.value = v }
function changeWarehouse(e: any) { warehouseIndex.value = Number(e.detail.value) }
function openTask(task: any) {
  uni.navigateTo({ url: `/pages/task/index?type=${task.type}&id=${task.taskId}` })
}
function findAndOpen(code: string) {
  const upper = code.trim().toUpperCase()
  if (!upper) return
  const task = tasks.value.find(t => (t.code || '').toUpperCase() === upper || (t.code || '').toUpperCase().endsWith(upper))
  if (task) {
    scanText.value = ''
    openTask(task)
  } else {
    uni.showToast({ title: '未找到该任务码', icon: 'none' })
  }
}
function handleScanText() {
  findAndOpen(scanText.value)
}
function scanTask() {
  uni.scanCode({
    success: res => findAndOpen(res.result || ''),
    fail: () => uni.showToast({ title: '扫码取消或失败', icon: 'none' })
  })
}
function goSettings() { uni.navigateTo({ url: '/pages/settings/index' }) }
function goDocuments() { uni.navigateTo({ url: '/pages/document/index' }) }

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
.docBtn { padding: 8rpx 18rpx; border-radius: 8rpx; background: #eef2ff; color: #1f4f8f; font-size: 24rpx; }
.filterRow { display: flex; gap: 12rpx; margin-bottom: 16rpx; }
.picker { width: 210rpx; height: 76rpx; line-height: 76rpx; background: #fff; border-radius: 8rpx; padding: 0 18rpx; font-size: 26rpx; color: #374151; }
.pickerText { overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.scanBar { flex: 1; display: flex; background: #fff; border-radius: 8rpx; overflow: hidden; }
.scanInput { flex: 1; height: 76rpx; padding: 0 18rpx; font-size: 28rpx; }
.scanBtn { width: 108rpx; line-height: 76rpx; text-align: center; background: #1f4f8f; color: #fff; font-size: 26rpx; }
.tabs { white-space: nowrap; margin-bottom: 16rpx; }
.tab { display: inline-block; padding: 14rpx 28rpx; margin-right: 12rpx; border-radius: 999rpx; background: #fff; color: #4b5563; font-size: 28rpx; }
.tab.active { background: #1f4f8f; color: #fff; }
.banner { padding: 16rpx 20rpx; border-radius: 8rpx; font-size: 26rpx; margin-bottom: 16rpx; }
.banner.error { background: #fff4e5; color: #b45309; }
.banner.warn { background: #fef3c7; color: #92400e; }
.banner.off { background: #eef2ff; color: #3730a3; }
.task { background: #fff; border-radius: 12rpx; padding: 24rpx; margin-bottom: 16rpx; border-left: 8rpx solid transparent; }
.task.overdue { border-left-color: #dc2626; background: #fff7f7; }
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
.wait { margin-top: 10rpx; font-size: 22rpx; color: #b45309; }
.empty { text-align: center; color: #9ca3af; padding: 120rpx 0; font-size: 28rpx; }
.emptyIcon { font-size: 64rpx; margin-bottom: 16rpx; }
.emptyTip { font-size: 24rpx; margin-top: 10rpx; }

.page { min-height: 100vh; box-sizing: border-box; background: #f3f6fa; }
.page.dark { background: #111827; }
.page.dark .name, .page.dark .code, .page.dark .row2 { color: #e5e7eb; }
.page.dark .dev, .page.dark .row3, .page.dark .empty, .page.dark .emptyTip { color: #9ca3af; }
.page.dark .picker, .page.dark .scanBar, .page.dark .tab, .page.dark .task { background: #1f2937; }
.page.dark .scanInput { color: #e5e7eb; }
.page.dark .tab { color: #d1d5db; }
.page.dark .task.overdue { background: #3f1d1d; }
.page.dark .docBtn { background: #1e3a5f; color: #bfdbfe; }
</style>
