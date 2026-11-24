import type { RouteRecordRaw } from 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    icon?: string
    hidden?: boolean
    affix?: boolean
    roles?: string[]
    alwaysShow?: boolean
  }
}

export type AppRouteRecord = RouteRecordRaw
