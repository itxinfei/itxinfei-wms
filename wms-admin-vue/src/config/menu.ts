/**
 * 侧边栏菜单分组配置。
 * routes 里填路由 name（见 src/router/index.ts），没挂载（无权限/未启用）的路由会自动隐藏，
 * 没有在这里登记的路由会落到「其他」分组，避免新增页面漏配就从菜单消失。
 */
export interface MenuGroupConfig {
  key: string
  title: string
  icon: string
  routes: string[]
}

export const MENU_GROUPS: MenuGroupConfig[] = [
  {
    key: 'group:base',
    title: '基础资料',
    icon: 'OfficeBuilding',
    routes: ['Warehouse', 'Area', 'Location', 'LocationView', 'GoodsType', 'Goods', 'GoodsOwner', 'Carrier']
  },
  {
    key: 'group:inbound',
    title: '入库作业',
    icon: 'Box',
    routes: ['ListIn', 'ListInTaskReceive', 'ListInTaskAdd']
  },
  {
    key: 'group:outbound',
    title: '出库作业',
    icon: 'TakeawayBox',
    routes: ['OutboundList', 'WaveList', 'PickingTask', 'HandoverTask']
  },
  {
    key: 'group:stock',
    title: '库存与盘点',
    icon: 'Coin',
    routes: ['CheckList', 'CheckTask', 'StorageLossProfit', 'InnerProcessList', 'TransferList', 'StockList', 'StockRecord']
  },
  {
    key: 'group:device',
    title: '智能与设备',
    icon: 'Monitor',
    routes: ['IotManage', 'AiAssistant', 'AiChannelConfig']
  },
  {
    key: 'group:system',
    title: '系统管理',
    icon: 'Setting',
    routes: ['UserAdmin']
  }
]

/** 未归类的路由统一放到这个分组 */
export const FALLBACK_GROUP = { key: 'group:other', title: '其他', icon: 'Menu' }
