export interface IStorageLogTableData {
    alteration: number
    createName: string
    createTime: string
    createUser: number
    id: number
    locationId: number
    logicDel: number
    original: number
    originalFree: number
    remark: string
    result: number
    resultFree: number
    sourceId: number
    status: number
    type: string
    updateName: string
    updateTime: string
    updateUser: number
    locationName:string
    way: string
}

export interface IStorageLogData {
    current: number
    hitCount: boolean
    pages: number
    records: IStorageLogTableData[]
    searchCount: boolean
    size: number
    total: number
}

export interface IStorageLog {
    code: number
    data: IStorageLogData
    isError: boolean
    isSuccess: boolean
    msg: string
    path: string
    timestamp: number
}
