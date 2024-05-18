import request from '@/utils/request'

// 生成仓库编码
export const generateWarehouseCode = (params:string) =>
  request({
    url: `/codeFactory/next/${params}`,
    method: 'get'
  })
