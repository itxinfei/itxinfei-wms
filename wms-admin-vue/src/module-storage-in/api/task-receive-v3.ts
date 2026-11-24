import request from '@/utils/request'

export const getReceivingPage = (params: any) =>
  request({ url: '/receiving/page', method: 'get', params })

export const getReceiving = (id: any) => request({ url: `/receiving/${id}`, method: 'get' })

export const distributeReceiving = (data: any) =>
  request({ url: '/receiving/distribute', method: 'post', data })

export const receiveGoods = (data: any) => request({ url: '/receiving/receive', method: 'post', data })

export const completeReceiving = (id: any) =>
  request({ url: '/receiving/complete', method: 'post', data: { id } })
