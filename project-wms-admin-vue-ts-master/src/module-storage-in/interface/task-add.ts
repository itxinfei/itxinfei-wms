export interface ITaskAddTableData {
    areaId: number
    areaName: string
    code: string
    completionTime: string
    createName: string
    createTime: string
    createUser: number
    differenceNum: number
    groundingNum: number
    id: number
    logicDel: number
    masterId: number
    ownerCode: string
    ownerId: number
    ownerName: string
    personName: string
    planNum: number
    realNum: number
    receiptCode: string
    remark: string
    status: number
    updateName: string
    updateTime: string
    updateUser: number
    warehouseId: number
    warehouseName: string
}

export interface ITaskAddData {
    current: number
    hitCount: boolean
    pages: number
    records: ITaskAddTableData[]
    searchCount: boolean
    size: number
    total: number
}

export interface ITaskAdd {
    code: number
    data: ITaskAddData
    isError: boolean
    isSuccess: boolean
    msg: string
    path: string
    timestamp: number
}
