import request from '@/utils/request_1'

export function getWavePage(params: any) {
  return request({ url: '/wave/page', method: 'get', params })
}

export function getWaveDetail(id: number | string) {
  return request({ url: `/wave/detail/${id}`, method: 'get' })
}

export function createWave(data: { ids: number[]; remark?: string }) {
  return request({ url: '/wave', method: 'post', data })
}

export function completeWave(id: number | string) {
  return request({ url: `/wave/${id}/complete`, method: 'put' })
}

export function cancelWave(id: number | string, reason: string) {
  return request({ url: `/wave/${id}/cancel`, method: 'put', data: { reason } })
}
