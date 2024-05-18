export interface IOutboundData {
  current?: number
  hitCount?: boolean
  pages?: number
  // records?: IPickingTableData[]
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
export interface IPickingTableData {
  areaId?: number
  areaName?: string
  code?: string
  completionTime?: string
  createName?: string
  createTime?: string
  createUser?: number
  differenceNum?: number
  id?: number
  logicDel?: number
  masterId?: number
  outboundCode?: string
  ownerCode?: string
  ownerId?: number
  ownerName?: string
  personName?: string
  pickingNum?: number
  realNum?: number
  remark?: string
  status?: number
  updateName?: string
  updateTime?: string
  updateUser?: number
  warehouseId?: number
  warehouseName?: string
  waveCode?: string
}
