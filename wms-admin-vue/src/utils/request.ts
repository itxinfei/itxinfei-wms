import axios, { type AxiosRequestConfig, type Method } from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UserModule } from '@/store/modules/user'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000
})

function newRequestId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`
}

request.interceptors.request.use(
  config => {
    if (UserModule.token) {
      config.headers.Authorization = `Bearer ${UserModule.token}`
    }
    const method = (config.method || 'get').toUpperCase()
    if (method !== 'GET' && !config.headers['X-Request-Id']) {
      config.headers['X-Request-Id'] = newRequestId()
    }
    return config
  },
  error => Promise.reject(error)
)

let reloginShowing = false

request.interceptors.response.use(
  response => {
    // 后端约定：业务失败也是 HTTP 200 + code≠200
    const res = response.data
    if (res && typeof res.code === 'number' && res.code !== 200) {
      if (res.code === 401) {
        handleRelogin()
        return Promise.reject(new Error(res.message || '登录已失效'))
      }
      ElMessage({ message: res.message || '操作失败', type: 'error', duration: 3000 })
      return Promise.reject(new Error(res.message || '操作失败'))
    }
    return res
  },
  error => {
    const status = error.response ? error.response.status : 0
    if (status === 401) {
      handleRelogin()
      return Promise.reject(error)
    }
    const res = (error.response && error.response.data) || {}
    ElMessage({
      message: res.message || error.message || '网络异常',
      type: 'error',
      duration: 3000
    })
    return Promise.reject(error)
  }
)

function handleRelogin() {
  if (reloginShowing) {
    return
  }
  reloginShowing = true
  ElMessageBox.confirm('登录状态已失效，请重新登录', '提示', {
    confirmButtonText: '重新登录',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(() => {
      UserModule.ResetToken()
      location.reload()
    })
    .catch(() => {
      /* 用户取消则停留在当前页 */
    })
    .finally(() => {
      reloginShowing = false
    })
}

export const createAPI = (
  url: string,
  method: Method = 'get',
  params: any = undefined,
  data: any = undefined
) => {
  const config: AxiosRequestConfig = { url, method }
  if (params !== undefined) {
    config.params = params
  }
  if (method !== 'get' && data !== undefined) {
    config.data = data
  }
  return request(config)
}

export const createFormAPI = (url: string, method: Method, data: any) => {
  const config: AxiosRequestConfig = {
    url,
    method,
    data,
    headers: { 'Content-Type': 'multipart/form-data' }
  }
  return request(config)
}

export default request
