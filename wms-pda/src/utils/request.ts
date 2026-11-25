const DEFAULT_BASE = 'http://127.0.0.1:8773'

export function serverBase(): string {
  return (uni.getStorageSync('pda.server') || DEFAULT_BASE).replace(/\/+$/, '')
}
export function setServerBase(value: string) {
  uni.setStorageSync('pda.server', value.replace(/\/+$/, ''))
}
export function token(): string {
  return uni.getStorageSync('pda.token') || ''
}
export function setToken(value: string) {
  uni.setStorageSync('pda.token', value)
}
export function clearSession() {
  uni.removeStorageSync('pda.token')
  uni.removeStorageSync('pda.user')
}

export function request<T = any>(options: { url: string; method?: 'GET' | 'POST' | 'PUT' | 'DELETE'; data?: any }): Promise<T> {
  return new Promise((resolve, reject) => {
    uni.request({
      url: serverBase() + options.url,
      method: options.method || 'GET',
      data: options.data,
      timeout: 15000,
      header: token() ? { Authorization: `Bearer ${token()}` } : {},
      success: res => {
        const body: any = res.data || {}
        if (body.code === 200) {
          resolve(body.data as T)
          return
        }
        if (body.code === 401) {
          clearSession()
          uni.reLaunch({ url: '/pages/login/index' })
        }
        uni.showToast({ title: body.message || body.msg || '请求失败', icon: 'none', duration: 2500 })
        reject(new Error(body.message || body.msg || '请求失败'))
      },
      fail: err => {
        uni.showToast({ title: '网络异常，请检查服务器地址', icon: 'none', duration: 2500 })
        reject(Object.assign(err, { code: 'NETWORK' }))
      }
    })
  })
}

export function clientSeq(deviceCode: string): string {
  return `${deviceCode}-${Date.now()}-${Math.floor(Math.random() * 1000)}`
}
