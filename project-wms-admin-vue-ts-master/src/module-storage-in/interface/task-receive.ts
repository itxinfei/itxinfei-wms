export interface ITaskReceiveTableData {
    areaId: number
    areaName: string
    code: string
    completionTime: string
    createName: string
    createTime: string
    createUser: number
    differenceNum: number
    id: number
    logicDel: number
    masterId: number
    ownerCode: string
    ownerId: number
    ownerName: string
    planNum: number
    realNum: number
    receiptCode: string
    receiverName: string
    remark: string
    status: number
    updateName: string
    updateTime: string
    updateUser: number
    warehouseId: number
    warehouseName: string
}

export interface ITaskReceiveData {
    current: number
    hitCount: boolean
    pages: number
    records: ITaskReceiveTableData[]
    searchCount: boolean
    size: number
    total: number
}

export interface ITaskReceive {
    code: number
    data: ITaskReceiveData
    isError: boolean
    isSuccess: boolean
    msg: string
    path: string
    timestamp: number
}
