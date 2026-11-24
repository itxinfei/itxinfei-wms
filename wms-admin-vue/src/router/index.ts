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
 * 业务路由（仓库/库区/库位、入库、出库、盘点、系统管理），
 * 页面按批次迁移后在此登记，菜单自动生成。
 */
export const asyncRoutes: RouteRecordRaw[] = []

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
