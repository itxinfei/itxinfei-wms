/**
 * 作者：心飞为你飞
 * 主页：https://gitee.com/itxinfei
 * 描述：演示环境数据源，按接口路径返回虚构的仓储业务数据，写操作落到浏览器本地
 */

import { bootstrap, commit, getState } from './store'

export const DEMO_ACCOUNT = { user: 'admin', pwd: '123456', tenantCode: 'DEMO' }
export const DEMO_TOKEN = 'demo-session-token'

export const DEMO_USER = {
  id: 1001,
  name: '演示账号',
  username: 'demo',
  nickName: '演示账号',
  tenantCode: 'DEMO',
  tenantName: '心飞仓储演示租户',
  roles: ['admin'],
  permissions: ['*'],
  avatar: ''
}

const SEED_OWNERS = [
  { id: 1, code: 'OW-001', name: '杭州立仓储运有限公司', personName: '周明', phone: '138****6620', address: '杭州市萧山区新塘路 88 号', settleType: '月结', allocationStrategy: 'FEFO', status: 1 },
  { id: 2, code: 'OW-002', name: '优配供应链管理有限公司', personName: '李菁', phone: '139****2841', address: '武汉市东西湖区走马岭物流园', settleType: '月结', allocationStrategy: 'FIFO', status: 1 },
  { id: 3, code: 'OW-003', name: '港通国际物流有限公司', personName: '陈国栋', phone: '136****9034', address: '广州市黄埔区港前路 12 号', settleType: '票结', allocationStrategy: 'FEFO', status: 1 },
  { id: 4, code: 'OW-004', name: '中联冷链食品有限公司', personName: '吴亚楠', phone: '137****5518', address: '长沙市雨花区高桥冷链园', settleType: '月结', allocationStrategy: 'FEFO', status: 2 }
]

const SEED_WAREHOUSES = [
  { id: 1, code: 'WH-01', name: '华东一号仓', region: '湖北武汉', manager: '吴磊', status: 1, mergeStrategy: 'BY_GOODS' },
  { id: 2, code: 'WH-02', name: '华南二号仓', region: '广东广州', manager: '杨帆', status: 1, mergeStrategy: 'BY_GOODS' },
  { id: 3, code: 'WH-03', name: '华中冷链仓', region: '湖南长沙', manager: '何谦', status: 1, mergeStrategy: 'BY_LOCATION' }
]

const SEED_AREAS = [
  { id: 1, code: 'A', name: 'A 区 常温原料', warehouseId: 1, purpose: '原料存储', surface: 1200, includedNum: 320, status: 1, createTime: '2026-03-12 09:20:00' },
  { id: 2, code: 'B', name: 'B 区 常温成品', warehouseId: 1, purpose: '成品存储', surface: 1800, includedNum: 512, status: 1, createTime: '2026-03-12 09:26:00' },
  { id: 3, code: 'C', name: 'C 区 冷链冷藏', warehouseId: 3, purpose: '冷链存储', surface: 640, includedNum: 180, status: 1, createTime: '2026-05-08 14:10:00' },
  { id: 4, code: 'D', name: 'D 区 备件耗材', warehouseId: 1, purpose: '备件存储', surface: 420, includedNum: 120, status: 1, createTime: '2026-06-18 10:32:00' },
  { id: 5, code: 'E', name: 'E 区 越库暂存', warehouseId: 2, purpose: '越库暂存', surface: 360, includedNum: 96, status: 0, createTime: '2026-08-02 16:05:00' }
]

const SEED_GOODS = [
  { id: 1, code: 'GJ-1001', name: '冷轧钢卷 1.2mm', barcode: '6901234500011', typeId: 1, spec: '1250×2500mm', unit: '件', shelfLifeDays: 0, safetyStock: 60, status: 1, ownerId: 1, createTime: '2026-03-15 09:00:00' },
  { id: 2, code: 'GJ-1002', name: '汽车线束连接器', barcode: '6901234500028', typeId: 2, spec: '2.0mm 8 针', unit: '箱', shelfLifeDays: 0, safetyStock: 120, status: 1, ownerId: 2, createTime: '2026-03-15 09:06:00' },
  { id: 3, code: 'GJ-1003', name: '锂电池模组 48V', barcode: '6901234500035', typeId: 3, spec: '48V 32Ah', unit: '托', shelfLifeDays: 730, safetyStock: 40, status: 1, ownerId: 2, createTime: '2026-04-02 11:20:00' },
  { id: 4, code: 'GJ-1004', name: '工业润滑油 200L', barcode: '6901234500042', typeId: 4, spec: '200L / 桶', unit: '桶', shelfLifeDays: 1095, safetyStock: 24, status: 1, ownerId: 3, createTime: '2026-04-18 15:40:00' },
  { id: 5, code: 'GJ-1005', name: '速冻牛肉块 20kg', barcode: '6901234500059', typeId: 5, spec: '20kg / 箱', unit: '箱', shelfLifeDays: 180, safetyStock: 80, status: 1, ownerId: 4, createTime: '2026-05-11 08:30:00' },
  { id: 6, code: 'GJ-1006', name: '瓦楞纸箱 5 层', barcode: '6901234500066', typeId: 6, spec: '600×400×400mm', unit: '捆', shelfLifeDays: 0, safetyStock: 200, status: 1, ownerId: 1, createTime: '2026-05-20 13:15:00' },
  { id: 7, code: 'GJ-1007', name: '不锈钢法兰 DN100', barcode: '6901234500073', typeId: 1, spec: 'DN100 PN16', unit: '箱', shelfLifeDays: 0, safetyStock: 50, status: 1, ownerId: 3, createTime: '2026-06-08 10:02:00' },
  { id: 8, code: 'GJ-1008', name: '冷链药品保温箱', barcode: '6901234500080', typeId: 5, spec: '12L 医用', unit: '件', shelfLifeDays: 0, safetyStock: 30, status: 2, ownerId: 4, createTime: '2026-07-19 09:45:00' }
]

const SEED_GOODS_TYPES = [
  { id: 1, code: 'GT', name: '钢材', remark: '卷板、型材、法兰' },
  { id: 2, code: 'QP', name: '汽配', remark: '线束、连接器' },
  { id: 3, code: 'DZ', name: '电子', remark: '模组、电芯' },
  { id: 4, code: 'HG', name: '化工', remark: '润滑油、助剂' },
  { id: 5, code: 'DP', name: '冷链', remark: '冻品、医药' },
  { id: 6, code: 'BC', name: '包材', remark: '纸箱、缠绕膜' }
]

