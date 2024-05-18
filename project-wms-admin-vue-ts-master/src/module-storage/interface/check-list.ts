export interface ICheckListTableData {
    areaCode: string
    areaName: string
    checkNum: number
    createName: string
    createTime: string
    createUser: number
    differenceNum: number
    goodsBarCode: string
    goodsCode: string
    goodsName: string
    id: number
    locationCode: string
    locationName: string
    logicDel: number
    masterId: number
    ownerCode: string
    ownerName: string
    remark: string
    status: number
    stockId: number
    stockNum: number
    updateName: string
    updateTime: string
    updateUser: number
    warehouseCode: string
    warehouseName: string
}

export interface ICheckListData {
    current: number
    hitCount: boolean
    pages: number
    records: ICheckListTableData[]
    searchCount: boolean
    size: number
    total: number
}

export interface ICheckListReturnData {
    code: number
    data: ICheckListData
    isError: boolean
    isSuccess: boolean
    msg: string
    path: string
    timestamp: number
}
