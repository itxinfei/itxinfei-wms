/**
 * 兼容层：老 WMS 模块（src/module-*）沿用的请求封装。
 * 后端 R 统一返回 code=200，老页面按 code===0 判定成功，这里做一次映射，
 * 避免几十个既有页面逐个改判定逻辑。
 */
import request from './request'

const normalize = (res: any) => {
  if (res && res.code === 200) {
    return { ...res, code: 0, message: res.msg ?? res.message }
  }
  return res
}

const requestCompat: any = (config: any) => request(config).then(normalize)

requestCompat.get = (url: string, config?: any) =>
  requestCompat({ url, method: 'get', ...config })
requestCompat.post = (url: string, data?: any, config?: any) =>
  requestCompat({ url, method: 'post', data, ...config })
requestCompat.put = (url: string, data?: any, config?: any) =>
  requestCompat({ url, method: 'put', data, ...config })
requestCompat.delete = (url: string, config?: any) =>
  requestCompat({ url, method: 'delete', ...config })

export const createAPI = (
  url: string,
  method: any = 'get',
  params: any = undefined,
  data: any = undefined
) => {
  const config: any = { url, method }
  if (params !== undefined) {
    config.params = params
  }
  if (method !== 'get' && data !== undefined) {
    config.data = data
  }
  return requestCompat(config)
}

export const createFormAPI = (url: string, method: any, data: any) =>
  requestCompat({
    url,
    method,
    data,
    headers: { 'Content-Type': 'multipart/form-data' }
  })

export default requestCompat