const SEED_LOCATIONS = [
  { id: 1, code: 'A-01-02-03', areaId: 1, rowNo: 1, colNo: 2, layerNo: 3, type: 'STORAGE', maxNum: 2, status: 2, createTime: '2026-03-14 09:10:00' },
  { id: 2, code: 'A-02-01-01', areaId: 1, rowNo: 2, colNo: 1, layerNo: 1, type: 'STORAGE', maxNum: 2, status: 2, createTime: '2026-03-14 09:12:00' },
  { id: 3, code: 'B-01-03-02', areaId: 2, rowNo: 1, colNo: 3, layerNo: 2, type: 'PICK', maxNum: 3, status: 2, createTime: '2026-03-14 09:20:00' },
  { id: 4, code: 'B-04-02-05', areaId: 2, rowNo: 4, colNo: 2, layerNo: 5, type: 'STORAGE', maxNum: 3, status: 1, createTime: '2026-03-14 09:24:00' },
  { id: 5, code: 'C-01-01-02', areaId: 3, rowNo: 1, colNo: 1, layerNo: 2, type: 'STORAGE', maxNum: 2, status: 2, createTime: '2026-05-09 10:05:00' },
  { id: 6, code: 'D-02-04-01', areaId: 4, rowNo: 2, colNo: 4, layerNo: 1, type: 'TEMP', maxNum: 4, status: 3, createTime: '2026-06-19 11:30:00' }
]

/** 入库单：type 采购 PURCHASE / 退货 RETURN / 调拨 TRANSFER；status 1 新建 2 收货中 4 收货完成 5 上架中 6 上架完成 3 已取消 */
const SEED_RECEIPTS = [
  { id: 1, code: 'RK202612010001', ownerId: 1, warehouseId: 1, type: 'PURCHASE', status: 1, planNum: 128, receivedNum: 0, goodsId: 1, batchNo: 'B20261201', produceDate: '2026-11-20', expireDate: '2027-11-20', planArriveTime: '2026-12-01 10:30:00', createTime: '2026-12-01 08:20:11', remark: '早班优先收货' },
  { id: 2, code: 'RK202612010002', ownerId: 2, warehouseId: 1, type: 'PURCHASE', status: 2, planNum: 96, receivedNum: 64, goodsId: 2, batchNo: 'B20261128', produceDate: '2026-11-18', expireDate: '2028-11-18', planArriveTime: '2026-12-01 09:00:00', createTime: '2026-12-01 08:42:05', remark: '质检已放行' },
  { id: 3, code: 'RK202612010003', ownerId: 4, warehouseId: 3, type: 'TRANSFER', status: 1, planNum: 60, receivedNum: 0, goodsId: 5, batchNo: 'B20261130', produceDate: '2026-11-30', expireDate: '2027-05-30', planArriveTime: '2026-12-01 12:00:00', createTime: '2026-12-01 09:05:37', remark: '全程 -18℃ 冷链' },
  { id: 4, code: 'RK202612010004', ownerId: 3, warehouseId: 2, type: 'RETURN', status: 4, planNum: 34, receivedNum: 34, goodsId: 4, batchNo: 'B20261115', produceDate: '2026-11-15', expireDate: '2028-11-15', planArriveTime: '2026-12-01 08:30:00', createTime: '2026-12-01 09:31:20', remark: '客户退货待复检' },
  { id: 5, code: 'RK202612010005', ownerId: 1, warehouseId: 1, type: 'PURCHASE', status: 5, planNum: 240, receivedNum: 240, goodsId: 6, batchNo: 'B20261201', produceDate: '2026-12-01', expireDate: '2028-12-01', planArriveTime: '2026-12-01 08:00:00', createTime: '2026-12-01 10:02:48', remark: '' },
  { id: 6, code: 'RK202612010006', ownerId: 2, warehouseId: 1, type: 'PURCHASE', status: 1, planNum: 72, receivedNum: 0, goodsId: 3, batchNo: 'B20261129', produceDate: '2026-11-29', expireDate: '2029-11-29', planArriveTime: '2026-12-01 14:00:00', createTime: '2026-12-01 10:26:09', remark: '危包证随货' },
  { id: 7, code: 'RK202612010007', ownerId: 3, warehouseId: 2, type: 'PURCHASE', status: 6, planNum: 118, receivedNum: 116, goodsId: 7, batchNo: 'B20261122', produceDate: '2026-11-22', expireDate: '2028-11-22', planArriveTime: '2026-11-30 16:00:00', createTime: '2026-12-01 10:48:33', remark: '短装 2 箱待补' },
  { id: 8, code: 'RK202612010008', ownerId: 4, warehouseId: 3, type: 'TRANSFER', status: 3, planNum: 48, receivedNum: 0, goodsId: 8, batchNo: 'B20261201', produceDate: '2026-12-01', expireDate: '2027-12-01', planArriveTime: '2026-12-01 11:00:00', createTime: '2026-12-01 11:15:52', remark: '上游取消' }
]

/** 上架任务 */
const SEED_GROUNDINGS = [
  { id: 1, code: 'SJ202612010001', receiptCode: 'RK202612010002', ownerName: '优配供应链管理有限公司', warehouseName: '华东一号仓', goodsName: '汽车线束连接器', batchNo: 'B20261128', planNum: 96, finishedNum: 0, status: 1, locationCode: 'B-01-03-02', createTime: '2026-12-01 08:45:12' },
  { id: 2, code: 'SJ202612010002', receiptCode: 'RK202612010003', ownerName: '中联冷链食品有限公司', warehouseName: '华中冷链仓', goodsName: '速冻牛肉块 20kg', batchNo: 'B20261130', planNum: 60, finishedNum: 0, status: 1, locationCode: 'C-01-01-02', createTime: '2026-12-01 09:08:41' },
  { id: 3, code: 'SJ202612010003', receiptCode: 'RK202612010005', ownerName: '杭州立仓储运有限公司', warehouseName: '华东一号仓', goodsName: '瓦楞纸箱 5 层', batchNo: 'B20261201', planNum: 240, finishedNum: 240, status: 3, locationCode: 'A-02-01-01', createTime: '2026-12-01 10:06:20' },
  { id: 4, code: 'SJ202612010004', receiptCode: 'RK202612010004', ownerName: '港通国际物流有限公司', warehouseName: '华南二号仓', goodsName: '工业润滑油 200L', batchNo: 'B20261115', planNum: 34, finishedNum: 34, status: 3, locationCode: 'D-02-04-01', createTime: '2026-12-01 09:35:07' },
  { id: 5, code: 'SJ202612010005', receiptCode: 'RK202612010006', ownerName: '优配供应链管理有限公司', warehouseName: '华东一号仓', goodsName: '锂电池模组 48V', batchNo: 'B20261129', planNum: 72, finishedNum: 0, status: 1, locationCode: 'A-01-02-03', createTime: '2026-12-01 10:28:55' }
]

