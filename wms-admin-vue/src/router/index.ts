import { createRouter as createVueRouter, createWebHashHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import Layout from '@/layout/index.vue'

export const constantRoutes: RouteRecordRaw[] = [
  {
    path: '/redirect',
    component: Layout,
    meta: { hidden: true },
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/module-base/pages/redirect/index.vue')
      }
    ]
  },
  {
    path: '/login',
    component: () => import('@/module-base/pages/login/index.vue'),
    meta: { hidden: true, title: '登录' }
  },
  {
    path: '/404',
    component: () => import('@/module-base/pages/error/404.vue'),
    meta: { hidden: true, title: '404' }
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/module-base/pages/dashboard/index.vue'),
        meta: { title: '工作台', icon: 'Odometer', affix: true }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    component: () => import('@/module-base/pages/error/404.vue'),
    meta: { hidden: true, title: '404' }
  }
]

/**
 * 业务路由：页面按批次迁移后在此登记，菜单自动生成（父级不写 meta.title 以免重复出现）。
 */
export const asyncRoutes: RouteRecordRaw[] = [
  {
    path: '/warehouse',
    component: Layout,
    children: [
      {
        path: '',
        name: 'Warehouse',
        component: () => import('@/module-base/pages/warehouse/warehouse/index.vue'),
        meta: { title: '仓库管理', icon: 'OfficeBuilding', permission: 'warehouse:list' }
      }
    ]
  },
  {
    path: '/area',
    component: Layout,
    children: [
      {
        path: '',
        name: 'Area',
        component: () => import('@/module-base/pages/warehouse/area/index.vue'),
        meta: { title: '库区管理', icon: 'Grid', permission: 'area:list' }
      }
    ]
  },
  {
    path: '/location',
    component: Layout,
    children: [
      {
        path: '',
        name: 'Location',
        component: () => import('@/module-base/pages/warehouse/location/index.vue'),
        meta: { title: '库位管理', icon: 'Location', permission: 'location:list' }
      }
    ]
  },
  {
    path: '/location-view',
    component: Layout,
    children: [
      {
        path: '',
        name: 'LocationView',
        component: () => import('@/module-base/pages/warehouse/location-view/index.vue'),
        meta: { title: '库位视图', icon: 'Grid', permission: 'location:list' }
      }
    ]
  },
  {
    path: '/goodsType',
    component: Layout,
    children: [
      {
        path: '',
        name: 'GoodsType',
        component: () => import('@/module-base/pages/goods/goods-type/index.vue'),
        meta: { title: '货品类型', icon: 'Files', permission: 'goods:list' }
      }
    ]
  },
  {
    path: '/goods',
    component: Layout,
    children: [
      {
        path: '',
        name: 'Goods',
        component: () => import('@/module-base/pages/goods/goods/index.vue'),
        meta: { title: '货品管理', icon: 'Goods', permission: 'goods:list' }
      }
    ]
  },
  {
    path: '/owner',
    component: Layout,
    children: [
      {
        path: '',
        name: 'GoodsOwner',
        component: () => import('@/module-business/pages/goods-owner/index.vue'),
        meta: { title: '货主管理', icon: 'User', permission: 'owner:list' }
      }
    ]
  },
  {
    path: '/carrier',
    component: Layout,
    children: [
      {
        path: '',
        name: 'Carrier',
        component: () => import('@/module-business/pages/forwarding-agent/index.vue'),
        meta: { title: '承运商管理', icon: 'Van', permission: 'carrier:list' }
      }
    ]
  },
  {
    path: '/receipt',
    component: Layout,
    children: [
      {
        path: '',
        name: 'ListIn',
        component: () => import('@/module-storage-in/pages/list-in/index.vue'),
        meta: { title: '入库单管理', icon: 'Box', permission: 'receipt:list' }
      }
    ]
  },
  {
    path: '/receiving',
    component: Layout,
    children: [
      {
        path: '',
        name: 'ListInTaskReceive',
        component: () => import('@/module-storage-in/pages/list-in-task-receive/index.vue'),
        meta: { title: '收货任务', icon: 'Tickets', permission: 'receipt:list' }
      }
    ]
  },
  {
    path: '/grounding',
    component: Layout,
    children: [
      {
        path: '',
        name: 'ListInTaskAdd',
        component: () => import('@/module-storage-in/pages/list-in-task-add/index.vue'),
        meta: { title: '上架任务', icon: 'Sort', permission: 'receipt:list' }
      }
    ]
  },
  {
    path: '/outbound',
    component: Layout,
    children: [
      {
        path: '',
        name: 'OutboundList',
        component: () => import('@/module-storage-out/pages/list-out/index.vue'),
        meta: { title: '出库单管理', icon: 'TakeawayBox', permission: 'outbound:list' }
      },
      {
        path: 'create',
        name: 'OutboundCreate',
        component: () => import('@/module-storage-out/pages/list-out-add/index.vue'),
        meta: { title: '新增出库单', hidden: true, permission: 'outbound:add' }
      },
      {
        path: 'detail/:id',
        name: 'OutboundDetail',
        component: () => import('@/module-storage-out/pages/list-out-details/index.vue'),
        meta: { title: '出库单详情', hidden: true, permission: 'outbound:get' }
      }
    ]
  },
  {
    path: '/wave',
    component: Layout,
    children: [
      {
        path: '',
        name: 'WaveList',
        component: () => import('@/module-storage-out/pages/wave/index.vue'),
        meta: { title: '波次管理', icon: 'CollectionTag', permission: 'wave:list' }
      }
    ]
  },
  {
    path: '/inner-process',
    component: Layout,
    children: [
      {
        path: '',
        name: 'InnerProcessList',
        component: () => import('@/module-storage/pages/inner-process/index.vue'),
        meta: { title: '库内加工 / 拆合', icon: 'Operation' }
      }
    ]
  },
  {
    path: '/transfer',
    component: Layout,
    children: [
      {
        path: '',
        name: 'TransferList',
        component: () => import('@/module-storage/pages/transfer/index.vue'),
        meta: { title: '调拨/移库', icon: 'Switch' }
      }
    ]
  },
  {
    path: '/picking',
    component: Layout,
    children: [
      {
        path: '',
        name: 'PickingTask',
        component: () => import('@/module-storage-out/pages/task-picking/index.vue'),
        meta: { title: '拣货任务', icon: 'List', permission: 'picking:list' }
      }
    ]
  },
  {
    path: '/handover',
    component: Layout,
    children: [
      {
        path: '',
        name: 'HandoverTask',
        component: () => import('@/module-storage-out/pages/task-transfer/index.vue'),
        meta: { title: '交接任务', icon: 'Van', permission: 'handover:list' }
      }
    ]
  },
  {
    path: '/check',
    component: Layout,
    children: [
      {
        path: '',
        name: 'CheckList',
        component: () => import('@/module-storage/pages/list/index.vue'),
        meta: { title: '盘点单管理', icon: 'Checked', permission: 'check:list' }
      },
      {
        path: 'create',
        name: 'CheckCreate',
        component: () => import('@/module-storage/pages/list-add/index.vue'),
        meta: { title: '新增盘点单', hidden: true, permission: 'check:add' }
      },
      {
        path: 'detail/:id',
        name: 'CheckDetail',
        component: () => import('@/module-storage/pages/list-details/index.vue'),
        meta: { title: '盘点单详情', hidden: true, permission: 'check:get' }
      }
    ]
  },
  {
    path: '/check-task',
    component: Layout,
    children: [
      {
        path: '',
        name: 'CheckTask',
        component: () => import('@/module-storage/pages/list-task/index.vue'),
        meta: { title: '盘点任务', icon: 'Tickets', permission: 'check:list' }
      }
    ]
  },
  {
    path: '/loss-profit',
    component: Layout,
    children: [
      {
        path: '',
        name: 'StorageLossProfit',
        component: () => import('@/module-storage/pages/storage-lose-profit/index.vue'),
        meta: { title: '损益单管理', icon: 'TrendCharts', permission: 'increaseDecrease:list' }
      }
    ]
  },
  {
    path: '/stock',
    component: Layout,
    children: [
      {
        path: '',
        name: 'StockList',
        component: () => import('@/module-storage/pages/stock/index.vue'),
        meta: { title: '库存查询', icon: 'Box', permission: 'stock:list' }
      }
    ]
  },
  {
    path: '/stock-record',
    component: Layout,
    children: [
      {
        path: '',
        name: 'StockRecord',
        component: () => import('@/module-storage/pages/stock-record/index.vue'),
        meta: { title: '库存流水', icon: 'Document', permission: 'stock:list' }
      }
    ]
  },
  {
    path: '/users',
    component: Layout,
    children: [
      {
        path: '',
        name: 'UserAdmin',
        component: () => import('@/module-base/pages/system/user/index.vue'),
        meta: { title: '用户管理', icon: 'Setting', permission: 'users:list' }
      }
    ]
  },
  {
    path: '/iot',
    component: Layout,
    children: [
      {
        path: '',
        name: 'IotManage',
        component: () => import('@/module-business/pages/iot/index.vue'),
        meta: { title: '物联网监控', icon: 'Monitor', permission: ['device:page', 'alarm:page'] }
      }
    ]
  },
  {
    path: '/ai-channel',
    component: Layout,
    children: [
      {
        path: '',
        name: 'AiChannelConfig',
        component: () => import('@/module-business/pages/ai/channel.vue'),
        meta: { title: 'AI 链路配置', icon: 'Connection', permission: 'ai:edit' }
      }
    ]
  },
  {
    path: '/ai',
    component: Layout,
    children: [
      {
        path: '',
        name: 'AiAssistant',
        component: () => import('@/module-business/pages/ai/index.vue'),
        meta: { title: '智能助手', icon: 'ChatDotRound', permission: 'ai:list' }
      }
    ]
  }
]

const createRouter = () =>
  createRouterInstance()

function createRouterInstance() {
  return createVueRouter({
    history: createWebHashHistory(),
    scrollBehavior: () => ({ left: 0, top: 0 }),
    routes: constantRoutes
  })
}

const router = createRouterInstance()

let asyncRoutesRegistered = false

/** 登录后把业务路由挂到 router 上（只挂一次；权限变化先 resetRouter 再挂） */
export function registerAsyncRoutes(routes: RouteRecordRaw[] = asyncRoutes): boolean {
  if (asyncRoutesRegistered) {
    return false
  }
  routes.forEach(route => router.addRoute(route))
  asyncRoutesRegistered = true
  return true
}

export function resetRouter() {
  const fresh = createRouterInstance()
  router.getRoutes().forEach(route => {
    const name = route.name as string
    if (name && !fresh.hasRoute(name)) {
      router.removeRoute(name)
    }
  })
  asyncRoutesRegistered = false
}

export default router
