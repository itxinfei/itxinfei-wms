// 盘点任务实体类
export interface ICheckTaskTableData {
    areaId: number
    areaName: string
    checkCode: string
    checkNum: number
    checkTotal: number
    code: string
    createName: string
    createTime: string
    createUser: number
    differenceNum: number
    dimension: string
    id: number
    logicDel: number
    masterId: number
    ownerId: number
    ownerName: string
    personName: string
    planTaskTime: string
    remark: string
    status: number
    stockTotal: number
    type: string
    updateName: string
    updateTime: string
    updateUser: number
    warehouseId: number
    warehouseName: string
}

export interface ICheckTaskData {
    current: number
    hitCount: boolean
    pages: number
    records: ICheckTaskTableData[]
    searchCount: boolean
    size: number
    total: number
}

export interface ICheckTask {
    code: number
    data: ICheckTaskData
    isError: boolean
    isSuccess: boolean
    msg: string
    path: string
    timestamp: number
}
