export interface IOutboundData {
  current?: number
  hitCount?: boolean
  pages?: number
  // records?: ITastTableData[]
  searchCount?: boolean
  size?: number
  total?: number
}

export interface IOutboundReturnData {
  code?: number
  data?: IOutboundData
  isError?: boolean
  isSuccess?: boolean
  msg?: string
  path?: string
  timestamp?: number
}
export interface ITastTableData {
  billCode?: string
  carrierId?: number
  carrierName?: string
  code?: string
  completionTime?: string
  createName?: string
  createTime?: string
  createUser?: number
  deliveryType?: string
  driverName?: string
  driverPhone?: string
  handoverName?: string
  id?: number
  logicDel?: number
  masterId?: number
  outboundCode?: string
  remark?: string
  status?: number
  updateName?: string
  updateTime?: string
  updateUser?: number
}