/** 出库单：status 1 新建 2 拣货中 4 拣货完成 5 交接中 6 交接完成 3 已取消 */
const SEED_OUTBOUNDS = [
  { id: 1, code: 'CK202612010001', ownerName: '优配供应链管理有限公司', warehouseName: '华东一号仓', carrierName: '德邦快运', goodsNum: 96, status: 2, planOutTime: '2026-12-01 16:00:00', createTime: '2026-12-01 08:12:30' },
  { id: 2, code: 'CK202612010002', ownerName: '杭州立仓储运有限公司', warehouseName: '华东一号仓', carrierName: '顺丰供应链', goodsNum: 128, status: 1, planOutTime: '2026-12-02 09:00:00', createTime: '2026-12-01 08:36:18' },
  { id: 3, code: 'CK202612010003', ownerName: '中联冷链食品有限公司', warehouseName: '华中冷链仓', carrierName: '顺丰冷链', goodsNum: 60, status: 6, planOutTime: '2026-12-01 12:00:00', createTime: '2026-12-01 07:20:44' },
  { id: 4, code: 'CK202612010004', ownerName: '港通国际物流有限公司', warehouseName: '华南二号仓', carrierName: '京东物流', goodsNum: 34, status: 1, planOutTime: '2026-12-03 10:00:00', createTime: '2026-12-01 09:02:07' },
  { id: 5, code: 'CK202612010005', ownerName: '优配供应链管理有限公司', warehouseName: '华东一号仓', carrierName: '顺丰供应链', goodsNum: 72, status: 5, planOutTime: '2026-12-02 14:00:00', createTime: '2026-12-01 09:48:26' },
  { id: 6, code: 'CK202612010006', ownerName: '杭州立仓储运有限公司', warehouseName: '华南二号仓', carrierName: '德邦快运', goodsNum: 240, status: 3, planOutTime: '2026-12-02 08:00:00', createTime: '2026-12-01 10:12:59' }
]

/** 拣货任务：status 0 待分配 1 进行中 2 已完成 3 已取消 */
const SEED_PICKINGS = [
  { id: 1, code: 'JH202612010001', outboundCode: 'CK202612010001', warehouseName: '华东一号仓', ownerName: '优配供应链管理有限公司', pickingNum: 96, realNum: 62, personName: '李文涛', status: 1, createTime: '2026-12-01 08:16:12' },
  { id: 2, code: 'JH202612010002', outboundCode: 'CK202612010005', warehouseName: '华东一号仓', ownerName: '优配供应链管理有限公司', pickingNum: 72, realNum: 0, personName: '周雨桐', status: 1, createTime: '2026-12-01 09:52:03' },
  { id: 3, code: 'JH202612010003', outboundCode: 'CK202612010003', warehouseName: '华中冷链仓', ownerName: '中联冷链食品有限公司', pickingNum: 60, realNum: 60, personName: '陈国栋', status: 2, createTime: '2026-12-01 07:24:38' },
  { id: 4, code: 'JH202612010004', outboundCode: 'CK202612010002', warehouseName: '华东一号仓', ownerName: '杭州立仓储运有限公司', pickingNum: 128, realNum: 0, personName: '', status: 0, createTime: '2026-12-01 08:40:55' },
  { id: 5, code: 'JH202612010005', outboundCode: 'CK202612010004', warehouseName: '华南二号仓', ownerName: '港通国际物流有限公司', pickingNum: 34, realNum: 0, personName: '', status: 0, createTime: '2026-12-01 09:06:21' }
]

/** 交接任务 */
const SEED_HANDOVERS = [
  { id: 1, code: 'JJ202612010001', outboundCode: 'CK202612010001', warehouseName: '华东一号仓', ownerName: '优配供应链管理有限公司', carrierName: '德邦快运', goodsNum: 62, driverName: '王建国', plateNo: '鄂A·F3286', status: 1, createTime: '2026-12-01 09:18:44' },
  { id: 2, code: 'JJ202612010002', outboundCode: 'CK202612010003', warehouseName: '华中冷链仓', ownerName: '中联冷链食品有限公司', carrierName: '顺丰冷链', goodsNum: 60, driverName: '刘海波', plateNo: '鄂A·D7712', status: 2, createTime: '2026-12-01 09:36:12' },
  { id: 3, code: 'JJ202612010003', outboundCode: 'CK202612010005', warehouseName: '华东一号仓', ownerName: '优配供应链管理有限公司', carrierName: '顺丰供应链', goodsNum: 40, driverName: '张永强', plateNo: '鄂A·H9081', status: 1, createTime: '2026-12-01 10:02:37' }
]

