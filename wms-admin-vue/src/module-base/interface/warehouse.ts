export interface IWarehouseTableData {
  address: string
  location:string
  createName: string
  createTime: string
  createUser: number
  id: number
  includedNum: number
  logicDel: number
  name: string
  personId: number
  personName: string
  phone: string
  province: string
  remark: string
  status: number
  surface: number
  type: string
  updateName: string
  updateTime: string
  updateUser: number
}

export interface IWarehouseData {
  current: number
  hitCount: boolean
  pages: number
  records: IWarehouseTableData[]
  searchCount: boolean
  size: number
  total: number
}

export interface IWarehouseReturnData {
  code: number
  data: IWarehouseData
  isError: boolean
  isSuccess: boolean
  msg: string
  path: string
  timestamp: number
}
