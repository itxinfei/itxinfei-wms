export interface IAreaTableData {
  bearingType?: string
  code?: string
  createName?: string
  createTime?: string
  createUser?: number
  id?: number
  includedNum?: number
  logicDel?: number
  name?: string
  personId?: number
  personName?: string
  phone?: string
  remark?: string
  status?: number
  temperatureType?: string
  type?: string
  updateName?: string
  updateTime?: string
  updateUser?: number
  useType?: string
  warehouseId?: number
  warehouseName?: string
}

export interface IAreaData {
  current?: number
  hitCount?: boolean
  pages?: number
  records?: IAreaTableData[]
  searchCount?: boolean
  size?: number
  total?: number
}

export interface IWarehouseReturnData {
  code: number
  data: IAreaData
  isError: boolean
  isSuccess: boolean
  msg: string
  path: string
  timestamp: number
}