/** 库存 */
const SEED_STOCKS = [
  { id: 1, ownerId: 1, ownerName: '杭州立仓储运有限公司', warehouseName: '华东一号仓', areaName: 'A 区 常温原料', locationName: 'A-01-02-03', goodsId: 1, goodsName: '冷轧钢卷 1.2mm', goodsCode: 'GJ-1001', total: 128, free: 0, freeze: 0, unit: '件', batchNo: 'B20261201', status: 1, createTime: '2026-12-01 08:26:03' },
  { id: 2, ownerId: 2, ownerName: '优配供应链管理有限公司', warehouseName: '华东一号仓', areaName: 'B 区 常温成品', locationName: 'B-01-03-02', goodsId: 2, goodsName: '汽车线束连接器', goodsCode: 'GJ-1002', total: 96, free: 34, freeze: 62, unit: '箱', batchNo: 'B20261128', status: 2, createTime: '2026-12-01 08:46:19' },
  { id: 3, ownerId: 1, ownerName: '杭州立仓储运有限公司', warehouseName: '华东一号仓', areaName: 'A 区 常温原料', locationName: 'A-02-01-01', goodsId: 6, goodsName: '瓦楞纸箱 5 层', goodsCode: 'GJ-1006', total: 240, free: 240, freeze: 0, unit: '捆', batchNo: 'B20261201', status: 1, createTime: '2026-12-01 10:10:45' },
  { id: 4, ownerId: 4, ownerName: '中联冷链食品有限公司', warehouseName: '华中冷链仓', areaName: 'C 区 冷链冷藏', locationName: 'C-01-01-02', goodsId: 5, goodsName: '速冻牛肉块 20kg', goodsCode: 'GJ-1005', total: 60, free: 60, freeze: 0, unit: '箱', batchNo: 'B20261130', status: 1, createTime: '2026-12-01 09:12:51' },
  { id: 5, ownerId: 3, ownerName: '港通国际物流有限公司', warehouseName: '华南二号仓', areaName: 'D 区 备件耗材', locationName: 'D-02-04-01', goodsId: 4, goodsName: '工业润滑油 200L', goodsCode: 'GJ-1004', total: 34, free: 0, freeze: 34, unit: '桶', batchNo: 'B20261115', status: 2, createTime: '2026-12-01 09:40:02' },
  { id: 6, ownerId: 2, ownerName: '优配供应链管理有限公司', warehouseName: '华东一号仓', areaName: 'A 区 常温原料', locationName: 'A-01-02-03', goodsId: 3, goodsName: '锂电池模组 48V', goodsCode: 'GJ-1003', total: 72, free: 72, freeze: 0, unit: '托', batchNo: 'B20261129', status: 1, createTime: '2026-12-01 10:30:26' },
  { id: 7, ownerId: 3, ownerName: '港通国际物流有限公司', warehouseName: '华南二号仓', areaName: 'E 区 越库暂存', locationName: 'D-02-04-01', goodsId: 7, goodsName: '不锈钢法兰 DN100', goodsCode: 'GJ-1007', total: 116, free: 100, freeze: 16, unit: '箱', batchNo: 'B20261122', status: 1, createTime: '2026-12-01 10:52:14' },
  { id: 8, ownerId: 4, ownerName: '中联冷链食品有限公司', warehouseName: '华中冷链仓', areaName: 'C 区 冷链冷藏', locationName: 'C-01-01-02', goodsId: 8, goodsName: '冷链药品保温箱', goodsCode: 'GJ-1008', total: 48, free: 48, freeze: 0, unit: '件', batchNo: 'B20261201', status: 1, createTime: '2026-11-28 11:18:37' }
]

/** 盘点单：status 1 新建 2 一盘 3 一盘完成 4 复盘 5 复盘完成 6 已取消 */
const SEED_CHECKS = [
  { id: 1, code: 'PD202612010001', checkType: 'ALL', dimension: 'HP', ownerName: '杭州立仓储运有限公司', warehouseName: '华东一号仓', goodsTotal: 128, locationTotal: 42, planCheckTime: '2026-12-01 09:00:00', status: 1, createTime: '2026-11-30 16:20:00' },
  { id: 2, code: 'PD202612010002', checkType: 'PART', dimension: 'HP', ownerName: '优配供应链管理有限公司', warehouseName: '华东一号仓', goodsTotal: 96, locationTotal: 28, planCheckTime: '2026-12-01 14:00:00', status: 2, createTime: '2026-11-30 17:05:00' },
  { id: 3, code: 'PD202612010003', checkType: 'ALL', dimension: 'HP', ownerName: '中联冷链食品有限公司', warehouseName: '华中冷链仓', goodsTotal: 60, locationTotal: 18, planCheckTime: '2026-12-02 08:30:00', status: 1, createTime: '2026-12-01 09:10:00' },
  { id: 4, code: 'PD202612010004', checkType: 'PART', dimension: 'HP', ownerName: '港通国际物流有限公司', warehouseName: '华南二号仓', goodsTotal: 34, locationTotal: 12, planCheckTime: '2026-12-02 10:00:00', status: 5, createTime: '2026-11-29 15:40:00' },
  { id: 5, code: 'PD202612010005', checkType: 'ALL', dimension: 'HP', ownerName: '优配供应链管理有限公司', warehouseName: '华东一号仓', goodsTotal: 72, locationTotal: 24, planCheckTime: '2026-12-03 09:30:00', status: 6, createTime: '2026-12-01 10:30:00' }
]

/** 损益单：status 1 待审核 2 已审核 3 已取消 */
const SEED_LOSSES = [
  { id: 1, code: 'SY202612010001', taskCode: 'PD202612010002', ownerName: '优配供应链管理有限公司', warehouseName: '华东一号仓', areaName: 'B 区 常温成品', locationName: 'B-01-03-02', goodsName: '汽车线束连接器', idNum: -2, idMoney: -186, status: 1, approver: '', approveTime: '', createTime: '2026-12-01 10:05:18' },
  { id: 2, code: 'SY202612010002', taskCode: 'PD202612010004', ownerName: '港通国际物流有限公司', warehouseName: '华南二号仓', areaName: 'D 区 备件耗材', locationName: 'D-02-04-01', goodsName: '不锈钢法兰 DN100', idNum: 1, idMoney: 96, status: 1, approver: '', approveTime: '', createTime: '2026-12-01 10:22:40' },
  { id: 3, code: 'SY202612010003', taskCode: 'PD202612010004', ownerName: '中联冷链食品有限公司', warehouseName: '华中冷链仓', areaName: 'C 区 冷链冷藏', locationName: 'C-01-01-02', goodsName: '速冻牛肉块 20kg', idNum: -1, idMoney: -220, status: 2, approver: '吴磊', approveTime: '2026-12-01 11:20:00', createTime: '2026-11-30 16:41:02' }
]

