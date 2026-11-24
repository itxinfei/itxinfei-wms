import { createRouter, createWebHashHistory } from 'vue-router'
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
        meta: { title: '仓库管理', icon: 'OfficeBuilding' }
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
        meta: { title: '库区管理', icon: 'Grid' }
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
        meta: { title: '库位管理', icon: 'Location' }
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
        meta: { title: '货品类型', icon: 'Files' }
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
        meta: { title: '货品管理', icon: 'Goods' }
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
        meta: { title: '货主管理', icon: 'User' }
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
        meta: { title: '承运商管理', icon: 'Van' }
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
        meta: { title: '入库单管理', icon: 'Box' }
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
        meta: { title: '收货任务', icon: 'Tickets' }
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
        meta: { title: '上架任务', icon: 'Sort' }
      }
    ]
  }
]

const createRouter = () =>
  createRouterInstance()

function createRouterInstance() {
  return createRouter({
    history: createWebHashHistory(),
    scrollBehavior: () => ({ left: 0, top: 0 }),
    routes: constantRoutes
  })
}

const router = createRouterInstance()

let asyncRoutesRegistered = false

/** 登录后把业务路由挂到 router 上（只挂一次） */
export function registerAsyncRoutes() {
  if (asyncRoutesRegistered) {
    return
  }
  asyncRoutes.forEach(route => router.addRoute(route))
  asyncRoutesRegistered = true
}

export function resetRouter() {
  const fresh = createRouterInstance()
  router.getRoutes().forEach(route => {
    const name = route.name as string
    if (name && fresh.hasRoute(name)) {
      router.removeRoute(name)
    }
  })
}

export default router
