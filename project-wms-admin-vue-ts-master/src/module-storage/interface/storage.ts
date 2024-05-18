
export interface IStorageTableData {
    areaId: number
    areaName: string
    createName: string
    createTime: string
    createUser: number
    free: number
    frozen: number
    goodsCode: string
    goodsId: number
    goodsName: string
    goodsTypeId: number
    id: number
    locationCode: string
    locationId: number
    locationName: string
    logicDel: number
    ownerCode: string
    ownerId: number
    ownerName: string
    remark: string
    status: number
    total: number
    updateName: string
    updateTime: string
    updateUser: number
    warehouseId: number
    warehouseName: string
}

export interface IStorageData {
    current: number
    hitCount: boolean
    pages: number
    records: IStorageTableData[]
    searchCount: boolean
    size: number
    total: number
}

export interface IStorage {
    code: number
    data: IStorageData
    isError: boolean
    isSuccess: boolean
    msg: string
    path: string
    timestamp: number
}