/** 设备 */
const SEED_DEVICES = [
  { id: 1, code: 'SN-WM-0041', name: '冷库温湿度传感器', type: 'ENV_SENSOR', warehouseName: '华中冷链仓', areaName: 'C 区 冷链冷藏', online: 1, battery: 86, lastReport: '2026-12-01 11:42:18' },
  { id: 2, code: 'SN-WM-0052', name: '入库口 RFID 读写器', type: 'PDA', warehouseName: '华东一号仓', areaName: 'A 区 常温原料', online: 1, battery: 100, lastReport: '2026-12-01 11:45:02' },
  { id: 3, code: 'SN-WM-0067', name: '拣货位电子标签', type: 'ESL', warehouseName: '华南二号仓', areaName: 'E 区 越库暂存', online: 0, battery: 12, lastReport: '2026-11-30 18:06:37' },
  { id: 4, code: 'SN-WM-0078', name: '库区门磁', type: 'ENV_SENSOR', warehouseName: '华东一号仓', areaName: 'B 区 常温成品', online: 1, battery: 64, lastReport: '2026-12-01 11:40:55' }
]

const SEED_WAVES = [
  { id: 1, code: 'BC202612010001', warehouseName: '华东一号仓', ownerName: '优配供应链管理有限公司', orderNum: 6, pickingNum: 168, realNum: 102, status: 1, createTime: '2026-12-01 08:30:12' },
  { id: 2, code: 'BC202612010002', warehouseName: '华中冷链仓', ownerName: '中联冷链食品有限公司', orderNum: 3, pickingNum: 60, realNum: 60, status: 2, createTime: '2026-12-01 07:30:48' },
  { id: 3, code: 'BC202612010003', warehouseName: '华南二号仓', ownerName: '港通国际物流有限公司', orderNum: 4, pickingNum: 34, realNum: 0, status: 3, createTime: '2026-12-01 09:05:26' }
]

const SEED_PROCESSES = [
  { id: 1, code: 'JG202612010001', type: 1, warehouseName: '华东一号仓', ownerName: '杭州立仓储运有限公司', sourceNum: 20, sourceQty: 20, targetNum: 240, targetQty: 240, status: 2, createTime: '2026-12-01 09:20:15' },
  { id: 2, code: 'JG202612010002', type: 2, warehouseName: '华东一号仓', ownerName: '优配供应链管理有限公司', sourceNum: 60, sourceQty: 60, targetNum: 60, targetQty: 60, status: 1, createTime: '2026-12-01 10:18:42' },
  { id: 3, code: 'JG202612010003', type: 3, warehouseName: '华南二号仓', ownerName: '港通国际物流有限公司', sourceNum: 8, sourceQty: 8, targetNum: 96, targetQty: 96, status: 3, createTime: '2026-12-01 11:02:09' }
]

const SEED_TRANSFERS = [
  { id: 1, code: 'DB202612010001', sourceWarehouseName: '华东一号仓', targetWarehouseName: '华南二号仓', ownerName: '杭州立仓储运有限公司', itemNum: 2, totalQty: 32, status: 1, createTime: '2026-12-01 08:45:30' },
  { id: 2, code: 'DB202612010002', sourceWarehouseName: '华东一号仓', targetWarehouseName: '华东一号仓', ownerName: '杭州立仓储运有限公司', itemNum: 1, totalQty: 48, status: 2, createTime: '2026-12-01 09:30:08' }
]

const SEED_STOCK_RECORDS = [
  { id: 1, createTime: '2026-12-01 08:48:20', type: 'INBOUND', way: 'GROUNDING', code: 'SJ202612010001', locationName: 'B-01-03-02', goodsName: '汽车线束连接器', batchNo: 'B20261128', changeNum: 96, balance: 96, operator: '李文涛' },
  { id: 2, createTime: '2026-12-01 08:28:44', type: 'INBOUND', way: 'GROUNDING', code: 'SJ202612010003', locationName: 'A-02-01-01', goodsName: '瓦楞纸箱 5 层', batchNo: 'B20261201', changeNum: 240, balance: 240, operator: '周雨桐' },
  { id: 3, createTime: '2026-12-01 09:52:11', type: 'OUTBOUND', way: 'PICKING', code: 'JH202612010001', locationName: 'B-01-03-02', goodsName: '汽车线束连接器', batchNo: 'B20261128', changeNum: -62, balance: 34, operator: '陈国栋' },
  { id: 4, createTime: '2026-12-01 10:06:38', type: 'ADJUST', way: 'CHECK', code: 'SY202612010003', locationName: 'C-01-01-02', goodsName: '速冻牛肉块 20kg', batchNo: 'B20261130', changeNum: -1, balance: 59, operator: '吴亚楠' }
]

const SEED_CARRIERS = [
  { id: 1, code: 'CY-001', name: '德邦快运', personName: '王建国', phone: '138****3286', carrierType: '整车 / 零担', status: 1, createTime: '2026-04-02 09:10:00' },
  { id: 2, code: 'CY-002', name: '顺丰供应链', personName: '张永强', phone: '139****9081', carrierType: '快递 / 仓配', status: 1, createTime: '2026-04-02 09:12:00' },
  { id: 3, code: 'CY-003', name: '顺丰冷链', personName: '刘海波', phone: '136****7712', carrierType: '冷链运输', status: 1, createTime: '2026-05-08 14:30:00' },
  { id: 4, code: 'CY-004', name: '京东物流', personName: '赵启明', phone: '137****4415', carrierType: '仓配一体', status: 1, createTime: '2026-05-08 14:32:00' },
  { id: 5, code: 'CY-005', name: '安能物流', personName: '孙志远', phone: '135****6023', carrierType: '零担', status: 0, createTime: '2026-06-20 10:40:00' }
]

/** 种子集合：第一次打开演示站写进浏览器，之后一律读写浏览器里的那一份 */
const SEED = {
  owners: SEED_OWNERS,
  warehouses: SEED_WAREHOUSES,
  areas: SEED_AREAS,
  goods: SEED_GOODS,
  goodsTypes: SEED_GOODS_TYPES,
  locations: SEED_LOCATIONS,
  receipts: SEED_RECEIPTS,
  groundings: SEED_GROUNDINGS,
  outbounds: SEED_OUTBOUNDS,
  pickings: SEED_PICKINGS,
  handovers: SEED_HANDOVERS,
  stocks: SEED_STOCKS,
  checks: SEED_CHECKS,
  losses: SEED_LOSSES,
  devices: SEED_DEVICES,
  waves: SEED_WAVES,
  processes: SEED_PROCESSES,
  transfers: SEED_TRANSFERS,
  stockRecords: SEED_STOCK_RECORDS,
  carriers: SEED_CARRIERS
}

bootstrap(() => JSON.parse(JSON.stringify(SEED)))
const collections = getState().collections

