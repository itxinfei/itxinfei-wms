import request from '@/utils/request'
import { createFormAPI } from '@/utils/request_1'

// 分页查询入库单
export const getReceiptPage = (params: any) =>
  request({ url: '/receipt/page', method: 'get', params })

// 入库单详情
export const getReceipt = (id: any) => request({ url: `/receipt/${id}`, method: 'get' })

// 入库单详情（含明细与阶段）
export const getReceiptDetail = (id: any) => request({ url: `/receipt/detail/${id}`, method: 'get' })

// 入库单阶段数量摘要
export const getReceiptStatus = (params: any = {}) =>
  request({ url: '/receipt/status', method: 'get', params })

// 全部入库单（用于任务页回显单号）
export const getAllReceipts = (params: any = {}) =>
  request({ url: '/receipt/list', method: 'get', params })

// 入库单明细
export const getReceiptList = (masterId: any) =>
  request({ url: '/receiptList/masterId', method: 'get', params: { masterId } })

// 新增入库单（表头 + lists）
export const addReceipt = (data: any) => request({ url: '/receipt', method: 'post', data })

// 修改入库单
export const updateReceipt = (data: any) => request({ url: '/receipt', method: 'put', data })

// 删除入库单
export const deleteReceipt = (params: any) => request({ url: '/receipt', method: 'delete', params })

// 提交入库单（生成收货任务）
export const submitReceipt = (id: any) => request({ url: '/receipt/submit', method: 'post', data: { id } })

// 取消入库单
export const cancelReceipt = (id: any, reason: string) =>
  request({ url: '/receipt/cancel', method: 'post', data: { id, reason } })

// Excel 导入明细预览（解析后回填表单，不落库）
export const importReceiptPreview = (formData: FormData) =>
  createFormAPI('/receiptList/importPreview', 'post', formData)
