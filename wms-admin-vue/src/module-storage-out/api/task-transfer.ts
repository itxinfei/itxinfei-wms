import request from '@/utils/request_1'

// 交接任务分页查询
export const getTaskTransferList = (params: any) =>
  request({
    url: '/handover/pageDetail',
    method: 'get',
    params
  })

// 交接详情
export const getListDetails = (id: any) =>
  request({
    url: `/handover/${id}`,
    method: 'get'
  })
// 删除
export const deleteTaskTransfer = (params: any) =>
  request({
    url: '/handover',
    method: 'delete',
    params
  })
// 新增
export const addTaskTransfer = (data: any) =>
  request({
    url: '/handover',
    method: 'post',
    data
  })
// 编辑
export const updateTaskTransfer = (data: any) =>
  request({
    url: '/handover',
    method: 'put',
    data
  })
// 交接完成
export const pickingConnect = (data: any) =>
  request({
    url: '/handover/complete',
    method: 'put',
    data
  })
// 分配
export const pickingDistribute = (data: any) =>
  request({
    url: '/handover/distribute',
    method: 'put',
    data
  })
