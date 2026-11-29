import request from '@/utils/request_1'

// 货主分页查询
export const getOutboundList = (params: any) =>
  request({
    url: '/outbound/pageDetail',
    method: 'get',
    params
  })

// 出库阶段数量摘要
export const getOutboundStatus = (params: any) =>
  request({
    url: '/outbound/status',
    method: 'get',
    params
  })

// 货主详情
export const getListDetails = (id: any) =>
  request({
    url: `/outbound/${id}`,
    method: 'get'
  })
// 查询详情
export const getDetails = (id: any) =>
  request({
    url: `/outbound/detail/${id}`,
    method: 'get'
  })
// 删除
export const deleteOutbound = (params: any) =>
  request({
    url: '/outbound',
    method: 'delete',
    params
  })
// 新增
export const addOutbound = (data: any) =>
  request({
    url: '/outbound',
    method: 'post',
    data
  })
// 编辑
export const updateOutbound = (data: any) =>
  request({
    url: '/outbound',
    method: 'put',
    data
  })
// 取消
export const cancelOutbound = (data: any) =>
  request({
    url: '/outbound/cancel',
    method: 'put',
    data
  })
// 生成波次
export const pickingOutbound = (data: any) =>
  request({
    url: '/outbound/picking',
    method: 'post',
    data
  })
// 批量新增货品
export const addOutboundList = (data: any) =>
  request({
    url: '/outboundList/batch',
    method: 'post',
    data
  })
// 编辑货品明细
export const updateOutboundList = (data: any) =>
  request({
    url: '/outboundList',
    method: 'put',
    data
  })
// 货品明细
export const getOutboundDetailList = (params: any) =>
  request({
    url: '/outboundList/pageDetail',
    method: 'get',
    params
  })
// 删除
export const deleteOutboundList = (params: any) =>
  request({
    url: '/outboundList',
    method: 'delete',
    params
  })
// 货品明细
export const getGoodsDetailList = (params: any) =>
  request({
    url: '/stock/pageDetail',
    method: 'get',
    params
  })
// 查询合计信息
export const getOutboundListTotal = (id: any) =>
  request({
    url: `/outboundList/sum/${id}`,
    method: 'get'
  })
  // 查询出库清单关联的库位id集合
export const getAllOutboundList = (params: any) =>
  request({
    url: '/outboundList/stockIds',
    method: 'get',
    params
  })
  // 删除货品清单
export const deletegoodIdMasterId = (params: any) =>
  request({
    url: '/outboundList/masterId',
    method: 'delete',
    params
  })
