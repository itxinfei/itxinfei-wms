export interface ILocationTableData {
    areaCode: string
    areaId: number
    areaName: string
    bearingType: string
    code: string
    createName: string
    createTime: string
    createUser: number
    goodsName: string
    goodsTotal: number
    id: number
    locationColumn: number
    locationHigh: number
    locationLayer: number
    locationLength: number
    locationRow: number
    locationWidth: number
    logicDel: number
    maxNum: number
    maxVolume: number
    maxWeight: number
    name: string
    ownerId: number
    remark: string
    status: number
    temperatureType: string
    updateName: string
    updateTime: string
    updateUser: number
    useStatus: number
    useType: string
    warehouseCode: string
    warehouseId: number
    warehouseName: string
}

export interface ILocationData {
    current: number
    hitCount: boolean
    pages: number
    records: ILocationTableData[]
    searchCount: boolean
    size: number
    total: number
}

export interface ILocationReturnData {
    code: number
    data: ILocationData
    isError: boolean
    isSuccess: boolean
    msg: string
    path: string
    timestamp: number
}
