import request from '@/utils/request'

export const getGroundingPage = (params: any) =>
  request({ url: '/grounding/page', method: 'get', params })

export const distributeGrounding = (data: any) =>
  request({ url: '/grounding/distribute', method: 'post', data })

export const completeGrounding = (data: any) =>
  request({ url: '/grounding/complete', method: 'post', data })
