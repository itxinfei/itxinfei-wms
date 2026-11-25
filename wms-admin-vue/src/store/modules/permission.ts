import { reactive } from 'vue'
import type { RouteRecordRaw } from 'vue-router'
import { asyncRoutes, constantRoutes } from '@/router'

const hasPermission = (permissions: string[], route: RouteRecordRaw) => {
  const meta: any = route.meta
  if (!meta || !meta.permission) {
    return true
  }
  if (permissions.includes('*')) {
    return true
  }
  const required: string[] = Array.isArray(meta.permission) ? meta.permission : [meta.permission]
  return required.some(code => permissions.includes(code))
}

export const filterAsyncRoutes = (routes: RouteRecordRaw[], permissions: string[]): RouteRecordRaw[] => {
  const res: RouteRecordRaw[] = []
  routes.forEach(route => {
    const r = { ...route }
    if (hasPermission(permissions, r)) {
      if (r.children) {
        r.children = filterAsyncRoutes(r.children as RouteRecordRaw[], permissions)
      }
      // 父级路由本身无页面，子路由全被过滤掉时不再挂载，避免产生空菜单组
      if (r.children && r.children.length === 0) {
        return
      }
      res.push(r)
    }
  })
  return res
}

export interface IPermissionState {
  routes: RouteRecordRaw[]
  dynamicRoutes: RouteRecordRaw[]
}

const state = reactive<IPermissionState>({
  routes: [],
  dynamicRoutes: []
})

export const PermissionModule = {
  get routes() {
    return state.routes
  },
  get dynamicRoutes() {
    return state.dynamicRoutes
  },
  GenerateRoutes(roles: string[], permissions: string[] = []) {
    const isAdmin = permissions.includes('*') || roles.map(r => r.toLowerCase()).includes('admin')
    const accessedRoutes = isAdmin ? asyncRoutes : filterAsyncRoutes(asyncRoutes, permissions)
    state.routes = constantRoutes.concat(accessedRoutes)
    state.dynamicRoutes = accessedRoutes
    return accessedRoutes
  }
}

export default state
