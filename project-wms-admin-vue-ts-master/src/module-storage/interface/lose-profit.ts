export interface ILoseProfitTableData {
    areaName: string
    code: string
    createName: string
    createTime: string
    createUser: number
    goodsName: string
    id: number
    idMoney: number
    idNum: number
    idSource: string
    locationName: string
    logicDel: number
    ownerName: string
    remark: string
    status: number
    stockId: number
    taskCode: string
    taskId: number
    updateName: string
    updateTime: string
    updateUser: number
    warehouseName: string
}

export interface ILoseProfitData {
    current: number
    hitCount: boolean
    pages: number
    records: ILoseProfitTableData[]
    searchCount: boolean
    size: number
    total: number
}

export interface ILoseProfit {
    code: number
    data: ILoseProfitData
    isError: boolean
    isSuccess: boolean
    msg: string
    path: string
    timestamp: number
}
