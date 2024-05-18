export interface IWarehouseAddCommonData {// 查询保存的数据结构
    id: number
    code: string
    name: string
    status: number
    location ?:string
    address: string
    surface: number
    personName: string
    phone: string
    type: string
    province ?: string
    city ?:string
    area ?:string
    includedNum:number
  }
