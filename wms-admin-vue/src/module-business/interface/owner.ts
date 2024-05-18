export interface IOwnerTableData {
  address?: string
  area?: string
  city?: string
  code?: string
  createName?: string
  createTime?: string
  createUser?: number
  email?: string
  id?: number
  location?: string
  logicDel?: number
  name?: string
  personName?: string
  phone?: string
  province?: string
  remark?: string
  status?: number
  updateName?: string
  updateTime?: string
  updateUser?: number
}

export interface IOwnerData {
  current?: number
  hitCount?: boolean
  pages?: number
  records?: IOwnerTableData[]
  searchCount?: boolean
  size?: number
  total?: number
}

export interface IOwnerReturnData {
  code: number
  data: IOwnerData
  isError: boolean
  isSuccess: boolean
  msg: string
  path: string
  timestamp: number
}