const OWNERS: any[] = collections.owners
const WAREHOUSES: any[] = collections.warehouses
const AREAS: any[] = collections.areas
const GOODS: any[] = collections.goods
const GOODS_TYPES: any[] = collections.goodsTypes
const LOCATIONS: any[] = collections.locations
const RECEIPTS: any[] = collections.receipts
const GROUNDINGS: any[] = collections.groundings
const OUTBOUNDS: any[] = collections.outbounds
const PICKINGS: any[] = collections.pickings
const HANDOVERS: any[] = collections.handovers
const STOCKS: any[] = collections.stocks
const CHECKS: any[] = collections.checks
const LOSSES: any[] = collections.losses
const DEVICES: any[] = collections.devices
const WAVES: any[] = collections.waves
const PROCESSES: any[] = collections.processes
const TRANSFERS: any[] = collections.transfers
const STOCK_RECORDS: any[] = collections.stockRecords
const CARRIERS: any[] = collections.carriers

const pageOf = (list: any[]) => ({
  records: [...list],
  total: list.length,
  current: 1,
  size: list.length,
  pages: 1
})

const byId = (list: any[], id: any) => list.find(item => String(item.id) === String(id)) || {}

const goodsOf = (id: number) => GOODS.find(g => g.id === id) || GOODS[0]

const receiptRow = (item: any) => {
  const goods = goodsOf(item.goodsId)
  return {
    ...item,
    ownerName: ownerName(item.ownerId),
    warehouseName: warehouseName(item.warehouseId),
    goodsCode: goods.code,
    goodsName: goods.name,
    unit: goods.unit
  }
}

const ownerName = (id: number) => OWNERS.find(o => o.id === id)?.name || '未知货主'
const warehouseName = (id: number) => WAREHOUSES.find(w => w.id === id)?.name || '未知仓库'

const demoUserInfo = () => DEMO_USER

/** 写操作落库目标：页面上的新增/编辑/删除直接改内存数组，刷新页面即复位 */
const COLLECTIONS: Record<string, any[]> = {
  '/warehouse': WAREHOUSES,
  '/area': AREAS,
  '/location': LOCATIONS,
  '/goods': GOODS,
  '/goodsType': GOODS_TYPES,
  '/owner': OWNERS,
  '/carrier': CARRIERS,
  '/receipt': RECEIPTS,
  '/grounding': GROUNDINGS,
  '/outbound': OUTBOUNDS,
  '/picking': PICKINGS,
  '/handover': HANDOVERS,
  '/stock': STOCKS,
  '/check': CHECKS,
  '/checkTask': CHECKS,
  '/wave': WAVES,
  '/process': PROCESSES,
  '/transfer': TRANSFERS,
  '/stockRecord': STOCK_RECORDS,
  '/iot/device': DEVICES
}

const nextId = (list: any[]) => list.reduce((max, item) => Math.max(max, Number(item.id) || 0), 0) + 1

/** axios 在 adapter 阶段给到的是序列化后的字符串，这里统一还原成对象 */
const toObject = (value: any) => {
  if (typeof value === 'string') {
    try {
      return JSON.parse(value)
    } catch {
      return {}
    }
  }
  return value || {}
}

