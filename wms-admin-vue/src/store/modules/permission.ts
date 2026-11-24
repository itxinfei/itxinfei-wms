import { reactive } from 'vue'
import type { RouteRecordRaw } from 'vue-router'
import { asyncRoutes, constantRoutes } from '@/router'

const hasPermission = (roles: string[], route: RouteRecordRaw) => {
  const meta: any = route.meta
  if (meta && meta.roles) {
    return roles.some(role => meta.roles.includes(role))
  }
  return true
}

export const filterAsyncRoutes = (routes: RouteRecordRaw[], roles: string[]): RouteRecordRaw[] => {
  const res: RouteRecordRaw[] = []
  routes.forEach(route => {
    const r = { ...route }
    if (hasPermission(roles, r)) {
      if (r.children) {
        r.children = filterAsyncRoutes(r.children as RouteRecordRaw[], roles)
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
  GenerateRoutes(roles: string[]) {
    const accessedRoutes = roles.includes('admin') ? asyncRoutes : filterAsyncRoutes(asyncRoutes, roles)
    state.routes = constantRoutes.concat(accessedRoutes)
    state.dynamicRoutes = accessedRoutes
    return accessedRoutes
  }
}

export default state
