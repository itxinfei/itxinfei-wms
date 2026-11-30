import request from '@/utils/request_1'

export const getProcessPage = (params: any) =>
  request({ url: '/process/page', method: 'get', params })

export const getProcessDetail = (id: any) =>
  request({ url: `/process/${id}`, method: 'get' })

export const createProcess = (data: any) =>
  request({ url: '/process', method: 'post', data })

export const completeProcess = (id: any) =>
  request({ url: `/process/${id}/complete`, method: 'put' })

export const cancelProcess = (id: any, reason: string) =>
  request({ url: `/process/${id}/cancel`, method: 'put', data: { reason } })
