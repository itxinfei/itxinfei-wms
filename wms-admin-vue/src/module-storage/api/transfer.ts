import request from '@/utils/request_1'

export const getTransferPage = (params: any) =>
  request({ url: '/transfer/page', method: 'get', params })

export const getTransferDetail = (id: any) =>
  request({ url: `/transfer/${id}`, method: 'get' })

export const createTransfer = (data: any) =>
  request({ url: '/transfer', method: 'post', data })

export const completeTransfer = (id: any) =>
  request({ url: `/transfer/${id}/complete`, method: 'put' })

export const cancelTransfer = (id: any, reason: string) =>
  request({ url: `/transfer/${id}/cancel`, method: 'put', data: { reason } })
