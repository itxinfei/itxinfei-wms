<template>
  <view :class="['page', isDark ? 'dark' : '']">
    <view class="brand">
      <image class="logo" src="/static/itxinfei-wms-mark-white.png" mode="aspectFit" />
      <view class="title">WMS 手持作业端</view>
      <view class="sub">收货 · 上架 · 拣货 · 交接 · 盘点</view>
    </view>
    <view class="card">
      <view class="label">服务器地址</view>
      <input class="input" v-model="server" placeholder="http://192.168.20.88:8773" />
      <view class="label">账号</view>
      <input class="input" v-model="user" placeholder="账号" />
      <view class="label">密码</view>
      <input class="input" v-model="pwd" password placeholder="密码" />
      <view class="label">租户码</view>
      <input class="input" v-model="tenantCode" placeholder="default" />
      <view class="label">设备编码 <text class="scan" @tap="scanDevice">扫码</text></view>
      <input class="input" v-model="deviceCode" placeholder="DEV-0001" />
      <button class="primary" :disabled="loading" @tap="login">{{ loading ? '登录中...' : '登录并绑定设备' }}</button>
      <button v-if="hasSession" class="offline" @tap="offlineEnter">离线进入（使用上次登录态）</button>
      <view class="tip">未登记设备会被拒绝绑定；同一设备后登录账号会踢掉前一个。离线进入只允许本机已登录过的设备。</view>
    </view>
    <view class="footer" @tap="goSettings">设置与离线队列</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request, serverBase, setServerBase, setToken, token } from '@/utils/request'
import { useTheme } from '@/utils/theme'

const { isDark } = useTheme()
const server = ref(serverBase())
const user = ref('admin')
const pwd = ref('123456')
const tenantCode = ref('default')
const deviceCode = ref('DEV-0001')
const loading = ref(false)
const hasSession = ref(!!token() && !!uni.getStorageSync('pda.user'))

onLoad(() => {
  const saved = uni.getStorageSync('pda.deviceCode')
  if (saved) deviceCode.value = saved
})
function scanDevice() {
  uni.scanCode({
    success: res => {
      const code = (res.result || '').trim().toUpperCase()
      deviceCode.value = code
    }
  })
}
function goSettings() {
  uni.navigateTo({ url: '/pages/settings/index' })
}
function offlineEnter() {
  if (!token()) {
    uni.showToast({ title: '本机没有可用登录态，请联网登录一次', icon: 'none' })
    return
  }
  uni.reLaunch({ url: '/pages/tasks/index' })
}
async function login() {
  if (!server.value || !user.value || !pwd.value || !deviceCode.value) {
    uni.showToast({ title: '请填写完整登录信息', icon: 'none' })
    return
  }
  loading.value = true
  try {
    setServerBase(server.value)
    const data = await request<any>({
      url: '/users/login',
      method: 'POST',
      data: { user: user.value, pwd: pwd.value, tenantCode: tenantCode.value, loginType: 'pda', deviceCode: deviceCode.value.trim() }
    })
    setToken(data.token)
    uni.setStorageSync('pda.deviceCode', deviceCode.value.trim())
    uni.setStorageSync('pda.user', {
      name: data.user?.name || data.user?.username || data.name || user.value,
      deviceCode: deviceCode.value.trim(),
      permissions: data.user?.permissions || []
    })
    uni.reLaunch({ url: '/pages/tasks/index' })
  } catch (e: any) {
    if (String(e?.message || '').includes('设备未授权')) {
      uni.showModal({ title: '设备未授权', content: '该设备编码未在 WMS 设备台账登记，请联系管理员在「物联网监控」新增设备。', showCancel: false })
    } else if (e?.code === 'NETWORK' && token()) {
      uni.showModal({
        title: '服务器不可达',
        content: '当前网络异常，可使用本机上次登录态进入离线工作区，提交将进入待上传队列。',
        confirmText: '离线进入',
        success: res => { if (res.confirm) offlineEnter() }
      })
    } else {
      uni.showToast({ title: e?.message || '登录失败，请检查账号或网络', icon: 'none', duration: 3000 })
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.page { min-height: 100vh; padding: 48rpx 32rpx; box-sizing: border-box; background: linear-gradient(180deg, #1f4f8f 0, #1f4f8f 360rpx, #f3f6fa 360rpx); }
.brand { color: #fff; margin-bottom: 40rpx; }
.logo { width: 96rpx; height: 96rpx; }
.title { font-size: 44rpx; font-weight: 700; margin-top: 24rpx; }
.sub { font-size: 26rpx; opacity: .8; margin-top: 10rpx; }
.card { background: #fff; border-radius: 12rpx; padding: 28rpx 28rpx 36rpx; }
.label { font-size: 28rpx; color: #4b5563; margin: 24rpx 0 10rpx; display: flex; justify-content: space-between; }
.scan { color: #1f4f8f; }
.input { height: 88rpx; border: 1px solid #d8dee8; border-radius: 8rpx; padding: 0 20rpx; font-size: 32rpx; background: #fbfcfe; }
.primary { margin-top: 36rpx; height: 96rpx; line-height: 96rpx; background: #1f4f8f; color: #fff; font-size: 34rpx; border-radius: 8rpx; }
.offline { margin-top: 16rpx; height: 88rpx; line-height: 88rpx; background: #eef2ff; color: #1f4f8f; font-size: 30rpx; border-radius: 8rpx; }
.tip { margin-top: 18rpx; font-size: 24rpx; color: #909399; line-height: 1.6; }
.footer { text-align: center; color: #6b7280; font-size: 26rpx; margin-top: 36rpx; }
.page.dark { background: linear-gradient(180deg, #1f4f8f 0, #1f4f8f 360rpx, #111827 360rpx); }
.page.dark .card { background: #1f2937; }
.page.dark .label { color: #d1d5db; }
.page.dark .input { background: #111827; border-color: #374151; color: #e5e7eb; }
.page.dark .offline { background: #1e3a5f; color: #bfdbfe; }
.page.dark .tip, .page.dark .footer { color: #9ca3af; }
</style>
