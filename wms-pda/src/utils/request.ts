function defaultBase(): string {
  // 统一默认指向局域网 WMS 服务，手持机与 H5 壳都不能访问 loopback；现场可在登录页改成实际地址。
  let base = 'http://192.168.20.88:8773'
  // #ifdef APP-PLUS
  base = 'http://192.168.20.88:8773'
  // #endif
  return base
}

export function serverBase(): string {
  return (uni.getStorageSync('pda.server') || defaultBase()).replace(/\/+$/, '')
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
    const method = options.method || 'GET'
    const header: Record<string, string> = {}
    if (token()) {
      header.Authorization = `Bearer ${token()}`
    }
    if (method !== 'GET') {
      // 重试必须复用同一 requestId，服务端才能按 X-Request-Id 去重
      const body = options.data || {}
      header['X-Request-Id'] = String(body.requestId || body.clientSeq || clientSeq('REQ'))
    }
    uni.request({
      url: serverBase() + options.url,
      method,
      data: options.data,
      timeout: 15000,
      header,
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
        reject(Object.assign(new Error(body.message || body.msg || '请求失败'), {
          code: body.code,
          httpStatus: res.statusCode
        }))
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