const stampNow = () => {
  const d = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** 只处理精确匹配集合路径的写请求，动作型接口（submit/receive 等）交给兜底 */
function demoWrite(path: string, method: string, config: any) {
  const list = COLLECTIONS[path]
  if (!list) return null
  const payload = toObject(config && config.data)
  if (method === 'post') {
    const template = list.length ? { ...list[0] } : {}
    const row = { ...template, ...payload, id: nextId(list), createTime: stampNow() }
    list.unshift(row)
    commit()
    return { code: 200, msg: '新增成功', data: row }
  }
  if (method === 'put') {
    const hit = list.find(item => String(item.id) === String(payload.id))
    if (hit) Object.assign(hit, payload)
    commit()
    return { code: 200, msg: '修改成功', data: hit || null }
  }
  if (method === 'delete') {
    const raw = (config && config.params && (config.params.id ?? config.params.ids)) ?? payload.id
    if (raw !== undefined && raw !== null) {
      String(raw)
        .split(',')
        .forEach(one => {
          const index = list.findIndex(item => String(item.id) === one.trim())
          if (index >= 0) list.splice(index, 1)
        })
    }
    commit()
    return { code: 200, msg: '删除成功', data: null }
  }
  return null
}

/** 按路径返回演示数据，未命中的接口给出安全的空结构，避免页面报错 */
export function resolveDemo(url: string, method: string, config: any): any {
  const path = (url || '').split('?')[0]
  const m = (method || 'get').toLowerCase()

  if (path === '/users/login') {
    return { code: 200, msg: '登录成功', data: { token: DEMO_TOKEN, user: DEMO_USER } }
  }
  if (path === '/users/logout') {
    return { code: 200, msg: '已退出', data: null }
  }
  if (path === '/users/info') {
    return { code: 200, msg: 'ok', data: { user: demoUserInfo() } }
  }

  if (m !== 'get') {
    const writeResult = demoWrite(path, m, config)
    if (writeResult) return writeResult
  }

  if (path === '/home/todo') {
    return {
      code: 200,
      msg: 'ok',
      data: {
        picking: PICKINGS.filter(i => i.status === 0 || i.status === 1).length,
        handover: HANDOVERS.filter(i => i.status === 1).length,
        receiving: RECEIPTS.filter(i => i.status === 1 || i.status === 2).length,
        grounding: GROUNDINGS.filter(i => i.status === 1).length,
        increaseDecrease: LOSSES.filter(i => i.status === 1).length,
        offlineDevice: DEVICES.filter(i => i.online === 0).length
      }
    }
  }
  if (path === '/home/sumList') {
    return { code: 200, msg: 'ok', data: { inbound: 8, receivedNum: 486, outbound: 6, shippedNum: 60, checkDiff: -1 } }
  }
  if (path === '/home/areaUseStatus') {
    return {
      code: 200,
      msg: 'ok',
      data: AREAS.map(a => ({ areaName: a.name, total: a.includedNum, used: Math.round(a.includedNum * 0.82), rate: 82 }))
    }
  }
  if (path === '/home/stockUseStatus') {
    return {
      code: 200,
      msg: 'ok',
      data: {
        owner: [
          { name: OWNERS[0].name, qty: 38420, locations: 128, locationRate: 86 },
          { name: OWNERS[1].name, qty: 29660, locations: 96, locationRate: 74 },
          { name: OWNERS[3].name, qty: 18450, locations: 62, locationRate: 68 },
          { name: OWNERS[2].name, qty: 12980, locations: 44, locationRate: 51 }
        ],
        goods: [
          { name: GOODS[0].name, qty: 12800, locations: 36, locationRate: 82 },
          { name: GOODS[5].name, qty: 9600, locations: 28, locationRate: 66 },
          { name: GOODS[1].name, qty: 8400, locations: 24, locationRate: 61 },
          { name: GOODS[3].name, qty: 6100, locations: 18, locationRate: 47 }
        ]
      }
    }
  }
  if (path === '/iot/overview') {
    return { code: 200, msg: 'ok', data: { deviceTotal: DEVICES.length, onlineNum: 3, offlineNum: 1, p1Alarm: 1, alarmTotal: 3 } }
  }
  if (path === '/ai/status') {
    return { code: 200, msg: 'ok', data: { enabled: false } }
  }

  // 入库
  if (path === '/receipt/page' || path === '/receiptList/page') {
    return { code: 200, msg: 'ok', data: pageOf(RECEIPTS.map(receiptRow)) }
  }
  if (path === '/receipt/status' || path === '/receiptList/status') {
    return { code: 200, msg: 'ok', data: { 1: 3, 2: 1, 4: 1, 5: 1, 6: 1, 3: 1 } }
  }
  if (path === '/receipt/list' || path === '/receiptList/list') {
    return { code: 200, msg: 'ok', data: RECEIPTS.map(receiptRow) }
  }
  if (path === '/receiving/page') {
    return {
      code: 200,
      msg: 'ok',
      data: pageOf(
        RECEIPTS.map(item => ({
          id: item.id,
          code: 'SH' + item.code.slice(2),
          receiptId: item.id,
          planNum: item.planNum,
          receivedNum: item.receivedNum,
          ownerName: ownerName(item.ownerId),
          warehouseName: warehouseName(item.warehouseId),
          status: item.status === 1 ? 0 : item.status === 2 ? 1 : item.status === 3 ? 3 : 2,
          operatorName: item.status >= 2 ? '李文涛' : '',
          startTime: item.status >= 2 ? '2026-12-01 09:05:00' : '',
          endTime: item.status >= 4 ? '2026-12-01 09:40:00' : ''
        }))
      )
    }
  }
  if (path === '/grounding/list' || path === '/grounding/page' || path === '/grounding/pageDetail') {
    return {
      code: 200,
      msg: 'ok',
      data: pageOf(
        GROUNDINGS.map(g => ({
          ...g,
          receiptId: RECEIPTS.find(r => r.code === g.receiptCode)?.id ?? 1
        }))
      )
    }
  }

  // 出库
  if (path === '/outbound/pageDetail' || path === '/outbound/page' || path === '/outboundList/page') {
    return { code: 200, msg: 'ok', data: pageOf(OUTBOUNDS) }
  }
  if (path === '/outbound/status' || path === '/outboundList/status') {
    return { code: 200, msg: 'ok', data: { 1: 2, 2: 1, 3: 1, 4: 0, 5: 1, 6: 1 } }
  }
  if (path === '/wave/page') {
    return { code: 200, msg: 'ok', data: pageOf(WAVES) }
  }
  if (path === '/picking/pageDetail' || path === '/picking/page' || path === '/picking/list') {
    return { code: 200, msg: 'ok', data: pageOf(PICKINGS) }
  }
  if (path === '/handover/pageDetail' || path === '/handover/page' || path === '/handover/list') {
    return {
      code: 200,
      msg: 'ok',
      data: pageOf(
        HANDOVERS.map(h => ({
          deliveryType: '整车提货',
          driverPhone: '138****' + String(3200 + h.id),
          handoverName: '吴磊',
          actualNum: h.goodsNum,
          auditApprover: h.status === 2 ? '何谦' : '',
          ...h
        }))
      )
    }
  }

  // 库存与盘点
  if (path === '/stock/page') {
    return { code: 200, msg: 'ok', data: pageOf(STOCKS.map(s => ({ ...s, locationCode: s.locationName }))) }
  }
  if (path === '/stock/list') {
    return { code: 200, msg: 'ok', data: STOCKS.map(s => ({ ...s, locationCode: s.locationName })) }
  }
  if (path === '/check/pageDetail' || path === '/checkList/page' || path === '/checkList/list') {
    const list = CHECKS.map(c => ({ ...c, type: c.checkType }))
    return { code: 200, msg: 'ok', data: path.endsWith('/list') ? list : pageOf(list) }
  }
  if (path === '/checkTask/pageDetail' || path === '/checkTask/page') {
    return {
      code: 200,
      msg: 'ok',
      data: pageOf(
        CHECKS.map(c => ({
          ...c,
          type: c.checkType,
          taskType: '初始盘点',
          areaName: AREAS[c.id % AREAS.length].name,
          personName: c.status === 1 ? '' : '李文涛'
        }))
      )
    }
  }
  if (path === '/increaseDecrease/pageDetail' || path === '/increaseDecrease/page') {
    return { code: 200, msg: 'ok', data: pageOf(LOSSES) }
  }
  if (path === '/increaseDecrease/sum') {
    return { code: 200, msg: 'ok', data: { addNum: 96, reduceNum: 12, diffNum: -2 } }
  }
  if (path === '/stockRecord/page') {
    return { code: 200, msg: 'ok', data: pageOf(STOCK_RECORDS) }
  }

  // 库内加工 / 调拨
  if (path === '/process/page') {
    return { code: 200, msg: 'ok', data: pageOf(PROCESSES) }
  }
  if (path === '/transfer/page') {
    return { code: 200, msg: 'ok', data: pageOf(TRANSFERS) }
  }

  // 基础资料
  if (path === '/goods/pageDetail' || path === '/goods/page' || (path === '/goods' && m === 'get')) {
    return { code: 200, msg: 'ok', data: pageOf(GOODS.map(g => ({ ...g, ownerName: ownerName(g.ownerId) }))) }
  }
  if (path === '/goods/list' || path === '/goods/vague') {
    return { code: 200, msg: 'ok', data: [...GOODS] }
  }
  if (path === '/goodsType/page' || (path === '/goodsType' && m === 'get')) {
    return { code: 200, msg: 'ok', data: pageOf(GOODS_TYPES) }
  }
  if (path === '/goodsType/vague') {
    return { code: 200, msg: 'ok', data: [...GOODS_TYPES] }
  }
  if (path === '/area/pageDetail' || path === '/area/page') {
    return { code: 200, msg: 'ok', data: pageOf(AREAS.map(a => ({ ...a, warehouseName: warehouseName(a.warehouseId) }))) }
  }
  if (path === '/area' && m === 'get') {
    return { code: 200, msg: 'ok', data: AREAS.map(a => ({ ...a, areaName: a.name })) }
  }
  if (path === '/area/list') {
    return { code: 200, msg: 'ok', data: AREAS.map(a => ({ id: a.id, code: a.code, name: a.name, areaName: a.name, warehouseId: a.warehouseId })) }
  }
  if (path === '/location/pageDetail' || path === '/location/page' || (path === '/location' && m === 'get')) {
    return { code: 200, msg: 'ok', data: pageOf(LOCATIONS.map(l => ({ ...l, areaName: AREAS.find(a => a.id === l.areaId)?.name }))) }
  }
  if (path === '/location/list') {
    return { code: 200, msg: 'ok', data: [...LOCATIONS] }
  }
  if (path === '/owner/page' || (path === '/owner' && m === 'get')) {
    return { code: 200, msg: 'ok', data: pageOf(OWNERS) }
  }
  if (path === '/owner/list' || path === '/owner/vague') {
    return { code: 200, msg: 'ok', data: [...OWNERS] }
  }
  if (path === '/warehouse/list' || path === '/warehouse/page') {
    return { code: 200, msg: 'ok', data: path.endsWith('/list') ? WAREHOUSES : pageOf(WAREHOUSES) }
  }
  if (path === '/warehouse' && m === 'get') {
    return { code: 200, msg: 'ok', data: [...WAREHOUSES] }
  }
  if (path === '/carrier/page' || path === '/carrier/list') {
    return {
      code: 200,
      msg: 'ok',
      data: path.endsWith('/list')
        ? CARRIERS.map(item => ({ id: item.id, name: item.name }))
        : pageOf(CARRIERS)
    }
  }

  // 系统与设备
  if (path === '/users') {
    return {
      code: 200,
      msg: 'ok',
      data: pageOf([
        { id: 1, name: '演示账号', username: 'demo', roleCode: 'ADMIN', email: 'demo@example.com', status: 1, createTime: '2026-03-01 09:00:00' },
        { id: 2, name: '李文涛', username: 'wh.seven', roleCode: 'KEEPER', email: 'wh.seven@example.com', status: 1, createTime: '2026-05-12 14:20:00' },
        { id: 3, name: '周雨桐', username: 'wh.lin', roleCode: 'KEEPER', email: 'wh.lin@example.com', status: 1, createTime: '2026-05-12 14:24:00' },
        { id: 4, name: '陈国栋', username: 'wh.chen', roleCode: 'CHECKER', email: 'wh.chen@example.com', status: 2, createTime: '2026-06-08 10:32:00' }
      ])
    }
  }
  if (path === '/users/roles') {
    return { code: 200, msg: 'ok', data: [{ id: 1, name: '管理员' }, { id: 2, name: '库管员' }, { id: 3, name: '复核员' }] }
  }
  if (path === '/iot/device/list' || path === '/iot/device/page') {
    const list = DEVICES.map(d => ({
      ...d,
      deviceCode: d.code,
      deviceName: d.name,
      deviceType: d.type,
      locationCode: d.code + '-L' + d.id,
      protocol: 'MQTT',
      status: d.online === 1 ? 1 : 0,
      lastHeartbeat: d.lastReport
    }))
    return { code: 200, msg: 'ok', data: path.endsWith('/list') ? list : pageOf(list) }
  }
  if (path === '/ai/channel/page') {
    return {
      code: 200,
      msg: 'ok',
      data: pageOf([
        { id: 1, name: '通义千问生产链路', provider: 'qwen', providerName: '通义千问', baseUrl: 'https://dashscope.aliyuncs.com/v1', model: 'qwen-plus', apiKeyMasked: 'sk-****5f2a', priority: 1, enabled: 1, createTime: '2026-10-12 15:20:00' },
        { id: 2, name: '豆包辅助链路', provider: 'doubao', providerName: '豆包', baseUrl: 'https://ark.cn-beijing.volces.com/api/v3', model: 'doubao-pro', apiKeyMasked: 'ak-****9c31', priority: 2, enabled: 0, createTime: '2026-10-20 11:06:00' }
      ])
    }
  }
  if (path === '/ai/channel/providers') {
    return { code: 200, msg: 'ok', data: [{ value: 'qwen', label: '通义千问' }, { value: 'doubao', label: '豆包' }, { value: 'deepseek', label: 'DeepSeek' }] }
  }

  if (path === '/routes') {
    return { code: 200, msg: 'ok', data: [] }
  }
  if (path === '/pageviews') {
    return { code: 200, msg: 'ok', data: { pv: 1286, uv: 342 } }
  }

  // 详情类：/xxx/{id}
  if (/\/\d+$/.test(path)) {
    const id = path.split('/').pop()
    const pool: any[][] = [
      RECEIPTS.map(receiptRow),
      OUTBOUNDS,
      STOCKS,
      CHECKS,
      LOSSES,
      GOODS,
      LOCATIONS,
      AREAS,
      OWNERS,
      WAVES,
      PROCESSES,
      TRANSFERS,
      STOCK_RECORDS
    ]
    for (const list of pool) {
      const hit = byId(list, id)
      if (hit && hit.id) {
        return { code: 200, msg: 'ok', data: hit }
      }
    }
    return { code: 200, msg: 'ok', data: {} }
  }

  // 兜底：分页给空页，列表给空数组，其余给空对象
  console.info('[demo] 未命中接口', m, path)
  if (path.endsWith('/pageDetail') || path.endsWith('/page')) {
    return { code: 200, msg: 'ok', data: pageOf([]) }
  }
  if (path.endsWith('/list')) {
    return { code: 200, msg: 'ok', data: [] }
  }
  if (m === 'get') {
    return { code: 200, msg: 'ok', data: [] }
  }
  return { code: 200, msg: '操作成功', data: null }
}
