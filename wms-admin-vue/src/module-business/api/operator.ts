import request from '@/utils/request'

// 货主分页查询
export const getOperatorList = (params: any) =>
  request({
    url: '/carrier/page',
    method: 'get',
    params
  })

// 货主详情
export const getListDetails = (id: any) =>
  request({
    url: `/carrier/${id}`,
    method: 'get'
  })

// 删除
export const deleteOperator = (params: any) =>
  request({
    url: '/carrier',
    method: 'delete',
    params
  })
// 新增
export const addOperator = (data: any) =>
  request({
    url: '/carrier',
    method: 'post',
    data
  })
// 编辑
export const updateOperator = (data: any) =>
  request({
    url: '/carrier',
    method: 'put',
    data
  })
// 查询全部货主管理
export const getAllOperator = (params: any) =>
  request({
    url: '/carrier/list',
    method: 'get',
    params
  })
