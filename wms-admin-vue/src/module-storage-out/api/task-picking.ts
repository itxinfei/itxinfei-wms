import request from '@/utils/request_1'

// 货主分页查询
export const getPickingList = (params: any) =>
  request({
    url: '/picking/pageDetail',
    method: 'get',
    params
  })

// 货主详情
export const getListDetails = (id: any) =>
  request({
    url: `/picking/${id}`,
    method: 'get'
  })
// 删除
export const deletePicking = (params: any) =>
  request({
    url: '/picking',
    method: 'delete',
    params
  })
// 新增
export const addPicking = (data: any) =>
  request({
    url: '/picking',
    method: 'post',
    data
  })
// 编辑
export const updatePicking = (data: any) =>
  request({
    url: '/picking',
    method: 'put',
    data
  })
// 拣货完成
export const pickingComplete = (data: any) =>
  request({
    url: '/picking/complete',
    method: 'put',
    data
  })
// 分配
export const pickingDistribute = (data: any) =>
  request({
    url: '/picking/distribute',
    method: 'put',
    data
  })
